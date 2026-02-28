package net.pozzums.reawakened.mixin;

import net.minecraft.block.entity.SkullBlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Preserves all of our custom data on SkullBlockEntity across world save/load.
 *
 * Vanilla SkullBlockEntity.readNbt() deserialises SkullOwner into an internal
 * GameProfile field, then discards the rest of the NBT.  writeNbt() only writes
 * the GameProfile back — so any extra keys we placed in BlockEntityTag survive
 * the first placement tick but are gone after the first save/load cycle.
 *
 * We store victim name, skin value, skin signature, slim flag, armor, and the
 * revivable marker all under our own prefixed keys so they are never touched by
 * vanilla's serialisation logic.
 */
@Mixin(SkullBlockEntity.class)
public class SkullBlockEntityMixin {

    private boolean  reawakened$revivable   = false;
    private String   reawakened$victimName  = "";
    private String   reawakened$skinValue   = "";
    private String   reawakened$skinSig     = "";
    private boolean  reawakened$skinSlim    = false;
    private NbtList  reawakened$victimArmor = null;

    @Inject(method = "readNbt", at = @At("TAIL"))
    private void reawakened$readNbt(NbtCompound nbt, CallbackInfo ci) {
        reawakened$revivable  = nbt.getBoolean("rw_revivable");
        reawakened$victimName = nbt.getString("rw_victimName");
        reawakened$skinValue  = nbt.getString("rw_skinValue");
        reawakened$skinSig    = nbt.getString("rw_skinSig");
        reawakened$skinSlim   = nbt.getBoolean("rw_skinSlim");
        if (nbt.contains("rw_victimArmor", 9)) {
            reawakened$victimArmor = nbt.getList("rw_victimArmor", 10);
        }
    }

    @Inject(method = "writeNbt", at = @At("TAIL"))
    private void reawakened$writeNbt(NbtCompound nbt, CallbackInfo ci) {
        if (!reawakened$revivable) return; // not one of ours — write nothing extra
        nbt.putBoolean("rw_revivable",  true);
        nbt.putString("rw_victimName",  reawakened$victimName);
        nbt.putString("rw_skinValue",   reawakened$skinValue);
        nbt.putString("rw_skinSig",     reawakened$skinSig);
        nbt.putBoolean("rw_skinSlim",   reawakened$skinSlim);
        if (reawakened$victimArmor != null && !reawakened$victimArmor.isEmpty()) {
            nbt.put("rw_victimArmor", reawakened$victimArmor);
        }
    }
}
