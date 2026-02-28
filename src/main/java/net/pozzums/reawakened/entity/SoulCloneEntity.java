package net.pozzums.reawakened.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.World;

import java.util.UUID;

public class SoulCloneEntity extends ZombieEntity {

    // ── Tracked (server→client synced) data ────────────────────────────────

    private static final TrackedData<String>  SKIN_VALUE =
            DataTracker.registerData(SoulCloneEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<String>  SKIN_SIG =
            DataTracker.registerData(SoulCloneEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Boolean> SKIN_SLIM =
            DataTracker.registerData(SoulCloneEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<String>  VICTIM_NAME_TRACKED =
            DataTracker.registerData(SoulCloneEntity.class, TrackedDataHandlerRegistry.STRING);

    // ── Server-only fields ──────────────────────────────────────────────────

    private static final String OWNER_KEY       = "OwnerUUID";
    private static final String VICTIM_NAME_KEY = "VictimName";
    private static final String SKIN_VALUE_KEY  = "SkinValue";
    private static final String SKIN_SIG_KEY    = "SkinSignature";
    private static final String SKIN_SLIM_KEY   = "SkinSlim";

    private UUID ownerUuid = null;

    // ── Owner cache — avoid world lookup every canTarget call ───────────────
    // Invalidated when the owner is null or no longer online.
    private PlayerEntity cachedOwner     = null;
    private int          ownerCacheTicks = 0;
    private static final int OWNER_CACHE_TTL = 40; // re-check every 2 seconds

    // ── Constructor ─────────────────────────────────────────────────────────

    public SoulCloneEntity(EntityType<? extends ZombieEntity> type, World world) {
        super(type, world);
        this.setPersistent();
        setAllDropChancesZero();
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        this.dataTracker.startTracking(SKIN_VALUE,          "");
        this.dataTracker.startTracking(SKIN_SIG,            "");
        this.dataTracker.startTracking(SKIN_SLIM,           false);
        this.dataTracker.startTracking(VICTIM_NAME_TRACKED, "");
    }

    public static DefaultAttributeContainer.Builder createSoulCloneAttributes() {
        return ZombieEntity.createZombieAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH,     20.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,   5.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED,  0.3)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE,   32.0);
    }

    // ── Equipment ───────────────────────────────────────────────────────────

    @Override
    protected void initEquipment(net.minecraft.util.math.random.Random random,
                                 LocalDifficulty difficulty) {
        this.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        this.setEquipmentDropChance(net.minecraft.entity.EquipmentSlot.MAINHAND, 0.0f);
    }

    /** Set all equipment drop chances to zero in one place. */
    private void setAllDropChancesZero() {
        for (net.minecraft.entity.EquipmentSlot slot : net.minecraft.entity.EquipmentSlot.values()) {
            this.setEquipmentDropChance(slot, 0.0f);
        }
    }

    @Override
    protected void dropEquipment(DamageSource source, int lootingMultiplier, boolean allowDrops) {}

    @Override
    protected void dropLoot(DamageSource damageSource, boolean causedByPlayer) {}

    // ── Misc ────────────────────────────────────────────────────────────────

    @Override public boolean isFireImmune() { return true; }
    @Override public boolean isUndead()     { return false; }

    // ── Skin data ───────────────────────────────────────────────────────────

    public void setSkinData(String value, String signature, boolean slim) {
        this.dataTracker.set(SKIN_VALUE, value     != null ? value     : "");
        this.dataTracker.set(SKIN_SIG,   signature != null ? signature : "");
        this.dataTracker.set(SKIN_SLIM,  slim);
    }

    public String  getSkinValue()     { return this.dataTracker.get(SKIN_VALUE); }
    public String  getSkinSignature() { return this.dataTracker.get(SKIN_SIG); }
    public boolean isSkinSlim()       { return this.dataTracker.get(SKIN_SLIM); }

    // ── Victim name ─────────────────────────────────────────────────────────

    public void setVictimName(String name) {
        this.dataTracker.set(VICTIM_NAME_TRACKED, name != null ? name : "");
    }

    public String getVictimNameForRenderer() {
        return this.dataTracker.get(VICTIM_NAME_TRACKED);
    }

    // ── Owner ───────────────────────────────────────────────────────────────

    public void setOwner(PlayerEntity player) {
        this.ownerUuid   = player.getUuid();
        this.cachedOwner = player;
    }

    /**
     * Returns the owner player, using a short-lived cache so we don't do a
     * UUID lookup through the world every single tick / canTarget call.
     */
    public PlayerEntity getOwner() {
        if (ownerUuid == null) return null;
        if (!(getWorld() instanceof ServerWorld sw)) return null;

        // Refresh cache every OWNER_CACHE_TTL ticks or if the cached ref went stale
        if (cachedOwner == null || !cachedOwner.isAlive()
                || ownerCacheTicks++ >= OWNER_CACHE_TTL) {
            ownerCacheTicks = 0;
            cachedOwner = (PlayerEntity) sw.getPlayerByUuid(ownerUuid);
        }
        return cachedOwner;
    }

    @Override
    public boolean canTarget(LivingEntity target) {
        if (target instanceof PlayerEntity player) {
            if (ownerUuid != null && ownerUuid.equals(player.getUuid())) return false;
        }
        if (target instanceof SoulCloneEntity) return false;
        return super.canTarget(target);
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        String name = getVictimNameForRenderer();
        if (ownerUuid != null && !name.isBlank())
            SoulCloneSpawn.markCloneDead(ownerUuid, name);
    }

    // ── Goals ───────────────────────────────────────────────────────────────

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.0, true));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        this.goalSelector.add(7, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, HostileEntity.class, true));
        this.targetSelector.add(3, new OwnerHurtByTargetGoal(this));
    }

    // ── NBT ─────────────────────────────────────────────────────────────────

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (ownerUuid != null) nbt.putUuid(OWNER_KEY, ownerUuid);
        nbt.putString(VICTIM_NAME_KEY, getVictimNameForRenderer());
        nbt.putString(SKIN_VALUE_KEY,  getSkinValue());
        nbt.putString(SKIN_SIG_KEY,    getSkinSignature());
        nbt.putBoolean(SKIN_SLIM_KEY,  isSkinSlim());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.containsUuid(OWNER_KEY))   ownerUuid = nbt.getUuid(OWNER_KEY);
        if (nbt.contains(VICTIM_NAME_KEY)) setVictimName(nbt.getString(VICTIM_NAME_KEY));
        if (nbt.contains(SKIN_VALUE_KEY)) {
            setSkinData(
                nbt.getString(SKIN_VALUE_KEY),
                nbt.contains(SKIN_SIG_KEY)  ? nbt.getString(SKIN_SIG_KEY) : "",
                nbt.contains(SKIN_SLIM_KEY) && nbt.getBoolean(SKIN_SLIM_KEY)
            );
        }
        // Drop chances are set in constructor — no need to repeat here
        String name = getVictimNameForRenderer();
        if (ownerUuid != null && !name.isBlank())
            SoulCloneSpawn.markCloneAlive(ownerUuid, name);
    }

    // ── Inner goal ──────────────────────────────────────────────────────────

    static class OwnerHurtByTargetGoal extends Goal {
        private final SoulCloneEntity clone;
        private LivingEntity lastAttacker;
        private int lastHurtTime;

        OwnerHurtByTargetGoal(SoulCloneEntity clone) { this.clone = clone; }

        @Override
        public boolean canStart() {
            PlayerEntity owner = clone.getOwner();
            if (owner == null) return false;
            LivingEntity attacker = owner.getAttacker();
            if (attacker == null || attacker == clone) return false;
            if (owner.getLastAttackedTime() == lastHurtTime) return false;
            lastAttacker = attacker;
            lastHurtTime = owner.getLastAttackedTime();
            return true;
        }

        @Override public void start()             { clone.setTarget(lastAttacker); }
        @Override public boolean shouldContinue() { return false; }
    }
}
