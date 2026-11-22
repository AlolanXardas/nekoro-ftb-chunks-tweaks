package dev.xardas.nekoroftbchunkstweaks;

import com.mojang.blaze3d.platform.NativeImage;
import dev.ftb.mods.ftbchunks.client.map.color.BlockColor;
import dev.ftb.mods.ftbchunks.client.map.color.BlockColors;
import dev.ftb.mods.ftbchunks.client.map.color.CustomBlockColor;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SpreadingSnowyDirtBlock;
import net.minecraft.world.level.block.TallFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.io.InputStream;
import java.util.List;
import java.util.Optional;

/**
 * Map color of a block from its model: the main color of the texture on its top face (or the side
 * a plant shows). Called from FTB's map threads, once per block (BlockColorTweaks caches the result).
 *
 * "Main color" is an average where saturated pixels count more, so a block reads as its color and
 * not as the gray mix of its shading. For flowers the green of the stem and leaves is left out, so
 * a lavender is purple and not grayish green.
 */
public final class TextureColors {

    /** Pixels more transparent than this do not count (holes in leaves, glass, plants). */
    private static final int MIN_ALPHA = 16;
    /** A flower without at least this share of non-green pixels keeps its green (e.g. a green flower). */
    private static final float MIN_PETAL_SHARE = 0.08F;

    private TextureColors() {
    }

    static boolean isFlower(Block block) {
        BlockState state = block.defaultBlockState();
        return block instanceof FlowerBlock || block instanceof TallFlowerBlock
                || state.is(BlockTags.SMALL_FLOWERS) || state.is(BlockTags.FLOWERS);
    }

    /** @return empty to keep FTB's color */
    static Optional<BlockColor> of(Block block) {
        try {
            BlockState state = block.defaultBlockState();
            // Tall flowers: the upper half has the petals.
            if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
                state = state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
            }
            BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
            BakedQuad quad = first(model.getQuads(state, Direction.UP, RandomSource.create(42L)));
            if (quad == null) {
                quad = first(model.getQuads(state, null, RandomSource.create(42L)));
            }
            if (quad != null && isTinted(state, quad)) {
                // The texture is gray and the game colors it by biome: use FTB's biome colors.
                return Optional.ofNullable(biomeColor(block, state));
            }
            TextureAtlasSprite sprite = quad != null ? quad.getSprite() : model.getParticleIcon();
            ResourceLocation name = sprite.contents().name();
            if (name.equals(MissingTextureAtlasSprite.getLocation())) {
                return Optional.empty();
            }
            return mainColor(name, isFlower(block)).map(color -> new CustomBlockColor(color));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /**
     * A quad can ask for a tint (every model based on vanilla leaves does) while the game gives no
     * color for it or plain white, like Biomes O' Plenty's jacaranda leaves: such blocks look like
     * their texture. If the color provider fails we assume a real tint and keep FTB's biome color.
     */
    private static boolean isTinted(BlockState state, BakedQuad quad) {
        if (!quad.isTinted()) {
            return false;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            int tint = mc.level == null
                    ? mc.getBlockColors().getColor(state, null, null, quad.getTintIndex())
                    : mc.getBlockColors().getColor(state, mc.level, BlockPos.ZERO, quad.getTintIndex());
            return tint != -1 && (tint & 0xFFFFFF) != 0xFFFFFF;
        } catch (Exception e) {
            return true;
        }
    }

    private static BakedQuad first(List<BakedQuad> quads) {
        return quads.isEmpty() ? null : quads.get(0);
    }

    private static BlockColor biomeColor(Block block, BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
        if (state.is(BlockTags.LEAVES) || path.contains("leaves") || path.contains("vine")) {
            return BlockColors.FOLIAGE;
        }
        if (block instanceof SpreadingSnowyDirtBlock || path.contains("grass")) {
            return BlockColors.GRASS;
        }
        return null;
    }

    /** Main color of the first animation frame. */
    private static Optional<Color4I> mainColor(ResourceLocation sprite, boolean flower) throws Exception {
        ResourceLocation file = sprite.withPath(path -> "textures/" + path + ".png");
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(file);
        if (resource.isEmpty()) {
            return Optional.empty();
        }
        try (InputStream stream = resource.get().open(); NativeImage image = NativeImage.read(stream)) {
            int width = image.getWidth();
            // Animated textures are frames stacked vertically; square frames are the usual case.
            int height = image.getHeight() > width && image.getHeight() % width == 0 ? width : image.getHeight();
            Optional<Color4I> petals = flower ? weightedAverage(image, width, height, true) : Optional.empty();
            return petals.isPresent() ? petals : weightedAverage(image, width, height, false);
        }
    }

    /**
     * Average weighted by alpha and saturation (gray pixels count a quarter of fully saturated ones).
     *
     * @param skipGreen leave out green pixels; empty if too few others remain
     */
    private static Optional<Color4I> weightedAverage(NativeImage image, int width, int height, boolean skipGreen) {
        double r = 0, g = 0, b = 0, weight = 0;
        int opaque = 0, used = 0;
        float[] hsv = new float[3];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int abgr = image.getPixelRGBA(x, y);
                int a = abgr >>> 24;
                if (a < MIN_ALPHA) {
                    continue;
                }
                opaque++;
                int pr = abgr & 0xFF, pg = (abgr >> 8) & 0xFF, pb = (abgr >> 16) & 0xFF;
                toHsv(pr, pg, pb, hsv);
                if (skipGreen && hsv[1] > 0.15F && hsv[0] >= 70F && hsv[0] <= 170F) {
                    continue;
                }
                used++;
                double w = a * (0.25 + hsv[1]);
                r += pr * w;
                g += pg * w;
                b += pb * w;
                weight += w;
            }
        }
        if (weight == 0 || (skipGreen && used < opaque * MIN_PETAL_SHARE)) {
            return Optional.empty();
        }
        return Optional.of(Color4I.rgb((int) Math.round(r / weight), (int) Math.round(g / weight), (int) Math.round(b / weight)));
    }

    /** Nekoro Saturated: much stronger color, slightly brighter. Grays stay gray (their hue means nothing). */
    public static Color4I saturate(Color4I color) {
        float[] hsv = new float[3];
        toHsv(color.redi(), color.greeni(), color.bluei(), hsv);
        float s = hsv[1] < 0.06F ? hsv[1] : Math.min(1F, hsv[1] * 1.6F + 0.05F);
        float v = Math.min(1F, hsv[2] * 1.08F);
        return Color4I.rgb(hsvToRgb(hsv[0], s, v));
    }

    /** h in degrees 0..360, s and v 0..1 */
    private static void toHsv(int r, int g, int b, float[] out) {
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float h;
        if (delta == 0) {
            h = 0;
        } else if (max == r) {
            h = 60F * (((g - b) / delta) % 6F);
        } else if (max == g) {
            h = 60F * (((b - r) / delta) + 2F);
        } else {
            h = 60F * (((r - g) / delta) + 4F);
        }
        out[0] = h < 0 ? h + 360F : h;
        out[1] = max == 0 ? 0 : delta / max;
        out[2] = max / 255F;
    }

    private static int hsvToRgb(float h, float s, float v) {
        float c = v * s;
        float x = c * (1 - Math.abs((h / 60F) % 2F - 1));
        float m = v - c;
        float r, g, b;
        if (h < 60) { r = c; g = x; b = 0; }
        else if (h < 120) { r = x; g = c; b = 0; }
        else if (h < 180) { r = 0; g = c; b = x; }
        else if (h < 240) { r = 0; g = x; b = c; }
        else if (h < 300) { r = x; g = 0; b = c; }
        else { r = c; g = 0; b = x; }
        return (Math.round((r + m) * 255) << 16) | (Math.round((g + m) * 255) << 8) | Math.round((b + m) * 255);
    }
}
