package net.pozzums.reawakened;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.pozzums.reawakened.entity.ModEntities;
import net.pozzums.reawakened.entity.SoulCloneEntity;
import net.pozzums.reawakened.entity.SoulCloneSpawn;
import net.pozzums.reawakened.entity.VindicatorScytheSpawn;
import net.pozzums.reawakened.item.ModItems;
import net.pozzums.reawakened.particle.ModParticles;
import net.pozzums.reawakened.recipe.FletchingTableRecipes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collection;

public class Reawakened implements ModInitializer {
	public static final String MOD_ID = "reawakened";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final Identifier[] MANSION_LOOT_TABLES = {
		new Identifier("minecraft", "chests/woodland_mansion")
	};

	@Override
	public void onInitialize() {
		net.pozzums.reawakened.fluid.ModFluids.register();
		ModItems.registerModItems();
		ModParticles.registerParticles();
		net.pozzums.reawakened.block.ModBlocks.register();
		net.minecraft.registry.Registry.register(
			net.minecraft.registry.Registries.CHUNK_GENERATOR,
			new net.minecraft.util.Identifier(MOD_ID, "blood_plane"),
			net.pozzums.reawakened.dimension.BloodPlaneChunkGenerator.CODEC);
		ModEntities.register();
		FabricDefaultAttributeRegistry.register(ModEntities.SOUL_CLONE, SoulCloneEntity.createSoulCloneAttributes());
		FabricDefaultAttributeRegistry.register(ModEntities.PETRIFIED_PLAYER,
				MobEntity.createMobAttributes());
		SoulCloneSpawn.register();
		VindicatorScytheSpawn.register();
		registerLootTableInjections();
		registerScytheKillDrops();
		FletchingTableRecipes.register();
		PetrifyCommands.register();
		LOGGER.info("Reawakened initialized!");
	}

	private void registerScytheKillDrops() {
		ServerLivingEntityEvents.AFTER_DEATH.register((LivingEntity killed, DamageSource source) -> {
			if (!(source.getAttacker() instanceof PlayerEntity killer)) return;
			if (!killer.getMainHandStack().isOf(ModItems.REAPING_SCYTHE)) return;
			if (!(killed instanceof ServerPlayerEntity killedPlayer)) return;

			String victimName = killedPlayer.getName().getString();

			// Resolve the full GameProfile so we can embed the skin texture.
			GameProfile fullProfile = resolveProfile(killedPlayer.getServer(), killedPlayer.getGameProfile());

			// ── Extract skin data ───────────────────────────────────────────
			String skinValue = "";
			String skinSig   = "";
			Collection<Property> texProps = fullProfile.getProperties().get("textures");
			if (!texProps.isEmpty()) {
				Property tex = texProps.iterator().next();
				skinValue = tex.getValue() != null ? tex.getValue() : "";
				skinSig   = tex.hasSignature() ? tex.getSignature() : "";
				LOGGER.info("[SoulClone] Skin resolved for '{}': valueLen={}, hasSig={}",
						victimName, skinValue.length(), !skinSig.isEmpty());
			} else {
				LOGGER.warn("[SoulClone] No textures property for '{}' after resolution — skin will be default", victimName);
			}

			// Detect slim (Alex) model from the base64 texture JSON
			boolean skinSlim = detectSlimSkin(skinValue);

			// ── Capture victim's armor ──────────────────────────────────────
			// writeNbt() preserves full ItemStack NBT: enchantments, custom
			// names, lore, durability, attribute modifiers — everything.
			NbtList armorList = new NbtList();
			for (EquipmentSlot slot : new EquipmentSlot[]{
					EquipmentSlot.FEET, EquipmentSlot.LEGS,
					EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
				NbtCompound pieceNbt = new NbtCompound();
				killedPlayer.getEquippedStack(slot).writeNbt(pieceNbt);
				armorList.add(pieceNbt);
			}

			// ── Build the skull item ────────────────────────────────────────
			ItemStack skull = new ItemStack(Items.PLAYER_HEAD);
			NbtCompound itemNbt = skull.getOrCreateNbt();

			// BlockEntityTag is merged into the placed SkullBlockEntity's NBT.
			// Our SkullBlockEntityMixin reads/writes the rw_ keys so they
			// survive world save/load independently of vanilla's GameProfile
			// serialisation (which is async and may not have run yet).
			NbtCompound bet = new NbtCompound();

			// ── SkullOwner for vanilla skull texture display ────────────────
			// Vanilla reads this to texture the placed skull block.
			// Format expected: { Id, Name, Properties: { textures: [{Value, Signature}] } }
			NbtCompound skullOwner = new NbtCompound();
			skullOwner.putString("Name", victimName);
			if (fullProfile.getId() != null) {
				skullOwner.putUuid("Id", fullProfile.getId());
			}
			if (!skinValue.isEmpty()) {
				NbtCompound texEntry = new NbtCompound();
				texEntry.putString("Value", skinValue);
				if (!skinSig.isEmpty()) texEntry.putString("Signature", skinSig);

				NbtList texList = new NbtList();
				texList.add(texEntry);

				NbtCompound props = new NbtCompound();
				props.put("textures", texList);
				skullOwner.put("Properties", props);
			}
			bet.put("SkullOwner", skullOwner);

			// ── Our custom keys — read by SkullBlockEntityMixin ────────────
			// These are completely independent of vanilla's GameProfile path
			// and will NOT be lost on world save/reload.
			bet.putBoolean("rw_revivable",  true);
			bet.putString("rw_victimName",  victimName);
			bet.putString("rw_skinValue",   skinValue);
			bet.putString("rw_skinSig",     skinSig);
			bet.putBoolean("rw_skinSlim",   skinSlim);
			bet.put("rw_victimArmor",       armorList);

			itemNbt.put("BlockEntityTag", bet);

			killedPlayer.dropStack(skull);
			killedPlayer.dropStack(new ItemStack(ModItems.SOUL_ESSENCE));
		});
	}

	/**
	 * Ensures the GameProfile has the "textures" property.
	 * Calls fillProfileProperties() synchronously — the same call Minecraft
	 * itself makes in SkullBlockEntity.loadProperties().
	 */
	private static GameProfile resolveProfile(MinecraftServer server, GameProfile profile) {
		if (!profile.getProperties().get("textures").isEmpty()) return profile;
		try {
			return server.getSessionService().fillProfileProperties(profile, true);
		} catch (Exception e) {
			LOGGER.warn("[SoulClone] Profile resolution failed for '{}': {}", profile.getName(), e.getMessage());
			return profile;
		}
	}

	/** True if the base64 texture JSON contains the slim arm metadata. */
	private static boolean detectSlimSkin(String skinValue) {
		if (skinValue == null || skinValue.isBlank()) return false;
		try {
			String json = new String(Base64.getDecoder().decode(skinValue.trim()), StandardCharsets.UTF_8);
			return json.contains("\"slim\"");
		} catch (Exception e) {
			return false;
		}
	}

	private void registerLootTableInjections() {
		LootTableEvents.MODIFY.register((resourceManager, lootManager, id, tableBuilder, source) -> {
			for (Identifier mansionId : MANSION_LOOT_TABLES) {
				if (!mansionId.equals(id)) continue;
				tableBuilder.pool(
					LootPool.builder()
						.rolls(ConstantLootNumberProvider.create(1))
						.with(ItemEntry.builder(ModItems.REAPING_SCYTHE))
						.conditionally(RandomChanceLootCondition.builder(0.15f))
						.build()
				);
			}
		});
	}
}
