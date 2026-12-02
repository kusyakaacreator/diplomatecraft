package com.diplomatecraft.registry;

import com.diplomatecraft.DiplomateCraft;
import com.diplomatecraft.item.*;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import java.util.EnumMap;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,DiplomateCraft.MOD_ID);
    public static final RegistryObject<Item> POLITICAL_DOCUMENT=ITEMS.register("political_document",()->new DescribedItem(new Item.Properties().stacksTo(16),"item.diplomatecraft.political_document.desc"));
    public static final RegistryObject<Item> PARTY_REGISTRATION_FORM=ITEMS.register("party_registration_form",()->new DescribedItem(new Item.Properties().stacksTo(16),"item.diplomatecraft.party_registration_form.desc"));
    public static final RegistryObject<Item> GOVERNMENT_DOCUMENT=ITEMS.register("government_document",()->new DescribedItem(new Item.Properties().stacksTo(16),"item.diplomatecraft.government_document.desc"));
    public static final RegistryObject<Item> POLITICAL_GAME_SETUP=ITEMS.register("political_game_setup",()->new PoliticalGameSetupItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PEN=ITEMS.register("pen",()->new PenItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> COUP_ITEM=ITEMS.register("coup_item",()->new CoupItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ASSAULT_RIFLE=ITEMS.register("assault_rifle",()->new AssaultRifleItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> AK_74=ITEMS.register("ak_74",()->new AssaultRifleItem(new Item.Properties().stacksTo(1),4,7.0F,3.8F,1.7F));
    public static final RegistryObject<Item> M16=ITEMS.register("m16",()->new AssaultRifleItem(new Item.Properties().stacksTo(1),6,7.5F,4.0F,0.8F));
    public static final RegistryObject<Item> FN_SCAR=ITEMS.register("fn_scar",()->new AssaultRifleItem(new Item.Properties().stacksTo(1),7,9.0F,4.1F,1.2F));
    public static final RegistryObject<Item> M4=ITEMS.register("m4",()->new AssaultRifleItem(new Item.Properties().stacksTo(1),5,6.5F,3.8F,1.4F));
    public static final RegistryObject<Item> HK416=ITEMS.register("hk416",()->new AssaultRifleItem(new Item.Properties().stacksTo(1),5,7.5F,4.0F,0.9F));
    public static final RegistryObject<Item> KNIFE=ITEMS.register("knife",()->new SwordItem(Tiers.IRON,2,-1.7F,new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> POLICE_BATON=ITEMS.register("police_baton",()->new SwordItem(Tiers.WOOD,3,-2.0F,new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WATER_CANNON=ITEMS.register("water_cannon",()->new WaterCannonItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SOLDIER_SPAWN_EGG=ITEMS.register("soldier_spawn_egg",
            ()->new ForgeSpawnEggItem(ModEntities.SOLDIER,0x59604D,0xB8A77A,new Item.Properties()));
    public static final RegistryObject<Item> REBEL_SPAWN_EGG=ITEMS.register("rebel_spawn_egg",
            ()->new ForgeSpawnEggItem(ModEntities.REBEL,0x3D4137,0x8B7657,new Item.Properties()));
    public static final Map<PoliticalSuitItem.SuitVariant,RegistryObject<Item>> SUITS=registerSuits();
    private static Map<PoliticalSuitItem.SuitVariant,RegistryObject<Item>> registerSuits(){Map<PoliticalSuitItem.SuitVariant,RegistryObject<Item>> map=new EnumMap<>(PoliticalSuitItem.SuitVariant.class);for(PoliticalSuitItem.SuitVariant variant:PoliticalSuitItem.SuitVariant.values())map.put(variant,ITEMS.register("suit_"+variant.getId(),()->new PoliticalSuitItem(ArmorMaterials.LEATHER,variant,new Item.Properties().stacksTo(1))));return map;}
    public static void register(IEventBus bus){ITEMS.register(bus);}
    private ModItems(){}
}
