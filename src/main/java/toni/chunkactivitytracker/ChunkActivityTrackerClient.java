package toni.chunkactivitytracker;

import toni.chunkactivitytracker.platform.Platform;
import toni.chunkactivitytracker.playtest.PlaytestChecks;

/** Client-only setup, called by each loader's client entry after {@link ChunkActivityTracker#init}. Never runs on a dedicated server. */
public final class ChunkActivityTrackerClient {
    private ChunkActivityTrackerClient() {
    }

    public static void init() {
        // Checks a playtest script can run with `java <name>` (dev/playtest/README.md). Registering is free; they only
        // run during a playtest. Add one for each feature you want checked from inside the game.
        PlaytestChecks.register("mod_loaded", () -> PlaytestChecks.result(Platform.get() != null,
            "platform " + (Platform.get() == null ? "missing" : Platform.get().loader())));
        PlaytestChecks.register("tracked_time", () -> {
            long total = 0;
            for (var map : toni.chunkactivitytracker.data.ChunkActivityMap.instances.values())
                for (var info : map.getChunks().values())
                    total += info.getTotalTime();
            return PlaytestChecks.result(total >= 2, total + " seconds tracked");
        });
        PlaytestChecks.register("save_roundtrip", () -> {
            var overworld = net.minecraft.world.level.Level.OVERWORLD;
            var before = toni.chunkactivitytracker.data.ChunkActivityMap.instances.get(overworld);
            if (before == null)
                return PlaytestChecks.result(false, "no overworld data");
            long expected = before.getChunks().values().stream().mapToLong(i -> i.getTotalTime()).sum();
            int chunks = before.getChunks().size();
            before.save();
            var after = toni.chunkactivitytracker.data.ChunkActivityMap.load(overworld);
            long read = after.getChunks().values().stream().mapToLong(i -> i.getTotalTime()).sum();
            return PlaytestChecks.result(after != before && chunks > 0 && after.getChunks().size() == chunks && read == expected,
                chunks + " chunks, " + expected + " s saved, " + read + " s read back from " + after.getDimension() + ".dat");
        });
        ChunkActivityTracker.LOG.info("{} client ready", ChunkActivityTracker.NAME);
    }
}
