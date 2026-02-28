package net.pozzums.reawakened.item;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AllayEntity;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.VindicatorEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.SimpleStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.WoodlandMansionGenerator;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.WoodlandMansionStructure;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MansionResetScrollItem extends Item {

    private static Field templateIdField = null;
    private static boolean fieldSearchDone = false;

    // Room templates -> mob spawns. Format: {count, type} where 0=vindicator, 1=evoker, 2=allay
    // Sourced from scanning all woodland_mansion NBT template files in Minecraft 1.20.1
    private static final Map<String, int[][]> ROOM_MOBS = Map.ofEntries(
        Map.entry("1x2_a1",  new int[][]{{1,0}}),
        Map.entry("1x2_a3",  new int[][]{{1,0}}),
        Map.entry("1x2_a8",  new int[][]{{1,0}}),
        Map.entry("1x2_a9",  new int[][]{{1,0}}),
        Map.entry("1x2_b1",  new int[][]{{1,0}}),
        Map.entry("1x2_b2",  new int[][]{{1,0}}),
        Map.entry("1x2_b3",  new int[][]{{1,0}}),
        Map.entry("1x2_c3",  new int[][]{{3,0}}),
        Map.entry("1x2_d3",  new int[][]{{2,0},{1,1}}),
        Map.entry("2x2_a1",  new int[][]{{1,0},{4,2}}),
        Map.entry("2x2_a2",  new int[][]{{1,0}}),
        Map.entry("2x2_b1",  new int[][]{{1,1},{2,0}}),
        Map.entry("2x2_b2",  new int[][]{{1,1},{2,0}}),
        Map.entry("2x2_b4",  new int[][]{{2,0},{1,1}})
    );

    public MansionResetScrollItem(Settings settings) {
        super(settings);
    }

    private static Field getTemplateIdField() {
        if (fieldSearchDone) return templateIdField;
        fieldSearchDone = true;
        for (Field f : SimpleStructurePiece.class.getDeclaredFields()) {
            if (f.getType() == String.class && f.getName().equals("templateIdString")) {
                f.setAccessible(true);
                templateIdField = f;
                break;
            }
        }
        if (templateIdField == null) {
            for (Field f : SimpleStructurePiece.class.getDeclaredFields()) {
                if (f.getType() == String.class) {
                    f.setAccessible(true);
                    templateIdField = f;
                    net.pozzums.reawakened.Reawakened.LOGGER.warn(
                        "[MansionScroll] Using fallback string field: {}", f.getName());
                    break;
                }
            }
        }
        return templateIdField;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        if (world.isClient()) {
            return TypedActionResult.success(stack);
        }

        ServerWorld serverWorld = (ServerWorld) world;
        BlockPos pos = user.getBlockPos();

        StructureStart mansionStart = findMansionAt(serverWorld, pos);
        if (mansionStart == null) {
            user.sendMessage(Text.literal("§cYou must be inside a Woodland Mansion to use this."), true);
            return TypedActionResult.fail(stack);
        }

        int spawnedCount = respawnMobs(serverWorld, mansionStart);
        spawnScytheVindicator(serverWorld, mansionStart);

        if (spawnedCount == 0) {
            user.sendMessage(Text.literal("§eNo mob rooms found in this mansion."), true);
            return TypedActionResult.fail(stack);
        }

        user.sendMessage(Text.literal("§aThe Woodland Mansion stirs with dark energy... (" + spawnedCount + " mobs spawned)"), true);

        if (!user.isCreative()) {
            stack.decrement(1);
        }

        return TypedActionResult.success(stack);
    }

    /**
     * Spawns exactly one vindicator holding the Reaping Scythe somewhere inside the mansion.
     */
    private void spawnScytheVindicator(ServerWorld world, StructureStart start) {
        // Collect all valid piece centers to pick a random room
        List<BlockPos> candidates = new ArrayList<>();
        for (StructurePiece piece : start.getChildren()) {
            if (!(piece instanceof WoodlandMansionGenerator.Piece)) continue;
            BlockBox box = piece.getBoundingBox();
            candidates.add(new BlockPos(
                (box.getMinX() + box.getMaxX()) / 2,
                box.getMinY() + 1,
                (box.getMinZ() + box.getMaxZ()) / 2
            ));
        }

        if (candidates.isEmpty()) return;

        BlockPos spawnPos = candidates.get(world.getRandom().nextInt(candidates.size()));

        VindicatorEntity vindicator = EntityType.VINDICATOR.create(world);
        if (vindicator == null) return;

        vindicator.refreshPositionAndAngles(spawnPos.getX(), spawnPos.getY(), spawnPos.getZ(),
            world.getRandom().nextFloat() * 360f, 0f);
        vindicator.setPersistent();
        LocalDifficulty difficulty = world.getLocalDifficulty(spawnPos);
        vindicator.initialize(world, difficulty, SpawnReason.STRUCTURE, null, null);

        // Give the Reaping Scythe as main hand item
        vindicator.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND,
            new ItemStack(ModItems.REAPING_SCYTHE));
        // Prevent it from being dropped easily (100% drop chance would make it farmable)
        vindicator.setEquipmentDropChance(net.minecraft.entity.EquipmentSlot.MAINHAND, 0.0f);

        world.spawnEntityAndPassengers(vindicator);
    }

    private int respawnMobs(ServerWorld world, StructureStart start) {
        Field idField = getTemplateIdField();
        int totalSpawned = 0;

        for (StructurePiece piece : start.getChildren()) {
            if (!(piece instanceof WoodlandMansionGenerator.Piece)) continue;

            String templateId = null;
            if (idField != null) {
                try {
                    templateId = (String) idField.get(piece);
                } catch (Exception e) {
                    net.pozzums.reawakened.Reawakened.LOGGER.warn(
                        "[MansionScroll] Could not read templateId: {}", e.getMessage());
                }
            }

            if (templateId == null) continue;

            String roomName = templateId.contains("/")
                ? templateId.substring(templateId.lastIndexOf('/') + 1)
                : templateId;

            int[][] mobEntries = ROOM_MOBS.get(roomName);
            if (mobEntries == null) continue;

            BlockBox box = piece.getBoundingBox();
            BlockPos center = new BlockPos(
                (box.getMinX() + box.getMaxX()) / 2,
                box.getMinY() + 1,
                (box.getMinZ() + box.getMaxZ()) / 2
            );

            for (int[] entry : mobEntries) {
                int count = entry[0];
                int mobType = entry[1];

                for (int i = 0; i < count; i++) {
                    MobEntity mob = createMob(world, mobType);
                    if (mob == null) continue;

                    mob.refreshPositionAndAngles(
                        center.getX() + world.getRandom().nextInt(3) - 1,
                        center.getY(),
                        center.getZ() + world.getRandom().nextInt(3) - 1,
                        world.getRandom().nextFloat() * 360f, 0f
                    );
                    mob.setPersistent();
                    LocalDifficulty difficulty = world.getLocalDifficulty(center);
                    mob.initialize(world, difficulty, SpawnReason.STRUCTURE, null, null);
                    world.spawnEntityAndPassengers(mob);
                    totalSpawned++;
                }
            }
        }
        return totalSpawned;
    }

    private MobEntity createMob(ServerWorld world, int type) {
        return switch (type) {
            case 0 -> (VindicatorEntity) EntityType.VINDICATOR.create(world);
            case 1 -> (EvokerEntity) EntityType.EVOKER.create(world);
            case 2 -> (AllayEntity) EntityType.ALLAY.create(world);
            default -> null;
        };
    }

    private StructureStart findMansionAt(ServerWorld world, BlockPos pos) {
        ChunkPos center = new ChunkPos(pos);
        int searchRadius = 10;

        for (int cx = center.x - searchRadius; cx <= center.x + searchRadius; cx++) {
            for (int cz = center.z - searchRadius; cz <= center.z + searchRadius; cz++) {
                var chunk = world.getChunkManager().getWorldChunk(cx, cz);
                if (chunk == null) continue;

                Map<Structure, StructureStart> starts = chunk.getStructureStarts();
                for (Map.Entry<Structure, StructureStart> entry : starts.entrySet()) {
                    if (!(entry.getKey() instanceof WoodlandMansionStructure)) continue;
                    StructureStart start = entry.getValue();
                    if (start.hasChildren() && start.getBoundingBox().contains(pos)) {
                        return start;
                    }
                }
            }
        }
        return null;
    }
}
