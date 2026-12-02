package com.diplomatecraft.registry;

import com.diplomatecraft.DiplomateCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,DiplomateCraft.MOD_ID);
    public static final RegistryObject<CreativeModeTab> MAIN=TABS.register("main",()->CreativeModeTab.builder()
            .title(Component.translatable("itemGroup."+DiplomateCraft.MOD_ID))
            .icon(()->ModBlocks.POLITICAL_REGISTRY.get().asItem().getDefaultInstance())
            .displayItems((params,output)->{output.accept(ModBlocks.POLITICAL_REGISTRY.get());output.accept(ModItems.POLITICAL_DOCUMENT.get());output.accept(ModItems.PARTY_REGISTRATION_FORM.get());output.accept(ModItems.GOVERNMENT_DOCUMENT.get());output.accept(ModItems.POLITICAL_GAME_SETUP.get());output.accept(ModItems.PEN.get());output.accept(ModItems.COUP_ITEM.get());output.accept(com.diplomatecraft.flag.ModFlagRegistry.FLAG_ITEM.get());ModItems.SUITS.values().forEach(suit->output.accept(suit.get()));output.accept(ModItems.ASSAULT_RIFLE.get());output.accept(ModItems.AK_74.get());output.accept(ModItems.M16.get());output.accept(ModItems.FN_SCAR.get());output.accept(ModItems.M4.get());output.accept(ModItems.HK416.get());output.accept(ModItems.KNIFE.get());output.accept(ModItems.POLICE_BATON.get());output.accept(ModItems.WATER_CANNON.get());output.accept(ModItems.SOLDIER_SPAWN_EGG.get());output.accept(ModItems.REBEL_SPAWN_EGG.get());})
            .build());
    public static void register(IEventBus bus){TABS.register(bus);}
    private ModCreativeTabs(){}
}
