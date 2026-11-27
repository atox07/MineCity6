package dev.vicecity.world;

import dev.vicecity.city.CityLayout;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import static dev.vicecity.content.CityBlocks.state;

final class CoastalTerrain {
    private final CityLayout layout;
    private final int east, south;
    private final int xMin, xMax, zMin, zMax;
    private final int[] axesX, axesZ;
    private final BlockState asphalt = state("asphalt"), white = state("paint_white"), gold = state("paint_gold");
    private final BlockState sidewalk = state("sidewalk"), curb = state("curb"), pavers = state("pavers");
    private final BlockState boardwalk = state("boardwalk");
    private final BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
    private final BlockState sand = Blocks.SAND.defaultBlockState();
    private final BlockState sandstone = Blocks.SANDSTONE.defaultBlockState();
    private final BlockState dirt = Blocks.DIRT.defaultBlockState();
    private final BlockState stone = Blocks.STONE.defaultBlockState();
    private final BlockState water = Blocks.WATER.defaultBlockState();
    private final BlockState bedrock = Blocks.BEDROCK.defaultBlockState();

    CoastalTerrain(CityLayout layout) {
        this.layout = layout;
        east = layout.mapBounds().get(2);
        south = layout.mapBounds().get(3);
        axesX = layout.axesX().stream().mapToInt(Integer::intValue).toArray();
        axesZ = layout.axesZ().stream().mapToInt(Integer::intValue).toArray();
        xMin = axesX[0] - 11;
        xMax = axesX[axesX.length - 1] + 11;
        zMin = axesZ[0] - 11;
        zMax = axesZ[axesZ.length - 1] + 11;
    }

    void column(ChunkCanvas canvas, int x, int z) {
        int edge = landDistance(x, z);
        int sea = layout.seaY();
        int ground = layout.groundY();
        int top = edge >= 5 ? ground : edge >= 0 ? sea + 1 : Math.max(sea - 13, sea - 1 + edge);
        canvas.set(x, 0, z, bedrock);
        canvas.fill(x, 1, z, x, top - 4, z, stone);
        canvas.fill(x, top - 3, z, x, top - 1, z, edge >= 19 ? dirt : sandstone);
        canvas.set(x, top, z, top == ground ? surface(x, z, edge) : sand);
        canvas.fill(x, top + 1, z, x, sea, z, water);
    }

    boolean supportsPalm(int x, int z) { return landDistance(x, z) >= 5; }

    private int landDistance(int x, int z) {
        int shore = east - 22 + (int) (4 * StrictMath.sin(z / 33.0) + 2 * StrictMath.sin(z / 13.0));
        return Math.min(Math.min(x - 17, shore - x), Math.min(z - 13, south - 13 - z));
    }

    private BlockState surface(int x, int z, int edge) {
        if (in("promenade", x, z)) {
            return x % 6 == 0 ? curb : pavers;
        }
        int dx = distance(x, axesX);
        int dz = distance(z, axesZ);
        boolean vertical = z >= zMin && z <= zMax;
        boolean horizontal = x >= xMin && x <= xMax;
        boolean vRoad = vertical && dx <= 5;
        boolean hRoad = horizontal && dz <= 5;
        if (vRoad && hRoad) return asphalt;
        if (vRoad) {
            if ((dz == 9 || dz == 10) && dx % 2 == 0 || dz == 12 && x > closest(x, axesX)) return white;
            if (dx == 0 && dz > 13 && Math.floorMod(z, 9) < 5) return gold;
            return asphalt;
        }
        if (hRoad) {
            if ((dx == 9 || dx == 10) && dz % 2 == 0 || dx == 12 && z < closest(z, axesZ)) return white;
            if (dz == 0 && dx > 13 && Math.floorMod(x, 9) < 5) return gold;
            return asphalt;
        }
        if (vertical && dx <= 11 || horizontal && dz <= 11) {
            return vertical && dx == 6 || horizontal && dz == 6 ? curb : sidewalk;
        }
        return edge < 19 ? sand : grass;
    }

    void waterfront(ChunkCanvas canvas) {
        int y = layout.groundY();
        var plaza = layout.mapLayers().get("arrivalPlaza");
        canvas.fill(plaza.get(0), y, plaza.get(1), plaza.get(2), y, plaza.get(3), pavers);
        for (int z = plaza.get(1) + 2; z < plaza.get(3); z += 5) {
            canvas.fill(plaza.get(0), y, z, plaza.get(2), y, z, curb);
        }
        var pier = layout.mapLayers().get("pier");
        int end = pier.get(2);
        for (int x = pier.get(0); x <= end; x += 5) {
            for (int z : new int[]{pier.get(1), pier.get(3)}) {
                canvas.fill(x, y - 9, z, x, y - 1, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
            }
        }
        canvas.fill(449, y, 211, end, y, 219, boardwalk);
        canvas.fill(pier.get(0), y, pier.get(1), end, y, pier.get(3), boardwalk);
        canvas.fill(pier.get(0), y + 1, pier.get(1), end, y + 1, pier.get(1), Blocks.SPRUCE_FENCE.defaultBlockState()
                .setValue(net.minecraft.world.level.block.FenceBlock.EAST, true)
                .setValue(net.minecraft.world.level.block.FenceBlock.WEST, true));
        canvas.fill(pier.get(0), y + 1, pier.get(3), end, y + 1, pier.get(3), Blocks.SPRUCE_FENCE.defaultBlockState()
                .setValue(net.minecraft.world.level.block.FenceBlock.EAST, true)
                .setValue(net.minecraft.world.level.block.FenceBlock.WEST, true));
        canvas.fill(end, y + 1, pier.get(1), end, y + 1, pier.get(3), Blocks.SPRUCE_FENCE.defaultBlockState()
                .setValue(net.minecraft.world.level.block.FenceBlock.NORTH, true)
                .setValue(net.minecraft.world.level.block.FenceBlock.SOUTH, true));
    }

    private boolean in(String layer, int x, int z) {
        var bounds = layout.mapLayers().get(layer);
        return x >= bounds.get(0) && z >= bounds.get(1) && x <= bounds.get(2) && z <= bounds.get(3);
    }

    static int distance(int value, int[] sorted) { return Math.abs(value - closest(value, sorted)); }

    private static int closest(int value, int[] sorted) {
        int index = java.util.Arrays.binarySearch(sorted, value);
        if (index >= 0) return value;
        int after = -index - 1;
        if (after == 0) return sorted[0];
        if (after == sorted.length) return sorted[after - 1];
        return value - sorted[after - 1] <= sorted[after] - value ? sorted[after - 1] : sorted[after];
    }
}

