package net.pozzums.reawakened.item;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.pozzums.reawakened.Reawakened;

public class ModItems {

    public static final MedusasWrathItem MEDUSAS_WRATH = register(
            "medusas_wrath",
            new MedusasWrathItem(new Item.Settings().maxCount(1))
    );

    public static final ReapingScytheItem REAPING_SCYTHE = register(
            "reaping_scythe",
            new ReapingScytheItem(new Item.Settings().maxCount(1))
    );

    public static final RevivalScrollItem REVIVAL_SCROLL = register(
            "revival_scroll",
            new RevivalScrollItem(new Item.Settings().maxCount(1))
    );

    public static final SoulEssenceItem SOUL_ESSENCE = register(
            "soul_essence",
            new SoulEssenceItem(new Item.Settings().maxCount(16))
    );

    public static final WraithsFangItem WRAITHS_FANG = register(
            "wraiths_fang",
            new WraithsFangItem(new Item.Settings().maxCount(1))
    );

    public static final MansionResetScrollItem MANSION_RESET_SCROLL = register(
            "mansion_reset_scroll",
            new MansionResetScrollItem(new Item.Settings().maxCount(16))
    );

    private static <T extends Item> T register(String name, T item) {
        return Registry.register(Registries.ITEM, new Identifier(Reawakened.MOD_ID, name), item);
    }

    public static void registerModItems() {
        Reawakened.LOGGER.info("Registering items for " + Reawakened.MOD_ID);

        // Scythe only obtainable as loot - still show in combat tab for creative/admin use
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries ->
                entries.add(MEDUSAS_WRATH));

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries ->
                entries.add(REAPING_SCYTHE));

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries ->
                entries.add(WRAITHS_FANG));

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries ->
                entries.add(MANSION_RESET_SCROLL));

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries ->
                entries.add(SOUL_ESSENCE));

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries ->
                entries.add(REVIVAL_SCROLL));
    }
}
