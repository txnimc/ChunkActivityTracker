package toni.chunkactivitytracker;

import toni.chunkactivitytracker.platform.Platform;

/** Client-only setup, called by each loader's client entry after {@link ChunkActivityTracker#init}. Never runs on a dedicated server. */
public final class ChunkActivityTrackerClient {
    private ChunkActivityTrackerClient() {
    }

    public static void init() {
        ChunkActivityTracker.LOG.info("{} client ready", ChunkActivityTracker.NAME);
    }
}
