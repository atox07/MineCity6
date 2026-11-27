package dev.vicecity.building;

import dev.vicecity.world.ChunkCanvas;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

final class BuildingCanvas {
    final ChunkCanvas canvas;
    final int x0, front, width, depth, ground;
    final boolean north;

    BuildingCanvas(ChunkCanvas canvas, int x0, int front, int width, int depth, int ground, boolean north) {
        this.canvas = canvas;
        this.x0 = x0;
        this.front = front;
        this.width = width;
        this.depth = depth;
        this.ground = ground;
        this.north = north;
    }

    int z(int d) { return front + (north ? d : -d); }
    Direction inward() { return north ? Direction.SOUTH : Direction.NORTH; }
    void set(int x, int y, int d, BlockState state) { canvas.set(x0 + x, y, z(d), state); }
    void fill(int x1, int y1, int d1, int x2, int y2, int d2, BlockState state) {
        int z1 = z(d1), z2 = z(d2);
        canvas.fill(x0 + x1, y1, Math.min(z1, z2), x0 + x2, y2, Math.max(z1, z2), state);
    }

    void doors(int x, int y, int d, boolean doubleDoor, Direction facing) {
        var door = Blocks.BIRCH_DOOR.defaultBlockState().setValue(DoorBlock.FACING, facing);
        placeDoor(x, y, d, door.setValue(DoorBlock.HINGE, DoorHingeSide.LEFT));
        if (doubleDoor) placeDoor(x + 1, y, d, door.setValue(DoorBlock.HINGE, DoorHingeSide.RIGHT));
    }

    private void placeDoor(int x, int y, int d, BlockState door) {
        set(x, y, d, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(x, y + 1, d, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    void stairs(int y) {
        var air = Blocks.AIR.defaultBlockState();
        var stair = Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, inward());
        var support = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        fill(3, y + 6, 4, 5, y + 6, 8, air);
        for (int step = 0; step < 6; step++) {
            fill(3, y + 1, 4 + step, 5, y + step, 4 + step, support);
            fill(3, y + 1 + step, 4 + step, 5, y + 1 + step, 4 + step, stair);
        }
        var railing = Blocks.SPRUCE_FENCE.defaultBlockState()
                .setValue(net.minecraft.world.level.block.FenceBlock.NORTH, true)
                .setValue(net.minecraft.world.level.block.FenceBlock.SOUTH, true);
        for (int x : new int[]{2, 6}) fill(x, y + 7, 4, x, y + 7, 8, railing);
    }
}

