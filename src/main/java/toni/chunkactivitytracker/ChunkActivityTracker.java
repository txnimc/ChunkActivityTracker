package toni.chunkactivitytracker;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import toni.chunkactivitytracker.data.ChunkActivityMap;
import toni.chunkactivitytracker.foundation.config.AllConfigs;
import toni.chunkactivitytracker.platform.Platform;
import toni.chunkactivitytracker.playtest.PlaytestBoot;

import java.nio.file.Path;

/**
 * Common entry point, and what other mods ask: how long players have been in a chunk. Every loader's entry class
 * (platform/<loader>) calls {@link #init} first, on the client and on a dedicated server.
 */
public final class ChunkActivityTracker {
    public static final String MOD_ID = "chunkactivitytracker";
    public static final String NAME = "Chunk Activity Tracker";
    /** The names the 1.x versions of this mod used. */
    public static final String ID = MOD_ID;
    public static final String MODNAME = NAME;
    public static final Logger LOG = LoggerFactory.getLogger(NAME);
    public static final Logger LOGGER = LOG;

    private static volatile MinecraftServer currentServer;
    private static long lastTime = System.nanoTime();
    private static final long NANOSECONDS_PER_SECOND = 1_000_000_000L;

    private ChunkActivityTracker() {
    }

    public static void init(Platform platform) {
        Platform.set(platform);
        AllConfigs.register();
        PlaytestBoot.init();
        LOG.info("{} loaded on {}", NAME, platform.loader());
    }

    public static long getSecondsInCurrentChunk(Player player) {
        var level = player.level();
        if (level == null)
            return 0L;

        var chunkInfo = ChunkActivityMap.getChunkInfo(level.dimension(), player.chunkPosition());
        if (chunkInfo == null)
            return 0L;

        return chunkInfo.getPlayerTime(player.getUUID());
    }

    public static long getTotalTimeInChunk(Level level, ChunkPos chunkPos) {
        if (level == null)
            return 0L;

        var chunkInfo = ChunkActivityMap.getChunkInfo(level.dimension(), chunkPos);
        return chunkInfo == null ? 0L : chunkInfo.getTotalTime();
    }

    /** As {@link #getTotalTimeInChunk(Level, ChunkPos)}, without making a ChunkPos. */
    public static long getTotalTimeInChunk(Level level, int chunkX, int chunkZ) {
        if (level == null)
            return 0L;

        var chunkInfo = ChunkActivityMap.getChunkInfo(level.dimension(), ChunkActivityMap.key(chunkX, chunkZ));
        return chunkInfo == null ? 0L : chunkInfo.getTotalTime();
    }

    public static Path getWorldPath(LevelResource resource) {
        MinecraftServer server = currentServer;
        return server == null ? null : server.getWorldPath(resource);
    }

    /** Start of every server tick: once a second, a second more for every player in the chunk they are in. */
    public static void onServerTick(MinecraftServer server) {
        currentServer = server;

        long currentTime = System.nanoTime();
        if (currentTime - lastTime < NANOSECONDS_PER_SECOND)
            return;

        lastTime = currentTime;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            var level = player.level();
            if (level == null)
                continue;

            var chunkInfo = ChunkActivityMap.getChunkInfo(level.dimension(), player.chunkPosition());
            if (chunkInfo == null) {
                if (AllConfigs.server().storeHeightmaps.get()) {
                    var chunk = level.getChunkAt(player.blockPosition());
                    if (chunk == null)
                        continue;
                    chunkInfo = ChunkActivityMap.createChunkInfo(level.dimension(), chunk);
                } else {
                    chunkInfo = ChunkActivityMap.createChunkInfo(level.dimension(), player.chunkPosition());
                }
            }

            chunkInfo.updatePlayerTime(player.getUUID());
        }
    }

    /** A player used an item on a block (the 1.x versions counted every such use as a block placed). */
    public static void onUseBlock(ServerPlayer player) {
        var chunkInfo = ChunkActivityMap.getChunkInfo(player.level().dimension(), player.chunkPosition());
        if (chunkInfo != null)
            chunkInfo.incrementBlocksPlaced(player.getUUID());
    }

    public static void onServerSaved(MinecraftServer server) {
        currentServer = server;
        ChunkActivityMap.saveAll();
    }

    public static void onServerStopped() {
        currentServer = null;
        ChunkActivityMap.clear();
    }
}
