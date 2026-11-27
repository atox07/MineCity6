package dev.vicecity.building;

import dev.vicecity.world.Streetscape;
import net.minecraft.world.level.block.Blocks;

import static dev.vicecity.content.CityBlocks.state;

final class Plazas {
    private Plazas() {}

    static void parking(BuildingCanvas b) {
        int y = b.ground;
        b.fill(0, y, 0, b.width, y, b.depth, state("asphalt"));
        b.fill(0, y, 0, 2, y, b.depth, state("curb"));
        b.fill(b.width - 2, y, 0, b.width, y, b.depth, state("curb"));
        stripes(b, 4, b.width - 4, 2, 9);
        stripes(b, 4, b.width - 4, b.depth - 9, b.depth - 2);
        b.fill(5, y, 4, 7, y, 6, state("paint_blue"));
        int access = b.width / 2;
        b.fill(access - 2, y, 0, access + 2, y, b.depth / 2, state("asphalt"));
        for (int x : new int[]{3, b.width - 3}) {
            Streetscape.lamp(b.canvas, b.x0 + x, y + 1, b.z(b.depth / 2), 5);
            b.set(x, y + 1, 1, state("planter"));
        }
        b.set(access + 4, y + 2, 0, state("sign_parking"));
    }

    static void stripes(BuildingCanvas b, int left, int right, int front, int back) {
        for (int x = left; x <= right; x += 5) {
            b.fill(x, b.ground, front, x, b.ground, back, state("paint_white"));
        }
    }

    static void park(BuildingCanvas b) {
        int y = b.ground;
        int center = b.width / 2;
        int cross = b.depth / 2;
        b.fill(center - 2, y, 0, center + 2, y, b.depth, state("pavers"));
        b.fill(2, y, cross - 2, b.width - 2, y, cross + 2, state("pavers"));
        for (int x = 6; x < b.width - 5; x += 8) {
            if (Math.abs(x - center) < 5) continue;
            for (int d : new int[]{5, b.depth - 5}) {
                if ((x / 8 + d) % 2 == 0) Streetscape.palm(b.canvas, b.x0 + x, y + 1, b.z(d), 6 + x % 3);
                else b.set(x, y + 1, d, state("planter"));
            }
            b.set(x, y + 1, cross - 3, state("bench"));
            b.set(x + 2, y + 1, cross + 3, state("waste_bin"));
        }
        b.fill(center - 5, y, cross + 4, center + 5, y, cross + 9, state("deco_trim"));
        b.fill(center - 4, y, cross + 5, center + 4, y, cross + 8, Blocks.WATER.defaultBlockState());
        b.fill(center, y, cross + 6, center, y + 2, cross + 6, state("deco_trim"));
        b.set(center, y + 3, cross + 6, state("street_lamp"));
    }
}

