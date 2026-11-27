package dev.vicecity;

import dev.vicecity.city.CityLayout;
import dev.vicecity.content.CityBlocks;
import dev.vicecity.content.CityTab;
import dev.vicecity.city.MetroLayout;
import net.minecraft.commands.CommandSourceStack;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.vicecity.world.CityChunkGenerator;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ViceCity.ID)
public final class ViceCity {
    public static final String ID = "vicecity";
    public static final ResourceKey<Level> LEGACY_CITY =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(ID, "vice_city"));
    public static final ResourceKey<Level> CITY =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(ID, "vice_city_v2"));

    public ViceCity(FMLJavaModLoadingContext context) {
        CityBlocks.register(context.getModEventBus());
        CityTab.register(context.getModEventBus());
        CityChunkGenerator.REGISTRY.register(context.getModEventBus());
        MinecraftForge.EVENT_BUS.addListener(ViceCity::registerCommands);
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("vicecity")
                .executes(context -> arrive(context.getSource(), CITY, MetroLayout.city().network().arrival()))
                .then(Commands.literal("legacy")
                        .executes(context -> arrive(context.getSource(), LEGACY_CITY, CityLayout.demo().arrival()))));
    }

    private static int arrive(CommandSourceStack source, ResourceKey<Level> key, CityLayout.Point arrival)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel city = source.getServer().getLevel(key);
        if (city == null) {
            source.sendFailure(Component.translatable("command.vicecity.unavailable"));
            return 0;
        }
        boolean legacy = key.equals(LEGACY_CITY);
        String welcome = legacy ? "command.vicecity.arrived" : "command.vicecity.metro_arrived";
        return CityArrival.teleport(player, city, arrival, legacy ? -90F : 0F, welcome) ? 1 : 0;
    }
}

