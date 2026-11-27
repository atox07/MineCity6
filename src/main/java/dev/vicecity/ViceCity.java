package dev.vicecity;

import dev.vicecity.city.CityLayout;
import dev.vicecity.content.CityBlocks;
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
    public static final ResourceKey<Level> CITY =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(ID, "vice_city"));

    public ViceCity(FMLJavaModLoadingContext context) {
        CityBlocks.register(context.getModEventBus());
        CityChunkGenerator.REGISTRY.register(context.getModEventBus());
        MinecraftForge.EVENT_BUS.addListener(ViceCity::registerCommands);
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("vicecity").executes(context -> {
            var source = context.getSource();
            ServerPlayer player = source.getPlayerOrException();
            ServerLevel city = player.serverLevel().getServer().getLevel(CITY);
            if (city == null) {
                source.sendFailure(Component.translatable("command.vicecity.unavailable"));
                return 0;
            }
            return CityArrival.teleport(player, city, CityLayout.demo().arrival()) ? 1 : 0;
        }));
    }
}

