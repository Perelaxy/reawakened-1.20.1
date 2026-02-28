package net.pozzums.reawakened.entity;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.SkullBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SkullBlockEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.pozzums.reawakened.Reawakened;
import net.pozzums.reawakened.item.ModItems;
import net.pozzums.reawakened.item.RevivalScrollItem;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class SoulCloneSpawn {

    private static final Map<UUID, Set<String>> ACTIVE_CLONES = new HashMap<>();

    private static final EquipmentSlot[] ALL_SLOTS = {
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
            EquipmentSlot.FEET, EquipmentSlot.LEGS,
            EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    // Stored order in rw_victimArmor: FEET=0, LEGS=1, CHEST=2, HEAD=3
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS,
            EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    public static void register() {
        UseBlockCallback.EVENT.register(SoulCloneSpawn::onScrollUse);
    }

    public static void markCloneAlive(UUID ownerUuid, String victimName) {
        ACTIVE_CLONES.computeIfAbsent(ownerUuid, k -> new HashSet<>()).add(victimName.toLowerCase());
    }

    public static void markCloneDead(UUID ownerUuid, String victimName) {
        Set<String> set = ACTIVE_CLONES.get(ownerUuid);
        if (set != null) set.remove(victimName.toLowerCase());
    }

    public static boolean isCloneAlive(UUID ownerUuid, String victimName) {
        Set<String> set = ACTIVE_CLONES.get(ownerUuid);
        return set != null && set.contains(victimName.toLowerCase());
    }

    private static ActionResult onScrollUse(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        if (world.isClient()) return ActionResult.PASS;
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (!(world instanceof ServerWorld serverWorld)) return ActionResult.PASS;

        BlockPos pos = hit.getBlockPos();

        if (!(world.getBlockState(pos).getBlock() instanceof SkullBlock skullBlock)) return ActionResult.PASS;
        if (skullBlock.getSkullType() != SkullBlock.Type.PLAYER) return ActionResult.PASS;

        ItemStack scroll = findScrollWithUses(player);
        if (scroll == null) return ActionResult.PASS;

        BlockEntity be = world.getBlockEntity(pos);
        if (!(be instanceof SkullBlockEntity)) return ActionResult.PASS;

        NbtCompound nbt = be.createNbt();
        Reawakened.LOGGER.info("[SoulClone] Skull NBT keys: {}", nbt.getKeys());

        // ── All our data lives under rw_ keys, written by Reawakened.java
        // and persisted by SkullBlockEntityMixin. We never rely on SkullOwner
        // because vanilla's async profile resolution may not have run yet.
        if (!nbt.getBoolean("rw_revivable")) {
            // Not a skull we created — silently ignore
            return ActionResult.PASS;
        }

        String victimName = nbt.getString("rw_victimName");
        if (victimName.isBlank()) {
            player.sendMessage(Text.literal("§cThis skull has no soul bound to it."), true);
            return ActionResult.SUCCESS;
        }

        if (isCloneAlive(player.getUuid(), victimName)) {
            player.sendMessage(Text.literal("§cThe soul of §d" + victimName + "§c already walks among the living."), true);
            return ActionResult.SUCCESS;
        }

        String  skinValue = nbt.getString("rw_skinValue");
        String  skinSig   = nbt.getString("rw_skinSig");
        boolean skinSlim  = nbt.getBoolean("rw_skinSlim");

        NbtList armorNbt = nbt.contains("rw_victimArmor", 9)
                ? nbt.getList("rw_victimArmor", 10)
                : new NbtList();

        Reawakened.LOGGER.info("[SoulClone] Spawning clone for '{}': skinPresent={}, slim={}, armorSlots={}",
                victimName, !skinValue.isBlank(), skinSlim, armorNbt.size());

        // ── Create and position the clone ───────────────────────────────────
        SoulCloneEntity clone = ModEntities.SOUL_CLONE.create(serverWorld);
        if (clone == null) return ActionResult.PASS;

        clone.refreshPositionAndAngles(
                pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                player.getYaw(), 0f);

        clone.setOwner(player);
        clone.setVictimName(victimName);
        clone.setSkinData(skinValue, skinSig, skinSlim);
        clone.setPersistent();
        clone.setCustomName(Text.literal("§5☠ " + victimName));
        clone.setCustomNameVisible(true);

        // Spawn first so the entity exists in the world, THEN initialize.
        // ZombieEntity.initialize() overwrites equipment — we equip AFTER.
        serverWorld.spawnEntityAndPassengers(clone);
        clone.initialize(serverWorld, serverWorld.getLocalDifficulty(pos),
                SpawnReason.MOB_SUMMONED, null, null);

        // Zero every drop chance (covers whatever initialize() may have set)
        for (EquipmentSlot slot : ALL_SLOTS) {
            clone.setEquipmentDropChance(slot, 0.0f);
        }

        // Victim's armor with full enchants/NBT preserved
        for (int i = 0; i < ARMOR_SLOTS.length && i < armorNbt.size(); i++) {
            ItemStack piece = ItemStack.fromNbt(armorNbt.getCompound(i));
            if (!piece.isEmpty()) {
                clone.equipStack(ARMOR_SLOTS[i], piece);
            }
        }

        markCloneAlive(player.getUuid(), victimName);

        // Remove the skull block and consume one scroll use
        world.removeBlock(pos, false);

        RevivalScrollItem.consumeUse(scroll);
        if (RevivalScrollItem.getUsesRemaining(scroll) <= 0 && !player.isCreative()) {
            scroll.decrement(1);
        }

        serverWorld.playSound(null, pos, SoundEvents.ENTITY_WITHER_SPAWN,
                SoundCategory.HOSTILE, 0.5f, 1.8f);
        player.sendMessage(Text.literal("§5The soul of §d" + victimName + "§5 rises to serve you."), true);

        return ActionResult.SUCCESS;
    }

    private static ItemStack findScrollWithUses(PlayerEntity player) {
        for (Hand h : Hand.values()) {
            ItemStack s = player.getStackInHand(h);
            if (s.isOf(ModItems.REVIVAL_SCROLL) && RevivalScrollItem.getUsesRemaining(s) > 0)
                return s;
        }
        return null;
    }
}
