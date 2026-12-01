package com.diplomatecraft.registry;

import com.diplomatecraft.DiplomateCraft;
import com.diplomatecraft.block.PoliticalRegistryBlock;
import com.diplomatecraft.item.DescribedBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, DiplomateCraft.MOD_ID);

    public static final RegistryObject<Block> POLITICAL_REGISTRY = registerBlock("political_registry",
            () -> new PoliticalRegistryBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()),
            "block." + DiplomateCraft.MOD_ID + ".political_registry.desc");

    private static <T extends Block> RegistryObject<T> registerBlock(String name, Supplier<T> block, String descriptionKey) {
        RegistryObject<T> registered = BLOCKS.register(name, block);
        ModItems.ITEMS.register(name, () -> new DescribedBlockItem(registered.get(), new Item.Properties(), descriptionKey));
        return registered;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }

    private ModBlocks() {}
}
