package com.diplomatecraft.registry;

import com.diplomatecraft.DiplomateCraft;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DiplomateCraft.MOD_ID);

    public static final RegistryObject<Item> POLITICAL_DOCUMENT = ITEMS.register("political_document",
            () -> new Item(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> PARTY_REGISTRATION_FORM = ITEMS.register("party_registration_form",
            () -> new Item(new Item.Properties().stacksTo(16)));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    private ModItems() {}
}
