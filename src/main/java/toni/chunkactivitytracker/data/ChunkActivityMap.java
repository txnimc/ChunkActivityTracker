package toni.chunkactivitytracker.data;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import toni.chunkactivitytracker.ChunkActivityTracker;

import java.io.ByteArrayInputStream;
import java.io.FileOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class ChunkActivityMap implements Serializable {
    public static ConcurrentHashMap<ResourceKey<Level>, ChunkActivityMap> instances = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<Long, ChunkActivityInfo> chunks;
    private String dimension;

    public ChunkActivityMap(Map<Long, ChunkActivityInfo> chunks, String dimension) {
        this.chunks = chunks != null ? new ConcurrentHashMap<>(chunks) : new ConcurrentHashMap<>();
        this.dimension = dimension;
    }

    public ConcurrentHashMap<Long, ChunkActivityInfo> getChunks() {
        return chunks;
    }

    public String getDimension() {
        return dimension;
    }

    /** The key of a chunk in {@link #getChunks()}: the same number as the game's packed chunk position. */
    public static long key(int chunkX, int chunkZ) {
        return (long) chunkX & 0xFFFFFFFFL | ((long) chunkZ & 0xFFFFFFFFL) << 32;
    }

    public static long key(ChunkPos pos) {
        //? if >=26.1 {
        return pos.pack();
        //?} else {
        /*return pos.toLong();
        *///?}
    }

    public static void clear() {
        instances.clear();
        ChunkActivityTracker.LOGGER.info("Server stopping, clearing chunk activity tracking map.");
    }

    public static void saveAll() {
        instances.values().forEach(ChunkActivityMap::save);
    }

    public static ChunkActivityMap getOrCreateChunkMap(ResourceKey<Level> level) {
        var map = instances.get(level);
        if (map != null)
            return map;

        var ret = ChunkActivityMap.load(level);
        ret.save();
        instances.put(level, ret);
        return ret;
    }

    public static ChunkActivityInfo getChunkInfo(ResourceKey<Level> level, ChunkPos chunkPos) {
        return getChunkInfo(level, key(chunkPos));
    }

    public static ChunkActivityInfo getChunkInfo(ResourceKey<Level> level, long chunkKey) {
        return ChunkActivityMap.getOrCreateChunkMap(level).chunks.get(chunkKey);
    }

    public static ChunkActivityInfo getOrCreateChunkInfo(LevelChunk chunk) {
        var dimension = chunk.getLevel().dimension();
        var chunkInfo = getChunkInfo(dimension, chunk.getPos());
        if (chunkInfo != null)
            return chunkInfo;

        return createChunkInfo(dimension, chunk);
    }

    public static ChunkActivityInfo createChunkInfo(ResourceKey<Level> dimension, LevelChunk chunk) {
        var map = ChunkActivityMap.getOrCreateChunkMap(dimension);
        var chunkInfo = new ChunkActivityInfo(chunk);
        map.chunks.put(key(chunk.getPos()), chunkInfo);
        return chunkInfo;
    }

    public static ChunkActivityInfo createChunkInfo(ResourceKey<Level> level, ChunkPos chunk) {
        var map = ChunkActivityMap.getOrCreateChunkMap(level);
        var chunkInfo = new ChunkActivityInfo(new HashMap<>(), new HashMap<>(), null);
        map.chunks.put(key(chunk), chunkInfo);
        return chunkInfo;
    }

    /** The file format of the 1.x versions: the chunks (count, then key and info), then the dimension's name. */
    private static ChunkActivityMap decode(ByteBuf buffer) {
        FriendlyByteBuf buf = new FriendlyByteBuf(buffer);
        int count = buf.readVarInt();
        Map<Long, ChunkActivityInfo> entries = new HashMap<>();
        for (int i = 0; i < count; i++) {
            long key = buf.readLong();
            entries.put(key, ChunkActivityInfo.decode(buf));
        }
        return new ChunkActivityMap(entries, buf.readUtf());
    }

    private static void encode(ByteBuf buffer, ChunkActivityMap map) {
        FriendlyByteBuf buf = new FriendlyByteBuf(buffer);
        var entries = new HashMap<>(map.chunks);
        buf.writeVarInt(entries.size());
        entries.forEach((key, info) -> {
            buf.writeLong(key);
            ChunkActivityInfo.encode(buf, info);
        });
        buf.writeUtf(map.dimension);
    }

    public void save() {
        long startTime = System.currentTimeMillis();

        Path filePath = datafile(dimension);
        if (filePath == null)
            return;

        try (FileOutputStream fileOut = new FileOutputStream(filePath.toFile()); GZIPOutputStream gzipOut = new GZIPOutputStream(fileOut)) {
            ByteBuf buffer = Unpooled.buffer();
            try {
                encode(buffer, this);
                gzipOut.write(buffer.array(), buffer.arrayOffset() + buffer.readerIndex(), buffer.readableBytes());
                gzipOut.flush();
            } finally {
                buffer.release();
            }
        } catch (Exception e) {
            ChunkActivityTracker.LOGGER.error("Error when saving chunk activity info: " + e.getMessage());
        }

        long endTime = System.currentTimeMillis();
        ChunkActivityTracker.LOGGER.debug("Saving data for " + chunks.size() + " chunks for dimension '" + dimension + "' took " + (endTime - startTime) + " milliseconds");
    }

    public static ChunkActivityMap load(ResourceKey<Level> dimension) {
        long startTime = System.currentTimeMillis();

        var dimPath = dimension.identifier().getPath();
        Path filePath = datafile(dimPath);

        if (filePath == null || !Files.exists(filePath)) {
            var ret = new ChunkActivityMap(new HashMap<>(), dimPath);
            instances.put(dimension, ret);
            return ret;
        }

        try (ByteArrayInputStream byteIn = new ByteArrayInputStream(Files.readAllBytes(filePath)); GZIPInputStream gzipIn = new GZIPInputStream(byteIn)) {
            byte[] decompressedData = gzipIn.readAllBytes();
            ByteBuf buffer = Unpooled.wrappedBuffer(decompressedData);

            try {
                ChunkActivityMap map = decode(buffer);
                instances.put(dimension, map);

                map.dimension = dimPath;

                long endTime = System.currentTimeMillis();
                ChunkActivityTracker.LOGGER.info("Loading data for " + map.chunks.size() + " chunks for filePath '" + filePath + "' took " + (endTime - startTime) + " milliseconds");

                return map;
            } finally {
                buffer.release();
            }
        } catch (Exception e) {
            ChunkActivityTracker.LOGGER.error("Error when loading chunk activity info: " + e.getMessage());

            var ret = new ChunkActivityMap(new HashMap<>(), dimPath);
            instances.put(dimension, ret);
            return ret;
        }
    }

    public static Path datafile(String dimension) {
        var root = ChunkActivityTracker.getWorldPath(LevelResource.ROOT);
        if (root == null)
            return null;

        var dir = root.resolve("chunk_activity_info");
        dir.toFile().mkdirs();

        return dir.resolve(dimension + ".dat");
    }
}
