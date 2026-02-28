package net.pozzums.reawakened.dimension;

import net.fabricmc.fabric.api.dimension.v1.FabricDimensions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.TeleportTarget;

/**
 * Handles sending players into and out of the Blood Plane dimension.
 * Uses FabricDimensions.teleport() which correctly initialises the dimension
 * on first visit (server.getWorld() returns null until then).
 */
public class BloodPlaneTeleporter {

    public static void sendToBloodPlane(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        ServerWorld bloodWorld = server.getWorld(ModDimensions.BLOOD_PLANE);
        if (bloodWorld == null) {
            player.sendMessage(net.minecraft.text.Text.literal(
                "§cBlood Plane dimension not found — is the dimension JSON registered?"), false);
            return;
        }

        // Land the player at their same XZ, Y=2 (just above the water layer at Y=1)
        double destX = player.getX();
        double destZ = player.getZ();
        float yaw    = player.getYaw();
        float pitch  = player.getPitch();

        FabricDimensions.teleport(player, bloodWorld,
            new TeleportTarget(
                new net.minecraft.util.math.Vec3d(destX, BloodPlaneChunkGenerator.SEA_LEVEL + 1.0, destZ),
                net.minecraft.util.math.Vec3d.ZERO,
                yaw,
                pitch
            )
        );
    }

    public static void returnToOverworld(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        ServerWorld overworld = server.getOverworld();
        double x = player.getX();
        double z = player.getZ();
        double y = overworld.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, (int) x, (int) z);

        FabricDimensions.teleport(player, overworld,
            new TeleportTarget(
                new net.minecraft.util.math.Vec3d(x, y, z),
                net.minecraft.util.math.Vec3d.ZERO,
                player.getYaw(),
                player.getPitch()
            )
        );
    }
}
