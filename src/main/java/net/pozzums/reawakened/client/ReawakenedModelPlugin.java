package net.pozzums.reawakened.client;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.util.Identifier;
import net.pozzums.reawakened.Reawakened;

public class ReawakenedModelPlugin implements ModelLoadingPlugin {

    public static final Identifier SCYTHE_3D_MODEL =
            new Identifier(Reawakened.MOD_ID, "item/reaping_scythe_3d");

    @Override
    public void onInitializeModelLoader(Context ctx) {
        ctx.addModels(SCYTHE_3D_MODEL);
    }
}
