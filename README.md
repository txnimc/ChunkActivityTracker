# Chunk Activity Tracker

![banner](banner.png)

Library mod that stores a heatmap of player activity in chunks.

Once a second, every player adds a second to the chunk they are in. Other mods ask how long players have been in a
chunk, for example to tell a player's base from wilderness. The numbers are saved with the world, in
`<world>/chunk_activity_info/<dimension>.dat`.

## For mod developers

```java
long mine = ChunkActivityTracker.getSecondsInCurrentChunk(player);      // this player, the chunk they are in
long all = ChunkActivityTracker.getTotalTimeInChunk(level, chunkPos);   // every player, any chunk
long same = ChunkActivityTracker.getTotalTimeInChunk(level, chunkX, chunkZ);
```

`ChunkActivityMap.getChunkInfo(level.dimension(), chunkPos)` gives the whole record of a chunk (`null` when no player
has been there): seconds and blocks used per player, and with `Store Heightmap Info` the heightmap of the chunk when a player first
entered it.

## Config

`chunkactivitytracker-server.toml`

| option | default | |
|---|---|---|
| `Store Heightmap Info` | `false` | keep each chunk's heightmap from when a player first entered it (much larger files) |

## Requirements

| | |
|---|---|
| Minecraft | 26.4.1, 26.1.2, 1.21.1 (Fabric, NeoForge), 1.20.1 (Fabric, Forge) |
| Required | [TxniLib](https://modrinth.com/mod/txnilib) 2.0, Fabric API on Fabric |

Only the server needs it (in single player: your game).

## Building

`./gradlew dist` builds every target into `dist/`.

## License

[ol1v3's MMC License](LICENSE.md)
