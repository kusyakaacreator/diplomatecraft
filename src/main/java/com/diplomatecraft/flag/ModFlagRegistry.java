package com.diplomatecraft.flag;

import com.diplomatecraft.DiplomateCraft;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModFlagRegistry {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, DiplomateCraft.MOD_ID);

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DiplomateCraft.MOD_ID);

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, DiplomateCraft.MOD_ID);

    public static final RegistryObject<Block> FLAG_BLOCK = BLOCKS.register("flag",
            () -> new FlagBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final RegistryObject<Item> FLAG_ITEM = ITEMS.register("flag",
            () -> new BlockItem(FLAG_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<FlagBlock.FlagBlockEntity>> FLAG_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("flag",
                    () -> BlockEntityType.Builder.of(FlagBlock.FlagBlockEntity::new, FLAG_BLOCK.get()).build(null));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
    }

    private ModFlagRegistry() {}
}
