package net.pozzums.reawakened.client.sky;

import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.pozzums.reawakened.dimension.ModDimensions;

/**
 * Renders a pitch-black sky for the Blood Plane dimension.
 * Registered via Fabric's DimensionRenderingRegistry so it replaces
 * the default End sky (purple starfield) that the dimension type would
 * otherwise inherit.
 */
public class BloodPlaneSkyRenderer implements DimensionRenderingRegistry.SkyRenderer {

    @Override
    public void render(WorldRenderContext context) {
        // Render nothing — the clear color set by the fog/sky_color in the
        // biome JSON (0x000000) fills the background, giving a pure black sky.
        // We explicitly do nothing here to suppress the End's starfield.
    }

    public static void register() {
        DimensionRenderingRegistry.registerSkyRenderer(
            ModDimensions.BLOOD_PLANE,
            new BloodPlaneSkyRenderer()
        );
    }
}
