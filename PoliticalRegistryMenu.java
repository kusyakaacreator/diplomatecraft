package com.diplomatecraft.menu;

import com.diplomatecraft.registry.ModBlocks;
import com.diplomatecraft.registry.ModMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;

/**
 * Menu of the Political Registry. It has no item slots: all data is exchanged through network packets.
 * The menu exists so the server can verify that a player really has the registry open and is close enough.
 */
public class PoliticalRegistryMenu extends AbstractContainerMenu {
    private final ContainerLevelAccess access;

    /** Client-side constructor. */
    public PoliticalRegistryMenu(int windowId, Inventory inventory) {
        this(windowId, inventory, ContainerLevelAccess.NULL);
    }

    /** Server-side constructor. */
    public PoliticalRegistryMenu(int windowId, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.POLITICAL_REGISTRY.get(), windowId);
        this.access = access;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.POLITICAL_REGISTRY.get());
    }
}
