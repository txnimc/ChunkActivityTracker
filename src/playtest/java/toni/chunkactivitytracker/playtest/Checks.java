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
        ol1v3.comparator.api.Checks.register("save_roundtrip", () -> {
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
        });
    }
}
