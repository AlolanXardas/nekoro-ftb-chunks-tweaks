package dev.xardas.nekoroftbchunkstweaks;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.logging.LogUtils;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.ImageIcon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Map icons for mobs that have no face icon (FTB Library would draw a generic dot): the mob's own
 * model, rendered once per mob type into a small texture and cropped to the mob.
 *
 * Rendering happens at the start of a frame (GameRendererMixin), one mob per frame, never while
 * FTB draws the map, so FTB's clipping and pending GUI vertices are not touched. Until a mob's
 * icon is ready, and for mobs that fail to render, FTB's dot stays.
 */
public final class MobIcons {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int SIZE = 64;
    /** Pixels more transparent than this are not part of the mob when cropping. */
    private static final int MIN_ALPHA = 8;

    private static final Map<EntityType<?>, Icon> ICONS = new HashMap<>();
    private static final Set<EntityType<?>> FAILED = new HashSet<>();
    private static final Map<EntityType<?>, LivingEntity> QUEUE = new LinkedHashMap<>();
    private static TextureTarget target;
    private static ByteBufferBuilder buffer;

    private MobIcons() {
    }

    /** @return the mob's icon, or null for now (FTB's dot) */
    public static Icon get(Entity entity) {
        EntityType<?> type = entity.getType();
        Icon icon = ICONS.get(type);
        if (icon == null && entity instanceof LivingEntity living && !FAILED.contains(type)) {
            QUEUE.putIfAbsent(type, living);
        }
        return icon;
    }

    /** Called at the start of every frame on the render thread. */
    public static void renderQueued() {
        if (QUEUE.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<EntityType<?>, LivingEntity>> it = QUEUE.entrySet().iterator();
        Map.Entry<EntityType<?>, LivingEntity> next = it.next();
        it.remove();
        EntityType<?> type = next.getKey();
        try {
            Icon icon = render(type, next.getValue());
            if (icon == null) {
                FAILED.add(type);
            } else {
                ICONS.put(type, icon);
            }
        } catch (Throwable t) {
            FAILED.add(type);
            LOGGER.warn("Could not render a map icon for {}; it keeps FTB's dot", BuiltInRegistries.ENTITY_TYPE.getKey(type), t);
        } finally {
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        }
    }

    private static Icon render(EntityType<?> type, LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (target == null) {
            target = new TextureTarget(SIZE, SIZE, true, Minecraft.ON_OSX);
            buffer = new ByteBufferBuilder(1 << 20);
        }
        target.setClearColor(0F, 0F, 0F, 0F);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);

        Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting oldSorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0F, SIZE, SIZE, 0F, 1000F, 21000F), VertexSorting.ORTHOGRAPHIC_Z);
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.translation(0F, 0F, -11000F);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();

        // Like the player in the inventory, turned a little to the side.
        float bodyRot = entity.yBodyRot, yRot = entity.getYRot(), xRot = entity.getXRot();
        float headRotO = entity.yHeadRotO, headRot = entity.yHeadRot;
        try {
            entity.yBodyRot = 200F;
            entity.setYRot(200F);
            entity.setXRot(0F);
            entity.yHeadRot = entity.getYRot();
            entity.yHeadRotO = entity.getYRot();
            // Same maths as InventoryScreen.renderEntityInInventoryFollowsAngle: the bounding box
            // already includes the mob's scale, so the mob fills 90% of the larger side.
            float extent = Math.max(entity.getBbHeight(), entity.getBbWidth());
            float scale = SIZE * 0.9F / Math.max(extent, 0.1F);
            Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
            Quaternionf camera = new Quaternionf();
            GuiGraphics graphics = new GuiGraphics(mc, MultiBufferSource.immediate(buffer));
            InventoryScreen.renderEntityInInventory(graphics, SIZE / 2F, SIZE / 2F, scale,
                    new Vector3f(0F, entity.getBbHeight() / 2F, 0F), pose, camera, entity);
            graphics.flush();
        } finally {
            entity.yBodyRot = bodyRot;
            entity.setYRot(yRot);
            entity.setXRot(xRot);
            entity.yHeadRotO = headRotO;
            entity.yHeadRot = headRot;
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(oldProjection, oldSorting);
        }

        try (NativeImage image = new NativeImage(SIZE, SIZE, false)) {
            RenderSystem.bindTexture(target.getColorTextureId());
            image.downloadTexture(0, false);
            image.flipY();
            NativeImage cropped = crop(image);
            if (cropped == null) {
                return null;
            }
            ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("nekoroftbchunkstweaks",
                    "mob_icon/" + typeId.getNamespace() + "/" + typeId.getPath());
            mc.getTextureManager().register(id, new DynamicTexture(cropped));
            return new ImageIcon(id);
        }
    }

    /** The mob's pixels on a square canvas with a 1 pixel margin, or null if nothing was drawn. */
    private static NativeImage crop(NativeImage image) {
        int minX = SIZE, minY = SIZE, maxX = -1, maxY = -1;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if ((image.getPixelRGBA(x, y) >>> 24) >= MIN_ALPHA) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) {
            return null;
        }
        int w = maxX - minX + 1, h = maxY - minY + 1;
        int side = Math.max(w, h) + 2;
        NativeImage out = new NativeImage(side, side, true);
        int offX = (side - w) / 2, offY = (side - h) / 2;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                out.setPixelRGBA(offX + x, offY + y, image.getPixelRGBA(minX + x, minY + y));
            }
        }
        return out;
    }
}
