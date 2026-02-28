package net.pozzums.reawakened.client;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.properties.Property;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.pozzums.reawakened.entity.PetrifiedPlayerEntity;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renders a PetrifiedPlayerEntity:
 *
 * 1. Player model locked at the frozen pose angles from the entity's DataTracker.
 * 2. Skin texture rendered with a stone-grey ARGB colour tint (desaturated, dark).
 * 3. A second pass using the stone block texture overlaid at ~50% opacity to
 *    give it a craggy stone surface appearance.
 * 4. No animation — body parts never move after the first render.
 */
public class PetrifiedPlayerRenderer extends MobEntityRenderer<PetrifiedPlayerEntity, PlayerEntityModel<PetrifiedPlayerEntity>> {

    // ── Skin cache (same pattern as SoulCloneRenderer) ──────────────────────
    private static final Map<String, Identifier> SKIN_CACHE    = new ConcurrentHashMap<>();
    private static final Set<String>             SKIN_LOADING  = ConcurrentHashMap.newKeySet();

    // Stone block texture — already in vanilla's resource pack
    private static final Identifier STONE_TEXTURE =
            new Identifier("minecraft", "textures/block/stone.png");

    // ── Models ───────────────────────────────────────────────────────────────
    private final PlayerEntityModel<PetrifiedPlayerEntity> steveModel;
    private final PlayerEntityModel<PetrifiedPlayerEntity> alexModel;
    private boolean activeSlim = false;

    // ── Constructor ──────────────────────────────────────────────────────────

    public PetrifiedPlayerRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, buildModel(ctx, false), 0.5f);
        this.steveModel = this.model;
        this.alexModel  = buildModel(ctx, true);
    }

    private static PlayerEntityModel<PetrifiedPlayerEntity> buildModel(
            EntityRendererFactory.Context ctx, boolean slim) {
        ModelPart root = ctx.getPart(slim ? EntityModelLayers.PLAYER_SLIM : EntityModelLayers.PLAYER);
        return new PlayerEntityModel<>(root, slim);
    }

    // ── Main render ──────────────────────────────────────────────────────────

    @Override
    public void render(PetrifiedPlayerEntity entity, float yaw, float tickDelta,
                       MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {

        // Swap model if slim-ness changed
        boolean slim = entity.isSkinSlim();
        if (slim != activeSlim) {
            this.model = slim ? alexModel : steveModel;
            this.activeSlim = slim;
        }

        // Apply frozen pose — overwrite model part angles every frame so nothing
        // ever animates (vanilla animateModel() runs before render, so we reset after)
        applyFrozenPose(entity);

        // ── Pass 1: skin with grey stone tint ───────────────────────────────
        // Colour: R=140 G=140 B=140 A=255  →  desaturated grey matching stone
        Identifier skinTex = resolveSkin(entity);
        VertexConsumer skinConsumer = vertexConsumers.getBuffer(
                RenderLayer.getEntityCutoutNoCull(skinTex));
        matrices.push();
        this.model.render(matrices, skinConsumer, light, OverlayTexture.DEFAULT_UV,
                0.55f, 0.55f, 0.55f, 1.0f);
        matrices.pop();

        // ── Pass 2: stone texture overlay ───────────────────────────────────
        // We reuse the same model at the same frozen pose but render through
        // a translucent stone texture to give it a craggy stone look.
        applyFrozenPose(entity); // re-apply so pass 2 uses the same angles
        VertexConsumer stoneConsumer = vertexConsumers.getBuffer(
                RenderLayer.getEntityTranslucentCull(STONE_TEXTURE));
        matrices.push();
        this.model.render(matrices, stoneConsumer, light, OverlayTexture.DEFAULT_UV,
                0.6f, 0.6f, 0.6f, 0.45f);
        matrices.pop();

        // Don't call super.render() — we don't want vanilla feature renderers
        // (armor, held items, etc.) — the statue is bare stone.
    }

    // ── Apply frozen pose to every model part ────────────────────────────────

    private void applyFrozenPose(PetrifiedPlayerEntity entity) {
        float[] a = entity.getPoseAngles();
        // a[0]=headYaw  a[1]=headPitch  a[2]=bodyYaw
        // a[3]=rightArmPitch  a[4]=leftArmPitch
        // a[5]=rightLegPitch  a[6]=leftLegPitch

        // Convert degrees to radians for head yaw/pitch
        float headYawRad   = (float) Math.toRadians(a[0]);
        float headPitchRad = (float) Math.toRadians(a[1]);

        model.head.yaw      = headYawRad;
        model.head.pitch    = headPitchRad;
        model.hat.yaw       = headYawRad;
        model.hat.pitch     = headPitchRad;

        model.body.yaw      = 0f;
        model.body.pitch    = 0f;
        model.body.roll     = 0f;

        model.rightArm.pitch = a[3];
        model.leftArm.pitch  = a[4];
        model.rightArm.yaw   = 0f;
        model.leftArm.yaw    = 0f;

        model.rightLeg.pitch = a[5];
        model.leftLeg.pitch  = a[6];
        model.rightLeg.yaw   = 0f;
        model.leftLeg.yaw    = 0f;
    }

    // ── Skin resolution (same async pattern as SoulCloneRenderer) ────────────

    @Override
    public Identifier getTexture(PetrifiedPlayerEntity entity) {
        return resolveSkin(entity);
    }

    private Identifier resolveSkin(PetrifiedPlayerEntity entity) {
        String skinValue = entity.getSkinValue();
        if (skinValue == null || skinValue.isBlank()) {
            return DefaultSkinHelper.getTexture(entity.getUuid());
        }
        Identifier cached = SKIN_CACHE.get(skinValue);
        if (cached != null) return cached;
        if (SKIN_LOADING.add(skinValue)) {
            submitSkinLoad(skinValue, entity.getVictimName(), entity.getSkinSignature());
        }
        return DefaultSkinHelper.getTexture(entity.getUuid());
    }

    private static void submitSkinLoad(String skinValue, String victimName, String skinSignature) {
        UUID profileUuid = UUID.nameUUIDFromBytes(skinValue.getBytes(StandardCharsets.UTF_8));
        String name = (victimName != null && !victimName.isBlank()) ? victimName : "unknown";
        GameProfile profile = new GameProfile(profileUuid, name);
        String sig = (skinSignature != null && !skinSignature.isBlank()) ? skinSignature : null;
        profile.getProperties().put("textures", new Property("textures", skinValue, sig));
        MinecraftClient.getInstance().getSkinProvider().loadSkin(
                profile,
                (type, id, texture) -> {
                    if (type == MinecraftProfileTexture.Type.SKIN) {
                        SKIN_CACHE.put(skinValue, id);
                    }
                },
                false
        );
    }
}
