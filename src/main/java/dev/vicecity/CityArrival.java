package dev.vicecity;

import dev.vicecity.city.CityLayout.Point;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

final class CityArrival {
    private CityArrival() {}

    static boolean teleport(ServerPlayer player, ServerLevel level, Point arrival, float yaw, String welcome) {
        for (int radius = 0; radius <= 6; radius++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    BlockPos feet = new BlockPos(arrival.x() + dx, arrival.y(), arrival.z() + dz);
                    if (!safe(level, feet)) continue;
                    if (!player.teleportTo(level, feet.getX() + 0.5, feet.getY(),
                            feet.getZ() + 0.5, Set.of(), yaw, 0F)) {
                        player.sendSystemMessage(Component.translatable("command.vicecity.blocked"));
                        return false;
                    }
                    player.resetFallDistance();
                    player.sendSystemMessage(Component.translatable(welcome));
                    return true;
                }
            }
        }
        player.sendSystemMessage(Component.translatable("command.vicecity.blocked"));
        return false;
    }

    private static boolean safe(ServerLevel level, BlockPos feet) {
        return level.getWorldBorder().isWithinBounds(feet)
                && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                && level.getBlockState(feet).isAir()
                && level.getBlockState(feet.above()).isAir();
    }
}

