package com.eastflyworld.leadyourboat.util.handlers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class LeadStateHandler {
    private static final Map<UUID, LeashState> LEASHES = new HashMap<UUID, LeashState>();

    private LeadStateHandler() {
    }

    public static void update(UUID boatId, UUID holderId, long revision) {
        LeashState current = LEASHES.get(boatId);
        if (current != null && revision <= current.revision) {
            return;
        }
        LEASHES.put(boatId, new LeashState(holderId, revision));
    }

    public static UUID getHolder(UUID boatId) {
        LeashState state = LEASHES.get(boatId);
        return state == null ? null : state.holderId;
    }

    public static void clear() {
        LEASHES.clear();
    }

    private static final class LeashState {
        private final UUID holderId;
        private final long revision;

        private LeashState(UUID holderId, long revision) {
            this.holderId = holderId;
            this.revision = revision;
        }
    }
}
