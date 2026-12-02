package com.diplomatecraft.item;

import com.diplomatecraft.world.DiplomateWorldData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CoupItem extends Item {

    public CoupItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        DiplomateWorldData data = DiplomateWorldData.get(serverLevel.getServer());
        String challengerParty = data.getPolitics().getRulingPartyName();
        DiplomateWorldData.CoupOutcome outcome = data.attemptCoup(challengerParty);

        if (!outcome.allowed()) {
            serverPlayer.sendSystemMessage(Component.translatable("message.diplomatecraft.coup.unrest_too_low", outcome.newUnrest()));
            return InteractionResultHolder.fail(stack);
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        serverLevel.getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable("message.diplomatecraft.coup.started", serverPlayer.getName().getString()),
                false
        );

        if (outcome.succeeded()) {
            serverLevel.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("message.diplomatecraft.coup.success", outcome.newUnrest()),
                    false
            );
        } else {
            // Если попытка пошатнула власть — запускаем гражданскую войну в столице
            var capitalOpt = data.getSettlementsAndEconomy().getSettlements().stream()
                    .filter(s -> s.type.name().equals("CAPITAL"))
                    .findFirst();

            var onlineIds = serverLevel.getServer().getPlayerList().getPlayers().stream()
                    .map(ServerPlayer::getUUID)
                    .toList();

            var warPos = capitalOpt.map(s -> s.centerPos).orElse(serverPlayer.blockPosition());
            data.getWarAndRegime().startCivilWar(warPos, serverPlayer.getUUID(), onlineIds);
            data.setDirty();

            serverLevel.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("message.diplomatecraft.coup.failed_civil_war"),
                    false
            );
            for (var point : data.getWarAndRegime().getCapturePoints().entrySet()) {
                serverLevel.getServer().getPlayerList().broadcastSystemMessage(
                        Component.translatable("message.diplomatecraft.civil_war.point_location",
                                Component.translatable("civil_war.point.diplomatecraft." + point.getKey()),
                                point.getValue().getX(), point.getValue().getY(), point.getValue().getZ()), false);
            }
        }

        return InteractionResultHolder.consume(stack);
    }
}