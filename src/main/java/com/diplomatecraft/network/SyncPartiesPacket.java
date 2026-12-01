package com.diplomatecraft.network;

import com.diplomatecraft.client.ClientPartyState;
import com.diplomatecraft.party.PartyInfo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Server -> client: full list of parties, the id of the receiver's own party and an optional
 * status message (translation key + arguments) for the registry screen.
 */
public record SyncPartiesPacket(List<PartyInfo> parties, @Nullable UUID myPartyId,
                                String messageKey, List<String> messageArgs) {
    private static final int MAX_ARG = 256;

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(parties.size());
        for (PartyInfo info : parties) {
            info.write(buf);
        }
        buf.writeBoolean(myPartyId != null);
        if (myPartyId != null) {
            buf.writeUUID(myPartyId);
        }
        buf.writeUtf(messageKey, MAX_ARG);
        buf.writeVarInt(messageArgs.size());
        for (String arg : messageArgs) {
            buf.writeUtf(arg, MAX_ARG);
        }
    }

    public static SyncPartiesPacket decode(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<PartyInfo> parties = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            parties.add(PartyInfo.read(buf));
        }
        UUID myPartyId = buf.readBoolean() ? buf.readUUID() : null;
        String messageKey = buf.readUtf(MAX_ARG);
        int argCount = buf.readVarInt();
        List<String> args = new ArrayList<>(argCount);
        for (int i = 0; i < argCount; i++) {
            args.add(buf.readUtf(MAX_ARG));
        }
        return new SyncPartiesPacket(List.copyOf(parties), myPartyId, messageKey, List.copyOf(args));
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> ClientPartyState.update(parties, myPartyId, messageKey, messageArgs));
        context.setPacketHandled(true);
    }
}
