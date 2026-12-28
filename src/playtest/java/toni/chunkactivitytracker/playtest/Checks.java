package toni.chunkactivitytracker.playtest;

import toni.chunkactivitytracker.*;
import toni.chunkactivitytracker.platform.Platform;
import ol1v3.comparator.api.CheckSet;

/** Chunk Activity Tracker's playtest checks (`java <name>` in dev/playtest scripts). Only part of dev runs, never of the release jar. */
public final class Checks implements CheckSet {
    @Override
    public void register() {
        ol1v3.comparator.api.Checks.register("tracked_time", () -> {
            long total = 0;
            for (var map : toni.chunkactivitytracker.data.ChunkActivityMap.instances.values())
                for (var info : map.getChunks().values())
                    total += info.getTotalTime();
            return ol1v3.comparator.api.Checks.result(total >= 2, total + " seconds tracked");
        });
        ol1v3.comparator.api.Checks.register("save_roundtrip", () -> net.minecraft.client.Minecraft.getInstance().getSingleplayerServer().submit(() -> { // on the server thread: no second is counted in between
            var overworld = net.minecraft.world.level.Level.OVERWORLD;
            var before = toni.chunkactivitytracker.data.ChunkActivityMap.instances.get(overworld);
            if (before == null)
                return ol1v3.comparator.api.Checks.result(false, "no overworld data");
            long expected = before.getChunks().values().stream().mapToLong(i -> i.getTotalTime()).sum();
            int chunks = before.getChunks().size();
            before.save();
            var after = toni.chunkactivitytracker.data.ChunkActivityMap.load(overworld);
            long read = after.getChunks().values().stream().mapToLong(i -> i.getTotalTime()).sum();
            return ol1v3.comparator.api.Checks.result(after != before && chunks > 0 && after.getChunks().size() == chunks && read == expected,
                chunks + " chunks, " + expected + " s saved, " + read + " s read back from " + after.getDimension() + ".dat");
        }).join());
        // the player has used an item on a block (the mixin into ServerPlayerGameMode)
        ol1v3.comparator.api.Checks.register("blocks_placed", () -> {
            int placed = 0;
            for (var map : toni.chunkactivitytracker.data.ChunkActivityMap.instances.values())
                for (var info : map.getChunks().values())
                    for (int count : info.getBlocksPlacedMap().values()) placed += count;
            return ol1v3.comparator.api.Checks.result(placed > 0, placed + " uses on a block counted");
        });
        // the game's own save writes the file (the mixin into MinecraftServer)
        ol1v3.comparator.api.Checks.register("game_save", () -> {
            var server = net.minecraft.client.Minecraft.getInstance().getSingleplayerServer();
            var file = toni.chunkactivitytracker.data.ChunkActivityMap.datafile("overworld");
            try {
                java.nio.file.Files.deleteIfExists(file);
            } catch (java.io.IOException e) {
                return ol1v3.comparator.api.Checks.result(false, e.toString());
            }
            server.submit(() -> {
                //? if >=1.17 {
                server.saveEverything(true, false, false);
                //?} else {
                /*server.saveAllChunks(true, false, false);
                *///?}
            }).join();
            return ol1v3.comparator.api.Checks.result(java.nio.file.Files.exists(file), "saved to " + file);
        });
        // with Store Heightmap Info on, a chunk's heights come back from the file
        ol1v3.comparator.api.Checks.register("heightmap_roundtrip", () -> {
            var overworld = net.minecraft.world.level.Level.OVERWORLD;
            var server = net.minecraft.client.Minecraft.getInstance().getSingleplayerServer();
            var option = toni.chunkactivitytracker.foundation.config.AllConfigs.server().storeHeightmaps;
            return server.submit(() -> {
                option.set(true);
                try {
                    var chunk = server.overworld().getChunk(0, 0);
                    var info = toni.chunkactivitytracker.data.ChunkActivityMap.createChunkInfo(overworld, chunk);
                    long[] before = info.getInitialHeightmap();
                    toni.chunkactivitytracker.data.ChunkActivityMap.instances.get(overworld).save();
                    toni.chunkactivitytracker.data.ChunkActivityMap.load(overworld);
                    long[] after = toni.chunkactivitytracker.data.ChunkActivityMap.getChunkInfo(overworld, chunk.getPos()).getInitialHeightmap();
                    return ol1v3.comparator.api.Checks.result(before != null && before.length > 0 && java.util.Arrays.equals(before, after),
                        (after == null ? 0 : after.length) + " longs read back");
                } finally {
                    option.set(false);
                }
            }).join();
        });
    }
}
