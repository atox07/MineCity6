package dev.vicecity.content;

import dev.vicecity.ViceCity;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Palette registry. Source assets use the same stable block IDs. */
public final class CityBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ViceCity.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ViceCity.ID);
    private static final Map<String, RegistryObject<Block>> PALETTE = new LinkedHashMap<>();
    static final RegistryObject<Item> CATALOG_ICON = ITEMS.register("city_catalog", () -> new Item(new Item.Properties()));

    static {
        cubes(0, "asphalt", "paint_white", "paint_gold", "paint_blue", "sidewalk", "curb", "pavers",
                "terrazzo", "stucco_coral", "stucco_mint", "stucco_ivory", "stucco_lavender",
                "deco_trim", "roof_tar", "boardwalk", "palm_bark", "fuel_brand");
        cubes(12, "neon_coral", "neon_mint", "neon_gold");
        object("palm_crown", 0, false, new int[]{0, 0, 0, 16, 13, 16});
        object("lamp_post", 0, true, new int[]{6, 0, 6, 10, 16, 10});
        object("street_lamp", 15, true, new int[]{2, 1, 2, 14, 12, 14});
        object("traffic_signal", 5, true, new int[]{4, 0, 4, 12, 16, 12});
        object("wall_light", 14, false, new int[]{3, 3, 3, 13, 13, 13});
        object("bench", 0, true, new int[]{1, 5, 3, 15, 9, 13}, new int[]{2, 0, 4, 4, 5, 12},
                new int[]{12, 0, 4, 14, 5, 12}, new int[]{1, 9, 11, 15, 15, 13});
        object("planter", 0, true, new int[]{1, 0, 1, 15, 8, 15}, new int[]{3, 8, 3, 13, 16, 13});
        object("waste_bin", 0, true, new int[]{3, 0, 3, 13, 14, 13});
        object("fuel_pump", 0, true, new int[]{3, 0, 3, 13, 16, 13});
        object("shelf", 0, true, new int[]{1, 0, 2, 15, 16, 14});
        object("counter", 0, true, new int[]{0, 0, 2, 16, 14, 14});
        object("sofa", 0, true, new int[]{0, 0, 1, 16, 8, 15}, new int[]{0, 8, 12, 16, 15, 15});
        object("table", 0, true, new int[]{1, 10, 1, 15, 13, 15}, new int[]{6, 0, 6, 10, 10, 10});
        object("cot", 0, true, new int[]{0, 0, 0, 16, 9, 16});
        object("sink", 0, true, new int[]{2, 0, 2, 14, 13, 14});
        cubes(0, "panel_indigo", "panel_sand", "cladding_steel", "road_concrete");
        cubes(12, "neon_violet");
        object("dumpster", 0, true, new int[]{1,1,2,15,15,14});
        object("promenade_bench", 0, true, new int[]{0,5,2,16,8,14}, new int[]{0,8,12,16,13,14});
        object("hydrant", 0, true, new int[]{4,0,4,12,14,12});
        object("barrier", 0, true, new int[]{0,0,3,16,12,13});
        object("road_sign", 0, true, new int[]{6,0,6,10,16,10});
        object("electrical_box", 0, true, new int[]{2,0,2,14,15,14});
        object("air_conditioner", 0, true, new int[]{1,0,2,15,11,14});
        object("planter_tropical", 0, true, new int[]{0,0,2,16,11,14});
        object("parasol", 0, false, new int[]{0,11,0,16,16,16});
        object("lounger", 0, true, new int[]{3,0,0,13,5,16}, new int[]{3,5,11,13,9,16});
        object("bus_shelter", 4, true, new int[]{0,14,0,16,16,16}, new int[]{0,0,12,16,14,16});
        object("neon_blade", 12, false, new int[]{1,2,5,15,14,11});
        object("parking_meter", 0, true, new int[]{5,0,5,11,16,11});
        object("guardrail", 0, true, new int[]{0,0,6,16,13,10});
        object("guardrail_cross", 0, true, new int[]{6,0,0,10,13,16});
        object("dune_grass", 0, false, new int[]{1,0,3,15,13,13});
        for (String badge : new String[]{"hotel", "apartment", "shop", "market", "fuel", "office", "parking",
                "pelican", "marina", "tower", "works"}) {
            object("sign_" + badge, 8, false, new int[]{0, 0, 2, 16, 16, 14});
        }
    }

    private CityBlocks() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    public static BlockState state(String id) {
        var block = PALETTE.get(id);
        if (block == null) throw new IllegalArgumentException("Unknown city block: " + id);
        return block.get().defaultBlockState();
    }

    private static void cubes(int light, String... ids) {
        for (String id : ids) add(id, () -> new Block(properties(light)));
    }

    private static void object(String id, int light, boolean collision, int[]... boxes) {
        VoxelShape shape = Shapes.empty();
        for (int[] box : boxes) {
            shape = Shapes.or(shape, Block.box(box[0], box[1], box[2], box[3], box[4], box[5]));
        }
        VoxelShape outline = shape;
        add(id, () -> {
            var properties = properties(light).noOcclusion();
            if (!collision) properties.noCollission();
            return new FixtureBlock(properties, outline);
        });
    }

    private static void add(String id, java.util.function.Supplier<Block> supplier) {
        var block = BLOCKS.register(id, supplier);
        PALETTE.put(id, block);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static BlockBehaviour.Properties properties(int light) {
        return BlockBehaviour.Properties.of().strength(1.5F, 6F).sound(SoundType.STONE)
                .lightLevel(state -> light);
    }

    private static final class FixtureBlock extends Block {
        private final VoxelShape outline;

        private FixtureBlock(Properties properties, VoxelShape outline) {
            super(properties.dynamicShape());
            this.outline = outline;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return outline;
        }
    }
}

