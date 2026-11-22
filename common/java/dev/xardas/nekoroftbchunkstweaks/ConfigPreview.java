package dev.xardas.nekoroftbchunkstweaks;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.ftb.mods.ftbchunks.api.client.event.MapIconEvent;
import dev.ftb.mods.ftbchunks.api.client.icon.MapIcon;
import dev.ftb.mods.ftbchunks.api.client.icon.MapType;
import dev.ftb.mods.ftbchunks.client.FTBChunksClient;
import dev.ftb.mods.ftbchunks.client.mapicon.EntityMapIcon;
import dev.ftb.mods.ftblibrary.icon.FaceIcon;
import net.minecraft.world.phys.Vec3;
import dev.ftb.mods.ftbchunks.client.FTBChunksClientConfig;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.config.ConfigValue;
import dev.ftb.mods.ftblibrary.config.ui.EditConfigScreen;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.snbt.SNBTCompoundTag;
import dev.ftb.mods.ftblibrary.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Live preview in the FTB Chunks settings screen: the map around the player is drawn next to the
 * settings, and every change shows on it at once.
 *
 * FTB applies edited values only on Accept. While the screen is open we apply each changed value
 * right away (as FTB would on Accept) and redraw the map; a snapshot of the whole FTB Chunks client
 * config taken when the screen opened is put back on Cancel. Nothing is written to the file before
 * Accept, so leaving the game also drops the preview's changes.
 *
 * The picture is FTB's own minimap texture (15 x 15 chunks around the player), which FTB keeps
 * up to date while the HUD is drawn under the screen.
 */
public final class ConfigPreview {

    /** Value column width the settings may be narrowed to; longer values are shortened by FTB with "...". */
    public static final int VALUE_WIDTH = 100;
    private static final int MIN_SIZE = 48;
    /** Changes are applied after this many milliseconds without another change, so typing does not redraw on every key. */
    private static final long DELAY = 250L;

    private static final Map<EditConfigScreen, Session> SESSIONS = new WeakHashMap<>();

    private ConfigPreview() {
    }

    private static final class Session {
        private final SNBTCompoundTag snapshot = new SNBTCompoundTag();
        private final Map<ConfigValue<?>, Object> applied = new IdentityHashMap<>();
        private final List<ConfigValue<?>> values = new ArrayList<>();
        private boolean changedAny;
        private long redrawAt = -1;
        private final List<MapIcon> icons = new ArrayList<>();
        private long iconsAt;
    }

    /** How often the icons are collected again, like FTB's minimap_icon_update_timer default. */
    private static final long ICON_REFRESH = 500L;

    public static boolean isFtbChunks(ConfigGroup screenGroup) {
        return screenGroup.getPath().startsWith("ftbchunks.config.client");
    }

    private static Session session(EditConfigScreen screen, ConfigGroup group) {
        return SESSIONS.computeIfAbsent(screen, s -> {
            Session session = new Session();
            FTBChunksClientConfig.CONFIG.write(session.snapshot);
            collect(group, session.values);
            for (ConfigValue<?> value : session.values) {
                session.applied.put(value, copy(value));
            }
            return session;
        });
    }

    private static void collect(ConfigGroup group, List<ConfigValue<?>> out) {
        out.addAll(group.getValues());
        for (ConfigGroup sub : group.getSubgroups()) {
            collect(sub, out);
        }
    }

    @SuppressWarnings("unchecked")
    private static Object copy(ConfigValue<?> value) {
        ConfigValue<Object> v = (ConfigValue<Object>) value;
        return v.getValue() == null ? null : v.copy(v.getValue());
    }

    /** Every frame: applies values changed since the last frame and redraws the map a moment later. */
    @SuppressWarnings("unchecked")
    private static void update(Session session) {
        long now = System.currentTimeMillis();
        for (ConfigValue<?> value : session.values) {
            ConfigValue<Object> v = (ConfigValue<Object>) value;
            if (!v.isEqual(session.applied.get(value), v.getValue())) {
                v.applyValue();
                session.applied.put(value, copy(value));
                session.changedAny = true;
                session.redrawAt = now + DELAY;
            }
        }
        if (session.redrawAt >= 0 && now >= session.redrawAt) {
            session.redrawAt = -1;
            BlockColorTweaks.refreshAll();
        }
    }

    /** Accept: FTB saves the values itself. */
    public static void accepted(EditConfigScreen screen) {
        SESSIONS.remove(screen);
    }

    /** Cancel: puts back the config as it was when the screen opened. */
    public static void cancelled(EditConfigScreen screen) {
        Session session = SESSIONS.remove(screen);
        if (session != null && session.changedAny) {
            FTBChunksClientConfig.CONFIG.read(session.snapshot);
            BlockColorTweaks.refreshAll();
        }
    }

    /**
     * Left edge of the settings screen: centered while both sides have room for a full preview,
     * otherwise moved right so the preview gets all the free width. Null keeps FTB's centering.
     */
    public static Integer screenX(EditConfigScreen screen) {
        int screenWidth = screen.getWindow().getGuiScaledWidth();
        int centered = (screenWidth - screen.width) / 2;
        int wanted = maxSize(screen) + 16;
        if (centered >= wanted) {
            return null;
        }
        return Math.max(centered, Math.min(screenWidth - screen.width - 8, wanted));
    }

    /** Largest preview: almost half the screen height, so it grows on small GUI scales. */
    public static int maxSize(EditConfigScreen screen) {
        return Math.max(MIN_SIZE, (int) (screen.getWindow().getGuiScaledHeight() * TweaksConfig.previewSize()));
    }

    /** Width the settings leave free on each side for the preview. */
    public static int reserved(EditConfigScreen screen) {
        return maxSize(screen) + 16;
    }

    /** @param x left edge of the settings screen */
    public static void draw(EditConfigScreen screen, ConfigGroup group, GuiGraphics graphics, Theme theme, int x, int y) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Session session = session(screen, group);
        update(session);

        int size = Math.min(maxSize(screen), x - 16);
        int texture = FTBChunksClient.INSTANCE.getMinimapTextureId();
        if (size < MIN_SIZE || texture == -1) {
            return;
        }
        int left = x - size - 8;
        int top = y + 14;
        theme.drawString(graphics, Component.translatable("nekoroftbchunkstweaks.preview"), left, y + 2, Theme.SHADOW);
        Color4I.BLACK.draw(graphics, left - 1, top - 1, size + 2, size + 2);

        // The texture covers 240 blocks starting 7 chunks west and north of the player's chunk. We show
        // span blocks around the player (preview_zoom), kept inside the texture so nothing is empty.
        double span = 240D / TweaksConfig.previewZoom();
        double textureX = ((mc.player.getBlockX() >> 4) - 7) * 16;
        double textureZ = ((mc.player.getBlockZ() >> 4) - 7) * 16;
        double originX = Math.max(textureX, Math.min(textureX + 240D - span, mc.player.getX() - span / 2D));
        double originZ = Math.max(textureZ, Math.min(textureZ + 240D - span, mc.player.getZ() - span / 2D));
        float u0 = (float) ((originX - textureX) / 240D), v0 = (float) ((originZ - textureZ) / 240D);
        float u1 = u0 + (float) (span / 240D), v1 = v0 + (float) (span / 240D);

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.enableBlend();
        Matrix4f matrix = graphics.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(matrix, left, top, 0F).setUv(u0, v0);
        buffer.addVertex(matrix, left, top + size, 0F).setUv(u0, v1);
        buffer.addVertex(matrix, left + size, top + size, 0F).setUv(u1, v1);
        buffer.addVertex(matrix, left + size, top, 0F).setUv(u1, v0);
        BufferUploader.drawWithShader(buffer.buildOrThrow());

        float partialTick = mc.getTimer().getGameTimeDeltaPartialTick(false);
        long now = System.currentTimeMillis();
        if (now >= session.iconsAt) {
            // Same icons as the minimap (mobs, Pokemon, players, waypoints), with all their settings.
            session.iconsAt = now + ICON_REFRESH;
            session.icons.clear();
            MapIconEvent.MINIMAP.invoker().accept(new MapIconEvent(mc.level.dimension(), session.icons, MapType.MINIMAP));
        }
        graphics.enableScissor(left, top, left + size, top + size);
        // Icons grow with the zoom: size / 9 at the default zoom 4.
        double iconBase = size * TweaksConfig.previewZoom() / 36D;
        for (MapIcon icon : session.icons) {
            Vec3 pos = icon.getPos(partialTick);
            double distance = Math.hypot(pos.x - mc.player.getX(), pos.z - mc.player.getZ());
            if (!icon.isVisible(MapType.MINIMAP, distance, false)) {
                continue;
            }
            float iconSize = (float) (iconBase * icon.getIconScale(MapType.MINIMAP));
            drawIcon(graphics, icon, left + (pos.x - originX) / span * size, top + (pos.z - originZ) / span * size, iconSize);
        }
        drawIcon(graphics, new EntityMapIcon(mc.player, FaceIcon.getFace(mc.player.getGameProfile())),
                left + (mc.player.getX() - originX) / span * size, top + (mc.player.getZ() - originZ) / span * size, (float) iconBase);
        graphics.disableScissor();
    }

    /** Like FTB's minimap: the icon is drawn into a 1x1 box scaled to its size, centered on its position. */
    private static void drawIcon(GuiGraphics graphics, MapIcon icon, double centerX, double centerY, float size) {
        graphics.pose().pushPose();
        graphics.pose().translate(centerX - size / 2D, centerY - size / 2D, 0D);
        graphics.pose().scale(size, size, 1F);
        icon.draw(MapType.MINIMAP, graphics, 0, 0, 1, 1, false, 255);
        graphics.pose().popPose();
    }
}
