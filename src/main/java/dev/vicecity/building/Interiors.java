package dev.vicecity.building;

import dev.vicecity.city.CityLayout.Kind;
import dev.vicecity.city.CityLayout.Parcel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static dev.vicecity.content.CityBlocks.state;

final class Interiors {
    private Interiors() {}

    static void furnish(BuildingCanvas b, Parcel p, int y, int story, BlockState wall, int entrance) {
        int hall = b.depth / 2;
        for (int x = 8; x < b.width - 3; x += 8) b.set(x, y + 5, hall, state("wall_light"));
        b.set(6, y + 5, 10, state("wall_light"));
        if (p.kind() == Kind.MARKET || p.kind() == Kind.SHOP || p.kind() == Kind.FUEL) {
            retail(b, p, y, story, wall, entrance);
        } else if (p.kind() == Kind.OFFICE) {
            office(b, y, wall, entrance);
        } else if (p.kind() == Kind.HOTEL && story == 0) {
            hotelLobby(b, y, wall, entrance);
        } else {
            suites(b, y, wall, p.kind() == Kind.APARTMENT, story, entrance);
        }
    }

    private static void retail(BuildingCanvas b, Parcel p, int y, int story, BlockState wall, int entrance) {
        int stock = b.depth - 6;
        b.fill(1, y + 1, stock, b.width - 1, y + 4, stock, wall);
        b.doors(b.width - 6, y + 1, stock, true, b.inward());
        for (int x = 3; x < b.width - 3; x += 4) b.set(x, y + 1, b.depth - 2, state("shelf"));
        int firstShelf = p.floors() > 1 ? 9 : 5;
        for (int x = firstShelf; x < b.width - 5; x += 5) {
            if (Math.abs(x - entrance) <= 2) continue;
            for (int d = 6; d < stock - 1; d++) {
                if (p.kind() == Kind.SHOP && (x / 5 + d / 3 + story) % 3 == 0) {
                    b.set(x, y + 1, d, state("table"));
                } else {
                    b.set(x, y + 1, d, state("shelf"));
                }
            }
            b.set(x, y + 5, stock - 2, state("wall_light"));
        }
        b.fill(entrance + 5, y + 1, 4, entrance + 8, y + 1, 4, state("counter"));
        b.set(entrance + 9, y + 1, 4, state("waste_bin"));
        b.set(b.width - 3, y + 1, stock + 3, state("sink"));
    }

    private static void hotelLobby(BuildingCanvas b, int y, BlockState wall, int entrance) {
        b.fill(entrance - 5, y, 1, entrance + 5, y, b.depth - 2, Blocks.RED_TERRACOTTA.defaultBlockState());
        b.fill(entrance + 7, y + 1, 6, entrance + 13, y + 1, 6, state("counter"));
        for (int x : new int[]{10, b.width - 9, entrance - 12, entrance + 13}) {
            b.set(x, y + 1, 11, state("sofa"));
            b.set(x, y + 1, 9, state("table"));
            b.set(x + 1, y + 1, 12, state("planter"));
            b.set(x, y + 5, 10, state("wall_light"));
        }
        int back = b.depth - 7;
        b.fill(8, y + 1, back, b.width - 1, y + 4, back, wall);
        b.doors(entrance, y + 1, back, true, b.inward());
        b.fill(b.width - 12, y + 1, b.depth - 3, b.width - 4, y + 1, b.depth - 3, state("shelf"));
        b.set(10, y + 1, b.depth - 3, state("sink"));
    }

    private static void suites(BuildingCanvas b, int y, BlockState wall, boolean apartments, int story, int entrance) {
        int hall = b.depth / 2;
        int stride = apartments ? 12 : 9;
        int start = 8;
        b.fill(start, y + 1, hall - 2, b.width - 1, y + 4, hall - 2, wall);
        b.fill(start, y + 1, hall + 2, b.width - 1, y + 4, hall + 2, wall);
        // A clear entrance aisle joins the street door to the apartment corridor.
        if (story == 0) b.doors(entrance, y + 1, hall - 2, true, b.inward());
        for (int x = start; x < b.width - 4; x += stride) {
            int end = Math.min(x + stride, b.width);
            if (b.width - end < 5) end = b.width;
            for (boolean front : new boolean[]{true, false}) {
                int partition = hall + (front ? -2 : 2);
                int low = front ? 1 : partition + 1;
                int high = front ? partition - 1 : b.depth - 1;
                boolean lobbyAisle = story == 0 && front && entrance >= x - 1 && entrance <= end + 1;
                if (lobbyAisle && x <= entrance && entrance < end) {
                    b.fill(entrance, y, 1, entrance + 1, y, partition - 1, state("pavers"));
                }
                if (!lobbyAisle) {
                    b.fill(x, y + 1, low, x, y + 4, high, wall);
                    b.doors(x + 2, y + 1, partition, false, front ? b.inward().getOpposite() : b.inward());
                    b.fill(end - 3, y + 1, front ? 2 : b.depth - 3, end - 2, y + 1,
                            front ? 3 : b.depth - 2, state("cot"));
                    b.set(x + 2, y + 1, front ? 2 : b.depth - 2, state(apartments ? "counter" : "sink"));
                    b.set(x + 3, y + 1, front ? 5 : b.depth - 5, state("table"));
                    if (apartments) b.set(end - 2, y + 1, front ? high - 2 : low + 2, state("sofa"));
                }
                b.set(x + 3, y + 5, (low + high) / 2, state("wall_light"));
            }
            if (end == b.width) break;
        }
    }

    private static void office(BuildingCanvas b, int y, BlockState wall, int entrance) {
        int conference = b.depth - 9;
        b.fill(8, y + 1, conference, b.width - 1, y + 4, conference, wall);
        b.fill(12, y + 2, conference, b.width - 4, y + 3, conference, Blocks.CYAN_STAINED_GLASS.defaultBlockState());
        b.doors(entrance, y + 1, conference, true, b.inward());
        int divider = b.width / 2;
        b.fill(divider, y + 1, conference + 1, divider, y + 4, b.depth - 1, wall);
        for (int x = 10; x < b.width - 5; x += 7) {
            if (Math.abs(x - entrance) <= 3) continue;
            for (int d = 5; d < conference - 2; d += 5) {
                b.fill(x, y + 1, d, x + 2, y + 1, d, state("counter"));
                b.set(x + 1, y + 1, d + 2, state("sofa"));
            }
            if (x != divider) b.set(x, y + 1, b.depth - 4, state("table"));
        }
        b.set(divider - 4, y + 5, b.depth - 4, state("wall_light"));
        b.set(divider + 4, y + 5, b.depth - 4, state("wall_light"));
        b.doors(divider + 3, y + 1, conference, false, b.inward());
    }
}

