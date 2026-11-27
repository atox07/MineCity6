package dev.vicecity.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Sparse spatial index built once before the generator enters the chunk pipeline. */
final class Pieces {
    private final Map<Long, List<Consumer<ChunkCanvas>>> chunks = new HashMap<>();

    void add(int x1, int z1, int x2, int z2, Consumer<ChunkCanvas> painter) {
        for (int x = x1 >> 4; x <= x2 >> 4; x++) {
            for (int z = z1 >> 4; z <= z2 >> 4; z++) {
                chunks.computeIfAbsent(key(x, z), ignored -> new ArrayList<>()).add(painter);
            }
        }
    }

    void paint(int chunkX, int chunkZ, ChunkCanvas canvas) {
        var painters = chunks.get(key(chunkX, chunkZ));
        if (painters != null) painters.forEach(painter -> painter.accept(canvas));
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }
}

