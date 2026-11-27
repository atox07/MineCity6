package dev.vicecity.world;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import static dev.vicecity.content.CityBlocks.state;

final class MetroTerrain {
    static final int SEA = 62;
    static final int PAVEMENT = 64;
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState SANDSTONE = Blocks.SANDSTONE.defaultBlockState();
    private static final BlockState SAND = Blocks.SAND.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState BEDROCK = Blocks.BEDROCK.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();

    private final District original;

    MetroTerrain(District original) {
        this.original = original;
    }

    boolean originalGround(int x, int z) { return x >= 0 && x <= 511 && z >= 0 && z <= 498; }

    private static int rectangle(int x, int z, int left, int top, int right, int bottom) {
        return Math.min(Math.min(x - left, right - x), Math.min(z - top, bottom - z));
    }

    static int edge(int x, int z) {
        int wave = (int) (4 * StrictMath.sin(z / 37.0) + 2 * StrictMath.sin(z / 19.0));
        int lowerBank = 546 + (int) (5 * StrictMath.sin(x / 51.0));
        int key = rectangle(x, z, 530 + wave, 38, 861 + wave, 469);
        int inlet = rectangle(x, z, 835, 298, 893, 353);
        if (inlet >= 0) key = Math.min(key, -inlet - 3);
        int mainland = rectangle(x, z, 25 + wave, lowerBank, 864 + wave, 976);
        int isles = rectangle(x, z, 883 + wave, 660, 1004 + wave, 955);
        int arm = 846 + (int) (3 * StrictMath.sin(x / 45.0));
        if (Math.abs(z - arm) < 10) isles = Math.min(isles, Math.abs(z - arm) - 11);
        return Math.max(Math.max(key, mainland), isles);
    }

    int height(int x, int z) {
        if (originalGround(x, z)) {
            int shore = 489 + (int) (4 * StrictMath.sin(z / 33.0) + 2 * StrictMath.sin(z / 13.0));
            int originalEdge = rectangle(x, z, 17, 13, shore, 498);
            return originalEdge >= 5 ? PAVEMENT + legacyDune(x, z, originalEdge)
                    : originalEdge >= 0 ? 63 : Math.max(49, 61 + originalEdge);
        }
        int edge = edge(x, z);
        if (edge < 0) return Math.max(50, 61 + edge);
        if (edge < 5) return 63;
        return PAVEMENT + relief(x, z, edge);
    }

    private static int legacyDune(int x, int z, int edge) {
        if (x < 482 || z < 62 || z > 438 || z >= 198 && z <= 277 || edge <= 4) return 0;
        return (int) Math.round(3 * Math.max(0, StrictMath.sin(z / 22.0)));
    }

    private static int relief(int x, int z, int edge) {
        if (edge <= 21) {
            double ridge = Math.max(0, 1 - Math.abs(edge - 12) / 9.0);
            double wind = .62 + .38 * StrictMath.sin(x / 25.0 + z / 31.0);
            return (int) StrictMath.round(ridge * wind * 5);
        }
        if (x < 62 && z > 590 && z < 933) {
            return (int) StrictMath.round(3 * Math.max(0, StrictMath.sin(z / 38.0)));
        }
        return 0;
    }

    void column(ChunkCanvas canvas, int x, int z) {
        if (originalGround(x, z)) {
            original.ground(canvas, x, z);
            int top = height(x, z);
            if (top > PAVEMENT) {
                canvas.fill(x, PAVEMENT, z, x, top, z, SAND);
                if (Math.floorMod(x * 47 + z * 29, 37) < 4) canvas.set(x, top + 1, z, state("dune_grass"));
            }
            return;
        }
        int top = height(x, z);
        int edge = edge(x, z);
        canvas.set(x, 0, z, BEDROCK);
        canvas.fill(x, 1, z, x, top - 4, z, STONE);
        canvas.fill(x, top - 3, z, x, top - 1, z, SANDSTONE);
        canvas.set(x, top, z, edge < 19 ? SAND : GRASS);
        canvas.fill(x, top + 1, z, x, SEA, z, WATER);
        int pattern = Math.floorMod(x * 47 + z * 73 + x * z * 3, 113);
        if (edge >= 7 && edge <= 19 && pattern < 4) canvas.set(x, top + 1, z, state("dune_grass"));
    }
}

