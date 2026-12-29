package toni.chunkactivitytracker.data;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import toni.chunkactivitytracker.foundation.config.AllConfigs;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ChunkActivityInfo implements Serializable {
    public static int CODEC_VERSION = 1;

    private final ConcurrentHashMap<UUID, Long> playerTimeMap;
    private final ConcurrentHashMap<UUID, Integer> blocksPlacedMap;
    private long[] initialHeightmap;

    public ChunkActivityInfo(Map<UUID, Long> playerTimeInSeconds, Map<UUID, Integer> blocksPlacedByPlayer, long[] initialHeightmap) {
        this.playerTimeMap = new ConcurrentHashMap<>(playerTimeInSeconds);
        this.blocksPlacedMap = new ConcurrentHashMap<>(blocksPlacedByPlayer);
        this.initialHeightmap = initialHeightmap;
    }

    public ChunkActivityInfo(LevelChunk chunk) {
        this.playerTimeMap = new ConcurrentHashMap<>();
        this.blocksPlacedMap = new ConcurrentHashMap<>();

        if (AllConfigs.server().storeHeightmaps.get()) {
            var heightmap = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES);
            initialHeightmap = heightmap.getRawData();
        }
    }

    /** The file format of the 1.x versions: version, two maps (count, then uuid and value), an optional heightmap. */
    static ChunkActivityInfo decode(ByteBuf buffer) {
        FriendlyByteBuf buf = new FriendlyByteBuf(buffer);
        buf.readInt();

        int count = buf.readVarInt();
        Map<UUID, Long> time = new HashMap<>();
        for (int i = 0; i < count; i++) time.put(buf.readUUID(), buf.readLong());

        count = buf.readVarInt();
        Map<UUID, Integer> blocks = new HashMap<>();
        for (int i = 0; i < count; i++) blocks.put(buf.readUUID(), buf.readInt());

        long[] height = buf.readBoolean() ? readLongs(buf) : null;
        return new ChunkActivityInfo(time, blocks, height);
    }

    /** What writeLongArray wrote. A real 1.16.5 server doesn't have readLongArray. */
    private static long[] readLongs(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > buf.readableBytes() / 8) throw new IllegalArgumentException("heightmap of " + count + " longs");
        long[] longs = new long[count];
        for (int i = 0; i < count; i++) longs[i] = buf.readLong();
        return longs;
    }

    static void encode(ByteBuf buffer, ChunkActivityInfo info) {
        FriendlyByteBuf buf = new FriendlyByteBuf(buffer);
        buf.writeInt(CODEC_VERSION);

        buf.writeVarInt(info.playerTimeMap.size());
        info.playerTimeMap.forEach((player, seconds) -> {
            buf.writeUUID(player);
            buf.writeLong(seconds);
        });

        buf.writeVarInt(info.blocksPlacedMap.size());
        info.blocksPlacedMap.forEach((player, blocks) -> {
            buf.writeUUID(player);
            buf.writeInt(blocks);
        });

        if (info.initialHeightmap != null) {
            buf.writeBoolean(true);
            buf.writeLongArray(info.initialHeightmap);
        } else {
            buf.writeBoolean(false);
        }
    }

    public ConcurrentHashMap<UUID, Long> getPlayerTimeMap() {
        return playerTimeMap;
    }

    public ConcurrentHashMap<UUID, Integer> getBlocksPlacedMap() {
        return blocksPlacedMap;
    }

    public long[] getInitialHeightmap() {
        return initialHeightmap;
    }

    /** One more second of this player in the chunk. */
    public void updatePlayerTime(UUID player) {
        playerTimeMap.merge(player, 1L, Long::sum);
    }

    public Long getPlayerTime(UUID player) {
        return playerTimeMap.getOrDefault(player, 0L);
    }

    public long getTotalTime() {
        long sum = 0L;
        for (long seconds : playerTimeMap.values()) sum += seconds;
        return sum;
    }

    public void incrementBlocksPlaced(UUID player) {
        blocksPlacedMap.merge(player, 1, Integer::sum);
    }
}
