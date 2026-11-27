package dev.vicecity.building;

import dev.vicecity.city.CityLayout;
import dev.vicecity.city.MetroLayout.Lot;
import dev.vicecity.world.ChunkCanvas;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import static dev.vicecity.content.CityBlocks.state;

/** Building profiles with distinct footprints, circulation and silhouettes. */
public final class MetroBuildings {
    private static final int PITCH = CityBuildings.STORY;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState GLASS = Blocks.CYAN_STAINED_GLASS.defaultBlockState();

    private MetroBuildings() {}

    public static void refitOceanBeach(CityLayout.Parcel hotel, ChunkCanvas canvas) {
        var b = new BuildingCanvas(canvas, hotel.minX(), hotel.entrance().z(), hotel.maxX() - hotel.minX(),
                hotel.maxZ() - hotel.minZ(), hotel.entrance().y() - 1, hotel.north());
        int entrance = hotel.entrance().x() - hotel.minX();
        int top = b.ground + hotel.floors() * PITCH;
        b.set(entrance, b.ground + 5, -1, state("sign_pelican"));
        for (int x : new int[]{entrance - 7, entrance + 7}) {
            for (int y = b.ground + 8; y < top - 1; y++) {
                b.set(x, y, -2, y % PITCH == 0 ? state("deco_trim") : state("neon_blade"));
            }
        }
        for (int x = 9; x <= b.width - 5; x += 9) {
            b.set(x, top + 1, b.depth - 4, state("air_conditioner"));
        }
        stairs(b, 3, 10, top - PITCH);
        headhouse(b, 3, 10, top);
    }

    public static void paint(Lot lot, ChunkCanvas canvas) {
        int entrance = lot.entrance().x() - lot.minX();
        var b = new BuildingCanvas(canvas, lot.minX(), lot.entrance().z(), lot.maxX() - lot.minX(),
                lot.maxZ() - lot.minZ(), lot.entrance().y() - 1, lot.north());
        b.fill(0, b.ground, 0, b.width, b.ground, b.depth, state("pavers"));
        b.fill(0, b.ground + 1, 0, b.width, b.ground + 6, b.depth, AIR);
        switch (lot.form()) {
            case "tower" -> tower(b, lot, entrance);
            case "garage" -> garage(b, lot, entrance);
            case "works" -> hall(b, lot, entrance, true);
            case "market" -> hall(b, lot, entrance, false);
            case "terrace", "marina" -> terrace(b, lot, entrance);
            case "deco" -> deco(b, lot, entrance);
            default -> throw new IllegalArgumentException("Unknown building form " + lot.form());
        }
    }

    private static void tower(BuildingCanvas b, Lot lot, int entrance) {
        int bias = Math.floorMod(lot.id().hashCode(), 3);
        int stairs = entrance - 4;
        var frame = state(bias == 0 ? "panel_indigo" : bias == 1 ? "cladding_steel" : "deco_trim");
        var glass = bias == 1 ? Blocks.BLUE_STAINED_GLASS.defaultBlockState() : GLASS;
        for (int level = 0; level < lot.floors(); level++) {
            int y = b.ground + level * PITCH;
            int phase = level < 2 ? 0 : level * 3 < lot.floors() * 2 ? 1 : 2;
            int left = phase == 0 ? 0 : phase * 2 + bias;
            int right = b.width - (phase == 0 ? 0 : phase * 2 + (2 - bias));
            int front = phase == 0 ? 0 : phase + 2;
            int back = b.depth - (phase == 0 ? 0 : phase * 2);
            Box floor = new Box(left, front, right, back);
            plate(b, floor, y, state("terrazzo"));
            glazing(b, floor, y, frame, glass, bias == 1 ? 5 : 4);
            if (level == 2 || level == (lot.floors() * 2 + 2) / 3) {
                rooftopRing(b, floor, y, entrance, b.width);
            }
            studioFloor(b, floor, y, stairs, entrance, level == 0);
        }
        int top = b.ground + PITCH * lot.floors();
        int left = 4 + bias, right = b.width - 6 + bias, front = 4, back = b.depth - 4;
        Box roof = new Box(left, front, right, back);
        plate(b, roof, top, state("roof_tar"));
        roofEdge(b, roof, top);
        roofPlant(b, roof, top);
        for (int level = 0; level < lot.floors(); level++) stairs(b, stairs, 9, b.ground + PITCH * level);
        headhouse(b, stairs, 9, top);
        int crown = Math.min(7, (right - left) / 3);
        b.fill(right - crown, top + 2, front, right, top + 6 + bias * 2, front, frame);
        b.fill(right - crown, top + 7 + bias * 2, front, right, top + 7 + bias * 2, front,
                state(bias == 1 ? "neon_mint" : "neon_violet"));
        entry(b, entrance, "sign_tower", state("neon_mint"));
    }

    private static void rooftopRing(BuildingCanvas b, Box upper, int y, int entry, int width) {
        b.fill(0, y, 0, width, y, upper.front - 1, state("boardwalk"));
        b.fill(0, y + 1, 0, width, y + 1, 0, state("guardrail"));
        for (int x : new int[]{upper.left + 2, upper.right - 2}) b.set(x, y + 1, 2, state("planter_tropical"));
        b.doors(entry, y + 1, upper.front, false, b.inward().getOpposite());
    }

    private static void studioFloor(BuildingCanvas b, Box box, int y, int stairs, int entry, boolean lobby) {
        for (int x = box.left + 3; x < box.right - 2; x += 5) {
            b.set(x, y + 5, box.front + 3, state("wall_light"));
            b.set(x, y + 5, box.back - 3, state("wall_light"));
            if (Math.abs(x - entry) < 3 || Math.abs(x - stairs) < 4) continue;
            b.fill(x, y + 1, box.front + 3, x + 1, y + 1, box.front + 3, state("counter"));
            b.set(x, y + 1, box.front + 5, state(lobby ? "planter" : "sofa"));
        }
        int meeting = box.back - 5;
        int left = Math.max(box.left + 1, entry + 2);
        if (left + 4 >= box.right) return;
        b.fill(left, y + 1, meeting, box.right - 1, y + 4, meeting, GLASS);
        b.fill(left, y + 1, meeting + 1, left, y + 4, box.back - 1, GLASS);
        b.doors(left + 2, y + 1, meeting, false, b.inward());
        b.fill(left + 2, y + 1, meeting + 3, box.right - 2, y + 1, meeting + 3, state("table"));
    }

    private static void terrace(BuildingCanvas b, Lot lot, int entrance) {
        boolean marina = lot.form().equals("marina");
        boolean escape = lot.floors() > 1 && b.width >= 29;
        int right = b.width - (escape ? 7 : 1);
        int back = b.depth - (marina ? 4 : 1);
        int stairs = 3;
        var tone = state("stucco_" + lot.palette());
        var trim = state(marina ? "panel_indigo" : "deco_trim");
        var glass = marina ? GLASS : Blocks.WHITE_STAINED_GLASS.defaultBlockState();
        for (int level = 0; level < lot.floors(); level++) {
            int y = b.ground + PITCH * level;
            int front = level == 0 ? 0 : (marina ? 3 : 2);
            Box box = new Box(0, front, right, back);
            plate(b, box, y, state(marina ? "boardwalk" : "terrazzo"));
            glazing(b, box, y, tone, glass, marina ? 6 : 5);
            if (level > 0) {
                b.fill(0, y, 0, right, y, front - 1, state("boardwalk"));
                b.fill(0, y + 1, 0, right, y + 1, 0, state("guardrail"));
                b.doors(entrance, y + 1, front, false, b.inward().getOpposite());
                b.set(entrance - 3, y + 1, 1, state("planter_tropical"));
            }
            int partition = back - 7;
            b.fill(7, y + 1, partition, right - 1, y + 4, partition, tone);
            b.doors(entrance, y + 1, partition, false, b.inward());
            for (int x = 8; x < right - 2; x += 5) {
                int offset = Math.abs(x - entrance);
                b.set(x, y + 5, front + 5, state("wall_light"));
                b.set(x, y + 5, partition + 3, state("wall_light"));
                b.set(x, y + 1, partition + 4, state(marina ? "shelf" : "cot"));
                if (offset > 2) {
                    b.set(x, y + 1, front + 3, state("sofa"));
                    b.set(x + 1, y + 1, front + 5, state("table"));
                }
            }
            b.set(right - 2, y + 1, partition + 3, state("sink"));
            if (right < 19) {
                b.set(right - 2, y + 1, front + 3, state("sofa"));
                b.set(right - 2, y + 1, front + 6, state("table"));
                b.set(right - 2, y + 1, back - 2, state("cot"));
                b.set(entrance, y + 5, front + 4, state("wall_light"));
                b.set(entrance, y + 5, back - 2, state("wall_light"));
            }
        }
        int roof = b.ground + PITCH * lot.floors();
        Box deck = new Box(0, 0, right, back);
        plate(b, deck, roof, trim);
        roofEdge(b, deck, roof);
        roofPlant(b, deck, roof);
        for (int level = 0; level < lot.floors(); level++) stairs(b, stairs, 7, b.ground + level * PITCH);
        headhouse(b, stairs, 7, roof);
        if (escape) fireEscape(b, lot, right);
        if (marina) {
            b.fill(1, b.ground, back + 1, right - 1, b.ground, b.depth, state("boardwalk"));
            for (int x = 4; x < right - 2; x += 7) {
                b.fill(x, b.ground + 1, b.depth - 2, x, b.ground + 2, b.depth - 2, state("lamp_post"));
                b.set(x, b.ground + 3, b.depth - 2, state("parasol"));
                b.set(x + 1, b.ground + 1, b.depth - 2, state("lounger"));
            }
            b.doors(entrance, b.ground + 1, back, false, b.inward());
        }
        entry(b, entrance, marina ? "sign_marina" : "sign_apartment", state("neon_gold"));
    }

    private static void hall(BuildingCanvas b, Lot lot, int entrance, boolean works) {
        int y = b.ground, stairs = 3;
        var tone = state(works ? "panel_sand" : "stucco_" + lot.palette());
        var truss = state(works ? "cladding_steel" : "deco_trim");
        Box shell = new Box(0, 0, b.width, b.depth);
        plate(b, shell, y, state("terrazzo"));
        for (int level = 0; level < 2; level++) {
            glazing(b, shell, y + level * PITCH, tone, works ? Blocks.GRAY_STAINED_GLASS.defaultBlockState() : GLASS, 7);
        }
        b.fill(0, y + 6, 1, 7, y + 6, b.depth - 1, truss);
        b.fill(7, y + 6, b.depth - 6, b.width - 1, y + 6, b.depth - 1, truss);
        b.fill(7, y + 7, 1, 7, y + 7, b.depth - 7, state("guardrail_cross"));
        b.fill(7, y + 7, b.depth - 6, b.width - 1, y + 7, b.depth - 6, state("guardrail"));
        stairs(b, stairs, 6, y);
        for (int x = 5; x < b.width - 2; x += 6) {
            b.set(x, y + 5, b.depth - 3, state("wall_light"));
            b.set(x, y + 11, b.depth - 3, state("wall_light"));
            b.set(x, y + 7, b.depth - 3, state(x % 3 == 0 ? "counter" : "shelf"));
            if (Math.abs(x - entrance) < 3) continue;
            for (int d = 5; d < b.depth - 7; d += works ? 6 : 4) {
                b.set(x, y + 1, d, state(works ? "counter" : "shelf"));
                b.set(x, y + 8, d, state("wall_light"));
            }
        }
        b.fill(8, y + 1, b.depth - 6, b.width - 1, y + 4, b.depth - 6, tone);
        b.doors(entrance, y + 1, b.depth - 6, true, b.inward());
        b.set(entrance + 3, y + 1, b.depth - 2, state("sink"));
        int top = y + 12;
        for (int x = 0; x <= b.width; x++) {
            int rib = x % 8;
            int elevation = rib >= 4 ? 0 : rib;
            b.fill(x, top, 0, x, top + elevation, b.depth, rib == 3 ? GLASS : truss);
        }
        b.set(4, top + 1, 5, state("air_conditioner"));
        b.set(b.width - 1, y + 1, b.depth - 2, state("dumpster"));
        b.set(b.width - 1, y + 1, -1, state("electrical_box"));
        entry(b, entrance, works ? "sign_works" : "sign_market", state(works ? "neon_gold" : "neon_violet"));
    }

    private static void garage(BuildingCanvas b, Lot lot, int entry) {
        int stairs = 2;
        var deck = state("road_concrete");
        var strip = state("paint_white");
        var columns = state("panel_indigo");
        for (int level = 0; level <= lot.floors(); level++) {
            int y = b.ground + PITCH * level;
            plate(b, new Box(0, 0, b.width, b.depth), y, deck);
            for (int x = 4; x < b.width - 7; x += 4) {
                if (Math.abs(x - entry) <= 2) continue;
                b.fill(x, y, b.depth - 8, x, y, b.depth - 3, strip);
                if (level == 0) b.set(x, y + 1, b.depth - 2, state("parking_meter"));
            }
            for (int x : new int[]{0, b.width}) {
                for (int d = 0; d <= b.depth; d += 6) {
                    if (level < lot.floors()) b.fill(x, y + 1, d, x, y + 5, d, columns);
                }
                b.fill(x, y + 1, 0, x, y + 1, b.depth, state("guardrail_cross"));
            }
            if (level > 0) b.fill(0, y + 1, 0, b.width, y + 1, 0, state("guardrail"));
            if (level < lot.floors()) {
                for (int x = 7; x < b.width - 6; x += 7) b.set(x, y + 5, b.depth / 2, state("wall_light"));
            }
        }
        for (int level = 0; level < lot.floors(); level++) {
            int y = b.ground + PITCH * level;
            stairs(b, stairs, 6, y);
            int width = b.width - 6;
            boolean forward = level % 2 == 0;
            int start = 5, end = start + 12;
            b.fill(width, y + PITCH, start + 1, width + 4, y + PITCH, end - 1, AIR);
            var slope = Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, forward ? b.inward() : b.inward().getOpposite());
            for (int step = 1; step <= 12; step++) {
                int d = forward ? start + step : end - step;
                int top = y + (step + 1) / 2;
                b.fill(width, top, d, width + 4, top, d, step % 2 == 0 ? deck : slope);
            }
        }
        int top = b.ground + PITCH * lot.floors();
        b.fill(0, top + 1, b.depth, b.width, top + 1, b.depth, state("guardrail"));
        b.set(4, top + 1, b.depth - 2, state("air_conditioner"));
        b.fill(entry - 4, b.ground + 4, -2, entry + 4, b.ground + 4, 0, state("cladding_steel"));
        b.set(entry, b.ground + 5, -1, state("sign_parking"));
    }

    private static void deco(BuildingCanvas b, Lot lot, int entrance) {
        var parcel = new CityLayout.Parcel(lot.id(), lot.name(), CityLayout.Kind.HOTEL, lot.palette(), lot.floors(),
                lot.minX(), lot.maxX(), lot.minZ(), lot.maxZ(), lot.north(), lot.entrance());
        CityBuildings.paint(parcel, b.ground, b.canvas);
        b.set(entrance, b.ground + 5, -1, state("sign_pelican"));
        for (int h = b.ground + 6; h < b.ground + 6 * lot.floors(); h++) {
            b.set(entrance - 6, h, -2, state("neon_blade"));
            b.set(entrance + 7, h, -2, state("neon_blade"));
        }
        int top = b.ground + PITCH * lot.floors();
        stairs(b, 3, 10, top - PITCH);
        headhouse(b, 3, 10, top);
        b.set(8, top + 1, b.depth - 5, state("air_conditioner"));
    }

    private static void entry(BuildingCanvas b, int door, String sign, BlockState neon) {
        int y = b.ground;
        b.doors(door, y + 1, 0, true, b.inward().getOpposite());
        var trim = state("deco_trim");
        for (int x : new int[]{door - 3, door + 4}) b.fill(x, y + 1, -1, x, y + 4, -1, trim);
        b.fill(door - 3, y + 4, -3, door + 4, y + 4, 0, trim);
        b.fill(door - 3, y + 4, -3, door + 4, y + 4, -3, neon);
        b.set(door, y + 5, -1, state(sign));
        b.set(door + 2, y + 3, -1, state("wall_light"));
    }

    private static void glazing(BuildingCanvas b, Box box, int y, BlockState frame, BlockState glass, int step) {
        for (int d : new int[]{box.front, box.back}) {
            b.fill(box.left, y + 1, d, box.right, y + 5, d, glass);
            b.fill(box.left, y + 5, d, box.right, y + 5, d, frame);
            for (int x = box.left; x <= box.right; x += step) {
                int outside = d == box.front ? d - 1 : d + 1;
                b.fill(x, y + 1, d, x, y + 5, d, frame);
                if (x > box.left && x + 1 < box.right) b.fill(x, y + 2, outside, x, y + 5, outside, frame);
            }
        }
        for (int x : new int[]{box.left, box.right}) {
            b.fill(x, y + 1, box.front + 1, x, y + 5, box.back - 1, glass);
            b.fill(x, y + 5, box.front + 1, x, y + 5, box.back - 1, frame);
            for (int d = box.front + 1; d < box.back; d += step) b.fill(x, y + 1, d, x, y + 5, d, frame);
        }
    }

    private static void stairs(BuildingCanvas b, int x, int d, int y) {
        b.fill(x, y + PITCH, d, x + 2, y + PITCH, d + PITCH - 2, AIR);
        var slope = Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, b.inward());
        for (int step = 0; step < PITCH; step++) {
            b.fill(x, y + 1, d + step, x + 2, y + step, d + step, QUARTZ);
            b.fill(x, y + step + 1, d + step, x + 2, y + step + 1, d + step, slope);
        }
    }

    private static void headhouse(BuildingCanvas b, int x, int d, int roof) {
        var housing = state("panel_indigo");
        b.fill(x - 1, roof + 1, d - 1, x - 1, roof + 3, d + 7, housing);
        b.fill(x + 3, roof + 1, d - 1, x + 3, roof + 3, d + 7, housing);
        b.fill(x - 1, roof + 1, d - 1, x + 3, roof + 3, d - 1, housing);
        b.fill(x - 1, roof + 1, d + 7, x + 3, roof + 3, d + 7, housing);
        b.fill(x - 1, roof + 4, d - 1, x + 3, roof + 4, d + 7, state("deco_trim"));
        b.doors(x + 1, roof + 1, d + 7, false, b.inward());
        b.set(x, roof + 3, d + 6, state("wall_light"));
    }

    private static void fireEscape(BuildingCanvas b, Lot lot, int wall) {
        var steel = state("cladding_steel");
        Direction exit = Direction.EAST;
        for (int floor = 0; floor < lot.floors() - 1; floor++) {
            int y = b.ground + PITCH * floor;
            boolean forward = floor % 2 == 0;
            int x = wall + (forward ? 2 : 4), start = forward ? 8 : 15, end = forward ? 15 : 8;
            int sign = forward ? 1 : -1;
            int next = y + PITCH;
            b.fill(wall + 1, y, start, wall + 6, y, start, steel);
            b.fill(wall + 1, next, end, wall + 6, next, end, steel);
            b.doors(wall, next + 1, end, false, exit);
            var stair = Blocks.POLISHED_DEEPSLATE_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, forward ? b.inward() : b.inward().getOpposite());
            for (int step = 1; step <= 6; step++) {
                int d = start + step * sign;
                b.fill(x, y + step, d, x + 1, y + step, d, stair);
                b.set(x + 2, y + step, d, state("guardrail_cross"));
            }
            b.set(wall + 6, next + 1, end, state("guardrail_cross"));
        }
    }

    private static void plate(BuildingCanvas b, Box box, int y, BlockState material) {
        b.fill(box.left, y, box.front, box.right, y, box.back, material);
    }

    private static void roofEdge(BuildingCanvas b, Box box, int y) {
        for (int d : new int[]{box.front, box.back}) {
            b.fill(box.left, y + 1, d, box.right, y + 1, d, state("guardrail"));
        }
        for (int x : new int[]{box.left, box.right}) {
            b.fill(x, y + 1, box.front + 1, x, y + 1, box.back - 1, state("guardrail_cross"));
        }
    }

    private static void roofPlant(BuildingCanvas b, Box box, int y) {
        for (int x = box.left + 3; x <= box.right - 2; x += 6) {
            b.set(x, y + 1, box.back - 2, state("air_conditioner"));
            if ((x / 3) % 2 == 0) b.set(x, y + 1, box.front + 2, state("planter_tropical"));
        }
    }

    private record Box(int left, int front, int right, int back) {}
}

