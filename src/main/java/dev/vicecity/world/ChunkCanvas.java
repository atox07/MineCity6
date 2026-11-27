package dev.vicecity.world;

import net.minecraft.world.level.block.state.BlockState;

/** Inclusive drawing bounds. The same painters can render a chunk or a single query column. */
public abstract class ChunkCanvas {
    private final int minX, maxX, minZ, maxZ;

    protected ChunkCanvas(int minX, int maxX, int minZ, int maxZ) {
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;
    }

    public final void set(int x, int y, int z, BlockState material) {
        if (x >= minX && x <= maxX && z >= minZ && z <= maxZ) write(x, y, z, material);
    }

    public final void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState material) {
        for (int x = Math.max(minX, x1); x <= Math.min(maxX, x2); x++) {
            for (int z = Math.max(minZ, z1); z <= Math.min(maxZ, z2); z++) {
                for (int y = y1; y <= y2; y++) write(x, y, z, material);
            }
        }
    }

    protected abstract void write(int x, int y, int z, BlockState material);

    final int minX() { return minX; }
    final int maxX() { return maxX; }
    final int minZ() { return minZ; }
    final int maxZ() { return maxZ; }
}

