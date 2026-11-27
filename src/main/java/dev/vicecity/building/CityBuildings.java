package dev.vicecity.building;

import dev.vicecity.city.CityLayout.Kind;
import dev.vicecity.city.CityLayout.Parcel;
import dev.vicecity.world.ChunkCanvas;
import dev.vicecity.world.Streetscape;
import java.util.Locale;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static dev.vicecity.content.CityBlocks.state;

public final class CityBuildings {
    static final int STORY = 6;
    private CityBuildings() {}

    public static void paint(Parcel parcel, int ground, ChunkCanvas canvas) {
        int front = parcel.entrance().z();
        var lot = new BuildingCanvas(canvas, parcel.minX(), front, parcel.maxX() - parcel.minX(),
                parcel.maxZ() - parcel.minZ(), ground, parcel.north());
        switch (parcel.kind()) {
            case PARK -> Plazas.park(lot);
            case PARKING -> Plazas.parking(lot);
            case FUEL -> fuel(lot, parcel);
            default -> building(lot, parcel, parcel.entrance().x() - parcel.minX());
        }
    }

    private static void building(BuildingCanvas b, Parcel p, int entrance) {
        var wall = state("stucco_" + p.palette());
        var trim = state("deco_trim");
        var floor = p.kind() == Kind.APARTMENT ? state("boardwalk") : state("terrazzo");
        var roof = state("roof_tar");
        var glass = switch (p.kind()) {
            case OFFICE -> Blocks.CYAN_STAINED_GLASS.defaultBlockState();
            case HOTEL -> Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
            case SHOP, MARKET, FUEL -> Blocks.GLASS.defaultBlockState();
            default -> Blocks.WHITE_STAINED_GLASS.defaultBlockState();
        };

        for (int story = 0; story < p.floors(); story++) {
            int y = b.ground + story * STORY;
            b.fill(0, y, 0, b.width, y, b.depth, floor);
            facade(b, p, y, wall, trim, glass, story);
            Interiors.furnish(b, p, y, story, wall, entrance);
        }

        int top = b.ground + STORY * p.floors();
        b.fill(0, top, 0, b.width, top, b.depth, roof);
        for (int step = 0; step < p.floors() - 1; step++) b.stairs(b.ground + STORY * step);
        roofline(b, p, top, trim, wall, entrance);

        int y = b.ground;
        b.fill(entrance - 3, y, -2, entrance + 4, y, 1, state("pavers"));
        b.doors(entrance, y + 1, 0, true, b.inward().getOpposite());
        var neon = neon(p.palette());
        b.fill(entrance - 4, y + 4, -2, entrance + 5, y + 4, 0, trim);
        b.fill(entrance - 4, y + 4, -3, entrance + 5, y + 4, -3, neon);
        b.set(entrance, y + 5, -1, state("sign_" + p.kind().name().toLowerCase(Locale.ROOT)));
        b.set(entrance - 2, y + 3, -1, state("wall_light"));
        b.set(entrance + 3, y + 3, -1, state("wall_light"));
    }

    private static BlockState neon(String palette) {
        return switch (palette) {
            case "coral", "lavender" -> state("neon_coral");
            case "mint" -> state("neon_mint");
            default -> state("neon_gold");
        };
    }

    private static void facade(BuildingCanvas b, Parcel p, int y, BlockState wall, BlockState trim,
                               BlockState glass, int story) {
        b.fill(0, y + 1, 0, b.width, y + 5, 0, wall);
        b.fill(0, y + 1, b.depth, b.width, y + 5, b.depth, wall);
        b.fill(0, y + 1, 1, 0, y + 5, b.depth - 1, wall);
        b.fill(b.width, y + 1, 1, b.width, y + 5, b.depth - 1, wall);
        boolean storefront = story == 0 && (p.kind() == Kind.SHOP || p.kind() == Kind.MARKET ||
                p.kind() == Kind.FUEL || p.kind() == Kind.OFFICE);
        int module = p.kind() == Kind.OFFICE ? 8 : p.kind() == Kind.HOTEL ? 6 : 7;
        int opening = storefront ? 4 : p.kind() == Kind.OFFICE ? 5 : 2;
        for (int x = 2; x + opening <= b.width - 2; x += module) {
            for (int d : new int[]{0, b.depth}) {
                b.fill(x, y + (storefront ? 1 : 2), d, x + opening - 1, y + 4, d, glass);
                if (!storefront) b.fill(x - 1, y + 1, d, x + opening, y + 1, d, trim);
            }
            if (story > 0 && p.kind() == Kind.APARTMENT && x % 2 == 0) {
                b.fill(x - 1, y, -2, x + opening, y, -1, trim);
                b.fill(x - 1, y + 1, -2, x + opening, y + 1, -2, Blocks.IRON_BARS.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.IronBarsBlock.EAST, true)
                        .setValue(net.minecraft.world.level.block.IronBarsBlock.WEST, true));
                b.fill(x, y + 1, 0, x + 1, y + 2, 0, Blocks.AIR.defaultBlockState());
                b.doors(x, y + 1, 0, false, b.inward().getOpposite());
            }
        }
        for (int d = 3; d + 2 < b.depth - 2; d += 6) {
            b.fill(0, y + 2, d, 0, y + 4, d + 2, glass);
            b.fill(b.width, y + 2, d, b.width, y + 4, d + 2, glass);
        }
        if (p.kind() == Kind.HOTEL) {
            for (int x : new int[]{1, b.width / 2 - 7, b.width / 2 + 7, b.width - 1}) {
                b.fill(x, y + 1, -1, x, y + 5, -1, trim);
            }
            b.fill(0, y + 5, -1, b.width, y + 5, -1, story == 0 ? neon(p.palette()) : trim);
        } else if (p.kind() == Kind.OFFICE || p.kind() == Kind.APARTMENT) {
            b.fill(0, y + 5, 0, b.width, y + 5, 0, trim);
        }
    }

    private static void roofline(BuildingCanvas b, Parcel p, int y, BlockState trim,
                                 BlockState wall, int entrance) {
        b.fill(0, y + 1, 0, b.width, y + 1, 0, trim);
        b.fill(0, y + 1, b.depth, b.width, y + 1, b.depth, trim);
        b.fill(0, y + 1, 1, 0, y + 1, b.depth - 1, trim);
        b.fill(b.width, y + 1, 1, b.width, y + 1, b.depth - 1, trim);
        if (p.kind() == Kind.HOTEL) {
            for (int step = 0; step < 3; step++) {
                int half = 13 - 4 * step;
                b.fill(entrance - half, y + 1 + step * 2, 0, entrance + half, y + 2 + step * 2, 5 + step, wall);
                b.fill(entrance - half, y + 2 + step * 2, 0, entrance + half, y + 2 + step * 2, 0, neon(p.palette()));
            }
            b.fill(entrance, y + 7, 3, entrance, y + 9, 3, state("lamp_post"));
            b.set(entrance, y + 10, 3, state("neon_gold"));
        } else if (p.kind() == Kind.OFFICE) {
            b.fill(3, y + 1, b.depth - 10, 15, y + 4, b.depth - 4, wall);
            b.fill(2, y + 5, b.depth - 11, 16, y + 5, b.depth - 3, trim);
        } else if (p.kind() == Kind.APARTMENT) {
            for (int x = 5; x < b.width - 4; x += 7) b.set(x, y + 2, 0, state("planter"));
        }
        for (int x = 10; x < b.width - 8; x += 12) {
            b.fill(x, y + 1, b.depth / 2, x + 2, y + 1, b.depth / 2 + 2,
                    Blocks.POLISHED_ANDESITE.defaultBlockState());
        }
    }

    private static void fuel(BuildingCanvas lot, Parcel p) {
        int y = lot.ground;
        lot.fill(0, y, 0, lot.width, y, lot.depth, state("asphalt"));
        var shop = new BuildingCanvas(lot.canvas, lot.x0 + 2, lot.front, 26, 14, y, lot.north);
        building(shop, p, p.entrance().x() - shop.x0);
        var brand = state("fuel_brand");
        int left = 33, right = lot.width - 3, back = lot.depth - 3;
        for (int x : new int[]{left, right}) {
            for (int d : new int[]{4, back - 2}) {
                lot.fill(x, y + 1, d, x, y + 5, d, brand);
            }
        }
        lot.fill(left - 2, y + 6, 2, right + 2, y + 6, back, state("deco_trim"));
        lot.fill(left - 2, y + 7, 2, right + 2, y + 7, 2, brand);
        lot.fill(left - 2, y + 5, 2, right + 2, y + 5, 2, state("neon_coral"));
        for (int x = left + 5; x <= right - 4; x += 8) {
            for (int d : new int[]{8, back - 6}) {
                lot.fill(x, y, d - 1, x, y, d + 1, state("curb"));
                lot.set(x, y + 1, d, state("fuel_pump"));
                lot.set(x, y + 5, d, state("wall_light"));
            }
        }
        lot.set(right, y + 8, 2, state("sign_fuel"));
        Plazas.stripes(lot, 5, 30, 19, Math.min(26, lot.depth - 1));
    }
}

