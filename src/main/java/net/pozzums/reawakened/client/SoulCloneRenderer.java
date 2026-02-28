package net.pozzums.reawakened.client;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.properties.Property;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.pozzums.reawakened.entity.SoulCloneEntity;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renders SoulCloneEntity with the victim's player skin.
 *
 * Key design points:
 *
 * 1. Offline-capable: skin is stored as a raw base64 texture value in the entity
 *    NBT at kill time — the victim never needs to be online again.
 *
 * 2. Slim (Alex) vs Steve support: the entity stores a `skinSlim` flag detected
 *    server-side from the base64 JSON.  We build both a Steve model (4 px arms)
 *    and an Alex model (3 px arms) at construction, and swap `this.model` before
 *    each render call.  We also keep two ArmorFeatureRenderers — one per model
 *    type — and swap them at the same time, so armor UV offsets always match.
 *
 * 3. No render-frame spam: loadSkin() is queued exactly once per unique base64
 *    value.  We use requireSecure=false because our stored value was captured
 *    live from the player's profile; the original Mojang signature will have
 *    expired, so requiring it would cause a silent rejection.
 */
public class SoulCloneRenderer extends MobEntityRenderer<SoulCloneEntity, PlayerEntityModel<SoulCloneEntity>> {

    // ── Session-wide skin cache ─────────────────────────────────────────────

    /** base64 skinValue → resolved Identifier, populated by the async load callback */
    private static final Map<String, Identifier> SKIN_CACHE = new ConcurrentHashMap<>();

    /** skinValues already submitted so we never call loadSkin() more than once each */
    private static final Set<String> SKIN_LOADING = ConcurrentHashMap.newKeySet();

    // ── Model instances ─────────────────────────────────────────────────────

    /** Steve model — 4 px arms, slim=false */
    private final PlayerEntityModel<SoulCloneEntity> steveModel;
    /** Alex model  — 3 px arms, slim=true  */
    private final PlayerEntityModel<SoulCloneEntity> alexModel;

    // ── Armor feature renderers (one per arm-width variant) ─────────────────

    private final ArmorFeatureRenderer<SoulCloneEntity,
            PlayerEntityModel<SoulCloneEntity>,
            BipedEntityModel<SoulCloneEntity>> steveArmor;

    private final ArmorFeatureRenderer<SoulCloneEntity,
            PlayerEntityModel<SoulCloneEntity>,
            BipedEntityModel<SoulCloneEntity>> alexArmor;

    // ── Track which variant is currently active ─────────────────────────────
    /** true = alexModel+alexArmor active, false = steveModel+steveArmor active */
    private boolean activeSlim = false;

    // ── Constructor ─────────────────────────────────────────────────────────

    public SoulCloneRenderer(EntityRendererFactory.Context ctx) {
        // Initialise with the Steve model; we swap in render() as needed.
        super(ctx, buildPlayerModel(ctx, false), 0.5f);
        this.steveModel = this.model;
        this.alexModel  = buildPlayerModel(ctx, true);

        // Steve armor — standard 4 px arm UV layout
        this.steveArmor = new ArmorFeatureRenderer<>(
                this,
                new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_INNER_ARMOR)),
                new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_OUTER_ARMOR)),
                ctx.getModelManager()
        );

        // Alex armor — slim 3 px arm UV layout
        // EntityModelLayers.PLAYER_SLIM_INNER/OUTER_ARMOR exist in 1.20.1.
        this.alexArmor = new ArmorFeatureRenderer<>(
                this,
                new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_SLIM_INNER_ARMOR)),
                new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_SLIM_OUTER_ARMOR)),
                ctx.getModelManager()
        );

        // Register Steve armor as default; swapped lazily in render()
        this.addFeature(steveArmor);
        this.activeSlim = false;
    }

    private static PlayerEntityModel<SoulCloneEntity> buildPlayerModel(
            EntityRendererFactory.Context ctx, boolean slim) {
        ModelPart root = ctx.getPart(slim ? EntityModelLayers.PLAYER_SLIM : EntityModelLayers.PLAYER);
        return new PlayerEntityModel<>(root, slim);
    }

    // ── Per-entity render: swap model + armor to match skin type ────────────

    @Override
    public void render(SoulCloneEntity entity, float yaw, float tickDelta,
                       MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {

        boolean slim = entity.isSkinSlim();

        // Only perform the swap when the active variant doesn't match the entity
        if (slim != activeSlim) {
            this.model = slim ? alexModel : steveModel;

            // Replace the armor feature renderer
            this.features.remove(slim ? steveArmor : alexArmor);
            this.features.add(0, slim ? alexArmor : steveArmor);

            this.activeSlim = slim;
        }

        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    // ── Texture: resolve the victim's skin asynchronously ───────────────────

    @Override
    public Identifier getTexture(SoulCloneEntity entity) {
        String skinValue = entity.getSkinValue();

        // No skin data stored — show Minecraft's default for this entity UUID
        if (skinValue == null || skinValue.isBlank()) {
            return DefaultSkinHelper.getTexture(entity.getUuid());
        }

        // Already resolved — return immediately
        Identifier cached = SKIN_CACHE.get(skinValue);
        if (cached != null) return cached;

        // Queue load exactly once per unique base64 value
        if (SKIN_LOADING.add(skinValue)) {
            submitSkinLoad(skinValue, entity.getVictimNameForRenderer(), entity.getSkinSignature());
        }

        // Fallback while loading
        return DefaultSkinHelper.getTexture(entity.getUuid());
    }

    /**
     * Submits one async request to Minecraft's SkinProvider.
     *
     * We use requireSecure=false because:
     *  - The base64 texture value was captured from the live player profile at
     *    kill-time and embedded in entity NBT.
     *  - Mojang's texture signatures are time-limited; the stored signature will
     *    eventually expire or may not have been stored at all.
     *  - Passing requireSecure=true causes SkinProvider to silently discard any
     *    texture whose signature fails verification, leaving the clone with the
     *    default skin indefinitely.
     *
     * The profile UUID is derived deterministically from the base64 content so
     * SkinProvider's own cache also de-duplicates correctly across reloads.
     */
    private static void submitSkinLoad(String skinValue, String victimName, String skinSignature) {
        UUID profileUuid = UUID.nameUUIDFromBytes(skinValue.getBytes(StandardCharsets.UTF_8));
        String name = (victimName != null && !victimName.isBlank()) ? victimName : "unknown";

        GameProfile profile = new GameProfile(profileUuid, name);

        // Attach the texture property.  Null signature is accepted by Property.
        String sig = (skinSignature != null && !skinSignature.isBlank()) ? skinSignature : null;
        profile.getProperties().put("textures", new Property("textures", skinValue, sig));

        MinecraftClient.getInstance().getSkinProvider().loadSkin(
                profile,
                (type, id, texture) -> {
                    if (type == MinecraftProfileTexture.Type.SKIN) {
                        SKIN_CACHE.put(skinValue, id);
                    }
                },
                false  // requireSecure=false — accept unsigned / expired-sig textures
        );
    }
}
