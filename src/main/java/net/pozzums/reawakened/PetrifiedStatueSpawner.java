package net.pozzums.reawakened;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.pozzums.reawakened.entity.ModEntities;
import net.pozzums.reawakened.entity.PetrifiedPlayerEntity;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collection;

/**
 * Handles spawning a PetrifiedPlayerEntity statue when a player is killed
 * by Medusa's Wrath.
 *
 * Separated from Reawakened.java so it can be called directly from
 * PlayerDeathMixin without a circular class-loading dependency.
 */
public class PetrifiedStatueSpawner {

    public static void spawnStatue(ServerPlayerEntity victim, PlayerEntity killer) {
        if (!(victim.getWorld() instanceof ServerWorld serverWorld)) return;

        String victimName = victim.getName().getString();

        // Resolve skin
        GameProfile fullProfile = resolveProfile(victim);
        String skinValue = "";
        String skinSig   = "";
        Collection<Property> texProps = fullProfile.getProperties().get("textures");
        if (!texProps.isEmpty()) {
            Property tex = texProps.iterator().next();
            skinValue = tex.getValue()     != null ? tex.getValue()     : "";
            skinSig   = tex.hasSignature() ? tex.getSignature() : "";
        }
        boolean skinSlim = detectSlimSkin(skinValue);

        PetrifiedPlayerEntity statue = ModEntities.PETRIFIED_PLAYER.create(serverWorld);
        if (statue == null) return;

        statue.refreshPositionAndAngles(
                victim.getX(),
                victim.getY(),
                victim.getZ(),
                victim.getYaw(),
                0f);
        statue.headYaw = victim.headYaw;
        statue.bodyYaw = victim.bodyYaw;

        statue.setSkinData(skinValue, skinSig, skinSlim);
        statue.setVictimName(victimName);
        statue.capturePoseFromPlayer(victim);
        statue.setPersistent();
        statue.setCustomName(Text.literal("§7[Petrified] §f" + victimName));
        statue.setCustomNameVisible(true);

        serverWorld.spawnEntityAndPassengers(statue);

        serverWorld.playSound(null,
                victim.getBlockPos(),
                SoundEvents.BLOCK_STONE_BREAK,
                SoundCategory.PLAYERS,
                1.5f, 0.6f);

        killer.sendMessage(
                Text.literal("§7" + victimName + "§f has been turned to stone!"), false);
    }

    private static GameProfile resolveProfile(ServerPlayerEntity player) {
        GameProfile profile = player.getGameProfile();
        if (!profile.getProperties().get("textures").isEmpty()) return profile;
        try {
            return player.getServer().getSessionService().fillProfileProperties(profile, true);
        } catch (Exception e) {
            Reawakened.LOGGER.warn("[Medusa] Profile resolution failed for '{}': {}", profile.getName(), e.getMessage());
            return profile;
        }
    }

    private static boolean detectSlimSkin(String skinValue) {
        if (skinValue == null || skinValue.isBlank()) return false;
        try {
            String json = new String(Base64.getDecoder().decode(skinValue.trim()), StandardCharsets.UTF_8);
            return json.contains("\"slim\"");
        } catch (Exception e) {
            return false;
        }
    }
}
