package com.diplomatecraft.client;

import com.diplomatecraft.party.PartyInfo;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** Last party data received from the server. Only touched on the client main thread. */
public final class ClientPartyState {
    private static List<PartyInfo> parties = List.of();
    private static UUID myPartyId = null;
    private static String messageKey = "";
    private static List<String> messageArgs = List.of();

    public static void update(List<PartyInfo> newParties, @Nullable UUID newMyPartyId,
                              String newMessageKey, List<String> newMessageArgs) {
        parties = newParties;
        myPartyId = newMyPartyId;
        messageKey = newMessageKey;
        messageArgs = newMessageArgs;
    }

    public static void clear() {
        update(List.of(), null, "", List.of());
    }

    public static List<PartyInfo> parties() {
        return parties;
    }

    @Nullable
    public static UUID myPartyId() {
        return myPartyId;
    }

    @Nullable
    public static PartyInfo myParty() {
        if (myPartyId == null) {
            return null;
        }
        for (PartyInfo info : parties) {
            if (info.id().equals(myPartyId)) {
                return info;
            }
        }
        return null;
    }

    public static String messageKey() {
        return messageKey;
    }

    public static List<String> messageArgs() {
        return messageArgs;
    }

    private ClientPartyState() {}
}
