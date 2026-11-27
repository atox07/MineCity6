package dev.vicecity.content;

import dev.vicecity.ViceCity;
import java.util.Comparator;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class CityTab {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ViceCity.ID);

    static {
        TABS.register("catalog", () -> CreativeModeTab.builder()
                .title(Component.translatable("item_group.vicecity.catalog"))
                .icon(() -> new ItemStack(CityBlocks.CATALOG_ICON.get()))
                .displayItems((parameters, output) -> ForgeRegistries.ITEMS.getEntries().stream()
                        .filter(entry -> entry.getKey().location().getNamespace().equals(ViceCity.ID))
                        .sorted(Comparator.<Map.Entry<ResourceKey<Item>, Item>>comparingInt(
                                        entry -> category(entry.getKey().location()))
                                .thenComparing(entry -> entry.getKey().location().getPath()))
                        .forEach(entry -> output.accept(entry.getValue())))
                .build());
    }

    private static int category(ResourceLocation id) {
        String key = id.getPath();
        if (key.equals("city_catalog")) return 0;
        if (key.matches("asphalt|paint_.*|sidewalk|curb|guardrail|traffic_.*|road_.*|parking_meter|bus_shelter|barrier")) return 1;
        if (key.matches("stucco_.*|deco_.*|roof_.*|pavers|boardwalk|terrazzo|panel_.*|cladding_.*")) return 2;
        if (key.matches("lamp_.*|street_lamp|wall_light|neon_.*|sign_.*")) return 3;
        if (key.matches("palm_.*|planter_.*|planter")) return 4;
        return 5;
    }

    private CityTab() {}

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}

