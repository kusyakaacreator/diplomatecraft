package com.diplomatecraft.registry;

import com.diplomatecraft.DiplomateCraft;
import com.diplomatecraft.entity.RebelEntity;
import com.diplomatecraft.entity.SoldierEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = DiplomateCraft.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DiplomateCraft.MOD_ID);

    public static final RegistryObject<EntityType<SoldierEntity>> SOLDIER = ENTITIES.register("soldier",
            () -> EntityType.Builder.of(SoldierEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build("soldier"));

    public static final RegistryObject<EntityType<RebelEntity>> REBEL = ENTITIES.register("rebel",
            () -> EntityType.Builder.of(RebelEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .build("rebel"));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }

    @SubscribeEvent
    public static void onAttributeCreate(EntityAttributeCreationEvent event) {
        event.put(SOLDIER.get(), SoldierEntity.createAttributes().build());
        event.put(REBEL.get(), RebelEntity.createAttributes().build());
    }

    private ModEntities() {}
}
