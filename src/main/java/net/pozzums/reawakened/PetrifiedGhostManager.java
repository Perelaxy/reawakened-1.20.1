package net.pozzums.reawakened;

import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks players who have been petrified by Medusa's Wrath.
 *
 * A petrified player is in SPECTATOR mode but has restricted interactions:
 *   - Can open doors and trapdoors
 *   - Cannot pass through solid blocks in any direction
 *   - Can move freely up and down as long as the path is clear
 *   - Respawn screen is suppressed; they stay as a ghost at their death spot
 *   - After PETRIFY_DURATION_TICKS ticks, they are converted back to survival
 *     and killed normally (death message, item drops, respawn screen)
 */
public class PetrifiedGhostManager {

    /** How long (in ticks) a player stays petrified. 20 ticks = 1 second. Default: 30s. */
    private static int petrifyDurationTicks = 20 * 30;

    public static int getPetrifyDurationSeconds() {
        return petrifyDurationTicks / 20;
    }

    public static void setPetrifyDurationSeconds(int seconds) {
        petrifyDurationTicks = seconds * 20;
    }

    private static final double HALF_WIDTH = 0.3;
    private static final double HEIGHT     = 1.8;

    private static final Map<UUID, Vec3d>   SAFE_POS   = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> TICK_COUNT = new ConcurrentHashMap<>();

    // ──────────────────────────────────────────────────────────────────────────
    //  Public API
    // ──────────────────────────────────────────────────────────────────────────

    public static void petrify(ServerPlayerEntity player) {
        SAFE_POS.put(player.getUuid(), player.getPos());
        TICK_COUNT.put(player.getUuid(), 0);
    }

    public static void unpetrify(UUID uuid) {
        SAFE_POS.remove(uuid);
        TICK_COUNT.remove(uuid);
    }

    public static boolean isPetrified(UUID uuid) {
        return SAFE_POS.containsKey(uuid);
    }

    public static boolean isPetrified(ServerPlayerEntity player) {
        return SAFE_POS.containsKey(player.getUuid());
    }

    // ──────────────────────────────────────────────────────────────────────────
    //  Tick logic
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Called every server tick for each petrified player.
     *
     * 1. Increments the petrification timer and shows a countdown on the action bar.
     * 2. When the timer expires: converts back to survival and kills normally
     *    so the death message and respawn screen appear.
     * 3. Otherwise: enforces solid-block collision so the ghost can't phase through walls.
     */
    public static void tickPlayer(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        Vec3d safePos = SAFE_POS.get(uuid);
        if (safePos == null) return;

        // ── Advance timer ────────────────────────────────────────────────────
        int ticks = TICK_COUNT.merge(uuid, 1, Integer::sum);

        if (ticks >= petrifyDurationTicks) {
            expirePetrification(player);
            return;
        }

        // ── Countdown action bar message (updates every second) ─────────────
        if (ticks % 20 == 0) {
            int secondsLeft = (petrifyDurationTicks - ticks) / 20;
            player.sendMessage(
                Text.literal("§cYou are petrified! §7Crumbling in §f" + secondsLeft + "s§7..."),
                true // true = action bar
            );
        }

        // ── Block-collision enforcement ──────────────────────────────────────
        Vec3d currentPos = player.getPos();
        World world = player.getWorld();

        if (collidesWithBlocks(world, currentPos)) {
            player.teleport(safePos.x, safePos.y, safePos.z);
            player.setVelocity(Vec3d.ZERO);
        } else {
            SAFE_POS.put(uuid, currentPos);
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    //  Internals
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Called when the petrification timer runs out.
     * Switches the player back to survival and kills them so vanilla death logic
     * fires: death message broadcasts, item drops, and the respawn screen all appear.
     *
     * unpetrify() is called FIRST so PlayerDeathMixin does not intercept this death.
     * (PlayerDeathMixin also only intercepts Medusa's Wrath kills, so this is doubly safe.)
     */
    private static void expirePetrification(ServerPlayerEntity player) {
        unpetrify(player.getUuid());

        player.sendMessage(Text.literal("§cThe stone has crumbled... you are dead."), true);

        // Return to survival so vanilla death logic can run
        player.changeGameMode(GameMode.SURVIVAL);

        // kill() triggers onDeath() with OutOfWorld damage, which broadcasts
        // the death message and opens the respawn screen normally.
        player.setHealth(1.0f);
        player.kill();
    }

    /**
     * Returns true if a player-sized box at the given position overlaps any solid block.
     */
    private static boolean collidesWithBlocks(World world, Vec3d pos) {
        Box box = new Box(
                pos.x - HALF_WIDTH, pos.y,         pos.z - HALF_WIDTH,
                pos.x + HALF_WIDTH, pos.y + HEIGHT, pos.z + HALF_WIDTH
        );

        int minX = (int) Math.floor(box.minX);
        int minY = (int) Math.floor(box.minY);
        int minZ = (int) Math.floor(box.minZ);
        int maxX = (int) Math.floor(box.maxX);
        int maxY = (int) Math.floor(box.maxY);
        int maxZ = (int) Math.floor(box.maxZ);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos bp = new BlockPos(x, y, z);
                    BlockState state = world.getBlockState(bp);
                    if (state.isSolidBlock(world, bp)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
