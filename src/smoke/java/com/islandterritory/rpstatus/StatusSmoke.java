package com.islandterritory.rpstatus;

import java.util.UUID;
import static com.islandterritory.rpstatus.RpStatusTags.Status;

public final class StatusSmoke {
    public static void main(String[] args) {
        if (Status.byId((byte) 1) != Status.IC || Status.byId((byte) 2) != Status.OOC
                || Status.byId((byte) 127) != Status.NONE) {
            throw new AssertionError("Unexpected saved status mapping");
        }
        UUID player = UUID.randomUUID();
        RpStatusTags.clearClientStates();
        if (RpStatusTags.isClientAfk(player) || RpStatusTags.getClientStatus(player) != Status.NONE
                || RpStatusTags.getClientColor(player) != -1) {
            throw new AssertionError("A new player should have no marker or clan color");
        }
        System.out.println("Saved statuses, unknown IDs and empty client state passed");
    }
}
