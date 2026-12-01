package com.diplomatecraft.registry;

import com.diplomatecraft.DiplomateCraft;
import com.diplomatecraft.item.*;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DiplomateCraft.MOD_ID);

    // Предметы версии 1.0.0
    public static final RegistryObject<Item> POLITICAL_DOCUMENT = ITEMS.register("political_document",
            () -> new DescribedItem(new Item.Properties().stacksTo(16),
                    "item." + DiplomateCraft.MOD_ID + ".political_document.desc"));

    public static final RegistryObject<Item> PARTY_REGISTRATION_FORM = ITEMS.register("party_registration_form",
            () -> new DescribedItem(new Item.Properties().stacksTo(16),
                    "item." + DiplomateCraft.MOD_ID + ".party_registration_form.desc"));

    public static final RegistryObject<Item> GOVERNMENT_DOCUMENT = ITEMS.register("government_document",
            () -> new DescribedItem(new Item.Properties().stacksTo(16),
                    "item." + DiplomateCraft.MOD_ID + ".government_document.desc"));

    // Предметы версии 1.1.0
    public static final RegistryObject<Item> PEN = ITEMS.register("pen",
            () -> new PenItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> COUP_ITEM = ITEMS.register("coup_item",
            () -> new CoupItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> ASSAULT_RIFLE = ITEMS.register("assault_rifle",
            () -> new AssaultRifleItem(new Item.Properties().stacksTo(1)));

    public static final Map<PoliticalSuitItem.SuitVariant, RegistryObject<Item>> SUITS = registerSuits();

    private static Map<PoliticalSuitItem.SuitVariant, RegistryObject<Item>> registerSuits() {
        Map<PoliticalSuitItem.SuitVariant, RegistryObject<Item>> map = new EnumMap<>(PoliticalSuitItem.SuitVariant.class);
        for (PoliticalSuitItem.SuitVariant variant : PoliticalSuitItem.SuitVariant.values()) {
            map.put(variant, ITEMS.register("suit_" + variant.getId(),
                    () -> new PoliticalSuitItem(ArmorMaterials.LEATHER, variant, new Item.Properties().stacksTo(1))));
        }
        return map;
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    private ModItems() {}
}