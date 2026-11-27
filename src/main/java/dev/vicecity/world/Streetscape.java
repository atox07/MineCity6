package dev.vicecity.world;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import static dev.vicecity.content.CityBlocks.state;

public final class Streetscape {
    private Streetscape() {}

    public static void lamp(ChunkCanvas canvas, int x, int y, int z, int height) {
        canvas.fill(x, y, z, x, y + height - 2, z, state("lamp_post"));
        canvas.set(x, y + height - 1, z, state("street_lamp"));
    }

    static void signal(ChunkCanvas canvas, int x, int y, int z, boolean vertical) {
        canvas.fill(x, y, z, x, y + 5, z, state("lamp_post"));
        var beam = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        if (vertical) {
            canvas.fill(x - 4, y + 5, z, x - 1, y + 5, z, beam);
            canvas.set(x - 4, y + 4, z, state("traffic_signal"));
        } else {
            canvas.fill(x, y + 5, z - 4, x, y + 5, z - 1, beam);
            canvas.set(x, y + 4, z - 4, state("traffic_signal"));
        }
    }

    public static void palm(ChunkCanvas canvas, int x, int y, int z, int height) {
        var bark = state("palm_bark");
        var foliage = Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        int top = y + height;
        canvas.fill(x, y, z, x, top - 2, z, bark);
        canvas.set(x + 1, top - 2, z, bark);
        canvas.set(x + 1, top - 1, z, bark);
        canvas.set(x + 1, top, z, state("palm_crown"));
        for (int direction : new int[]{-1, 1}) {
            for (int step = 1; step <= 4; step++) {
                int drop = step == 4 ? 2 : step == 3 ? 1 : 0;
                canvas.set(x + 1 + step * direction, top - drop, z, foliage);
                canvas.set(x + 1, top - drop, z + step * direction, foliage);
            }
            canvas.set(x + 1 + 2 * direction, top - 1, z + 2, foliage);
            canvas.set(x + 1 + 2 * direction, top - 1, z - 2, foliage);
        }
        canvas.set(x + 1, top + 1, z, foliage);
    }
}

