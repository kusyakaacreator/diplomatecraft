package com.diplomatecraft.item;

import com.diplomatecraft.client.PoliticalGameSetupScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Opens the setup for the bot-based political simulation. */
public final class PoliticalGameSetupItem extends Item {
    public PoliticalGameSetupItem(Properties properties) { super(properties); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack=player.getItemInHand(hand);
        if(level.isClientSide) DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->Minecraft.getInstance().setScreen(new PoliticalGameSetupScreen()));
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
}
