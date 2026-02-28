package net.pozzums.reawakened.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A completely frozen "statue" of a player killed by Medusa's Wrath.
 *
 * - No AI, no movement, no gravity drift.
 * - Skin data + death-pose angles are synced to all clients via DataTracker.
 * - The renderer applies a stone-grey colour tint over the player model.
 *
 * Performance notes:
 * - Pose angles are decoded once and cached; re-decoded only when the tracked
 *   string actually changes (avoids per-frame string split + float parsing).
 * - tick() is overridden to skip the full MobEntity tick pipeline — the statue
 *   only needs to handle DataTracker sync and nothing else.
 * - move() blocks all movement types except the one-time gravity settle.
 */
public class PetrifiedPlayerEntity extends MobEntity {

    // ── Tracked data ────────────────────────────────────────────────────────

    private static final TrackedData<String>  SKIN_VALUE  =
            DataTracker.registerData(PetrifiedPlayerEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<String>  SKIN_SIG    =
            DataTracker.registerData(PetrifiedPlayerEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Boolean> SKIN_SLIM   =
            DataTracker.registerData(PetrifiedPlayerEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<String>  VICTIM_NAME =
            DataTracker.registerData(PetrifiedPlayerEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<String>  POSE_ANGLES =
            DataTracker.registerData(PetrifiedPlayerEntity.class, TrackedDataHandlerRegistry.STRING);

    // ── Pose angle cache ────────────────────────────────────────────────────
    // Avoids parsing the comma-separated string every render frame.

    private float[] cachedPoseAngles   = new float[7];
    private String  cachedPoseRaw      = "";

    // ── Gravity settle flag — allow one physics tick then lock ──────────────
    private boolean settled = false;

    // ── NBT keys ────────────────────────────────────────────────────────────

    private static final String KEY_SKIN_VALUE  = "PetSkinValue";
    private static final String KEY_SKIN_SIG    = "PetSkinSig";
    private static final String KEY_SKIN_SLIM   = "PetSkinSlim";
    private static final String KEY_VICTIM_NAME = "PetVictimName";
    private static final String KEY_POSE_ANGLES = "PetPoseAngles";
    private static final String KEY_SETTLED     = "PetSettled";

    // ── Constructor ─────────────────────────────────────────────────────────

    public PetrifiedPlayerEntity(EntityType<? extends MobEntity> type, World world) {
        super(type, world);
        this.setAiDisabled(true);
        this.setPersistent();
        this.setNoGravity(false); // let it settle on ground if spawned mid-air
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(SKIN_VALUE,  "");
        dataTracker.startTracking(SKIN_SIG,    "");
        dataTracker.startTracking(SKIN_SLIM,   false);
        dataTracker.startTracking(VICTIM_NAME, "");
        dataTracker.startTracking(POSE_ANGLES, "0,0,0,0,0,0,0");
    }

    // ── Tick — minimal work for a static statue ─────────────────────────────

    @Override
    public void tick() {
        // After settling we skip the entire entity tick pipeline.
        // We still need baseTick() for DataTracker sync (tracked data dirty
        // flags are flushed there) and fire/freeze timers.
        if (settled) {
            baseTick();
            return;
        }
        // One-time: run the full tick so gravity + collision resolve the statue
        // onto the ground, then mark settled so we never do this again.
        super.tick();
        if (isOnGround()) {
            settled = true;
            setNoGravity(true); // no more gravity calculations needed
        }
    }

    @Override
    public void tickMovement() {
        // Intentionally empty — statue never moves after settling
    }

    @Override
    public void move(MovementType type, Vec3d movement) {
        // Allow physics during the settle phase only
        if (!settled) super.move(type, movement);
    }

    @Override
    protected void initGoals() {
        // No AI goals — statue
    }

    @Override
    public boolean isPushable()   { return false; }

    @Override
    public boolean isCollidable() { return true; }

    // ── Skin data ───────────────────────────────────────────────────────────

    public void setSkinData(String value, String sig, boolean slim) {
        dataTracker.set(SKIN_VALUE, value != null ? value : "");
        dataTracker.set(SKIN_SIG,   sig   != null ? sig   : "");
        dataTracker.set(SKIN_SLIM,  slim);
    }

    public String  getSkinValue()     { return dataTracker.get(SKIN_VALUE); }
    public String  getSkinSignature() { return dataTracker.get(SKIN_SIG); }
    public boolean isSkinSlim()       { return dataTracker.get(SKIN_SLIM); }

    // ── Victim name ─────────────────────────────────────────────────────────

    public void setVictimName(String name) {
        dataTracker.set(VICTIM_NAME, name != null ? name : "");
    }

    public String getVictimName() { return dataTracker.get(VICTIM_NAME); }

    // ── Pose angles ─────────────────────────────────────────────────────────

    public void capturePoseFromPlayer(PlayerEntity player) {
        float swing         = player.getHandSwingProgress(1.0f);
        float rightArmPitch = -(float) Math.sin(swing * Math.PI) * 1.2f;
        float rightLegPitch =  (float) Math.sin(swing * Math.PI) * 0.6f;
        float leftLegPitch  = -(float) Math.sin(swing * Math.PI) * 0.6f;

        String encoded = player.headYaw + "," + player.getPitch() + "," + player.bodyYaw + ","
                + rightArmPitch + ",0.0,"
                + rightLegPitch + "," + leftLegPitch;
        dataTracker.set(POSE_ANGLES, encoded);
    }

    /**
     * Returns the 7 frozen pose angles.
     * Result is cached — the string is only re-parsed when the tracked value changes,
     * so this is safe to call every render frame without allocating.
     */
    public float[] getPoseAngles() {
        String raw = dataTracker.get(POSE_ANGLES);
        if (!raw.equals(cachedPoseRaw)) {
            cachedPoseRaw    = raw;
            cachedPoseAngles = parsePoseAngles(raw);
        }
        return cachedPoseAngles;
    }

    private static float[] parsePoseAngles(String raw) {
        float[] angles = new float[7];
        try {
            String[] parts = raw.split(",");
            for (int i = 0; i < 7 && i < parts.length; i++) {
                angles[i] = Float.parseFloat(parts[i].trim());
            }
        } catch (Exception ignored) {}
        return angles;
    }

    // ── NBT ─────────────────────────────────────────────────────────────────

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putString(KEY_SKIN_VALUE,  getSkinValue());
        nbt.putString(KEY_SKIN_SIG,    getSkinSignature());
        nbt.putBoolean(KEY_SKIN_SLIM,  isSkinSlim());
        nbt.putString(KEY_VICTIM_NAME, getVictimName());
        nbt.putString(KEY_POSE_ANGLES, dataTracker.get(POSE_ANGLES));
        nbt.putBoolean(KEY_SETTLED,    settled);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains(KEY_SKIN_VALUE)) setSkinData(
                nbt.getString(KEY_SKIN_VALUE),
                nbt.contains(KEY_SKIN_SIG)  ? nbt.getString(KEY_SKIN_SIG)  : "",
                nbt.contains(KEY_SKIN_SLIM) && nbt.getBoolean(KEY_SKIN_SLIM));
        if (nbt.contains(KEY_VICTIM_NAME)) setVictimName(nbt.getString(KEY_VICTIM_NAME));
        if (nbt.contains(KEY_POSE_ANGLES)) dataTracker.set(POSE_ANGLES, nbt.getString(KEY_POSE_ANGLES));
        if (nbt.contains(KEY_SETTLED))     settled = nbt.getBoolean(KEY_SETTLED);
        // If it was settled before saving, re-apply noGravity so physics stays off
        if (settled) setNoGravity(true);
        this.setAiDisabled(true);
    }
}
