package dev.xardas.nekoroftbchunkstweaks;

import dev.ftb.mods.ftbchunks.client.FTBChunksClient;
import dev.ftb.mods.ftbchunks.client.map.ChunkUpdateTask;
import dev.ftb.mods.ftbchunks.client.map.MapManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Fix for empty map around the spawn (FTB Chunks bug).
 *
 * FTB starts its map only when its login packet arrives, which can be after the chunks around the
 * player have already been received. Their scan tasks then find no map and do nothing, and those
 * chunks stay loaded, so the game never sends them again: the map stays empty there (only blocks
 * that change later show up). Right after FTB starts its map we scan every loaded chunk again.
 */
public final class MapRescan {

    private static boolean pending;

    private MapRescan() {
    }

    /** FTB has just started its map (FTBChunksClient.handlePlayerLogin). */
    public static void request() {
        pending = true;
    }

    /** Every frame; does the work once, as soon as the level, the player and FTB's map exist. */
    public static void tick() {
        if (!pending) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        MapManager manager = MapManager.getInstance().orElse(null);
        if (level == null || mc.player == null || manager == null) {
            return;
        }
        pending = false;
        ChunkPos center = mc.player.chunkPosition();
        int radius = mc.options.getEffectiveRenderDistance() + 1;
        for (int x = center.x - radius; x <= center.x + radius; x++) {
            for (int z = center.z - radius; z <= center.z + radius; z++) {
                ChunkAccess chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk != null) {
                    FTBChunksClient.INSTANCE.queueOrExecute(new ChunkUpdateTask(manager, level, chunk, new ChunkPos(x, z)));
                }
            }
        }
    }
}
