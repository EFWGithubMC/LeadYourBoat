package com.eastflyworld.leadyourboat.util.handlers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class LeadStateHandler {
    private static final Map<UUID, LeashState> LEASHES = new HashMap<UUID, LeashState>();
    private static final Map<UUID, PendingInteraction> PENDING_INTERACTIONS =
            new HashMap<UUID, PendingInteraction>();
    private static final long INTERACTION_TIMEOUT_MS = 2000L;

    private LeadStateHandler() {
    }

    public static void update(UUID boatId, UUID holderId, long revision) {
        LeashState current = LEASHES.get(boatId);
        if (current != null && revision < current.revision) {
            return;
        }

        PendingInteraction pending = PENDING_INTERACTIONS.get(boatId);
        if (pending != null && revision <= pending.revision) {
            return;
        }
        PENDING_INTERACTIONS.remove(boatId);
        LEASHES.put(boatId, new LeashState(holderId, revision));
    }

    public static UUID getHolder(UUID boatId) {
        PendingInteraction pending = PENDING_INTERACTIONS.get(boatId);
        if (pending != null && System.currentTimeMillis() < pending.expiresAt) {
            return null;
        }
        PENDING_INTERACTIONS.remove(boatId);
        LeashState state = LEASHES.get(boatId);
        return state == null ? null : state.holderId;
    }

    public static boolean requestInteraction(UUID boatId) {
        PendingInteraction pending = PENDING_INTERACTIONS.get(boatId);
        long now = System.currentTimeMillis();
        if (pending != null && now < pending.expiresAt) {
            return false;
        }

        PENDING_INTERACTIONS.remove(boatId);
        LeashState state = LEASHES.get(boatId);
        long revision = state == null ? -1L : state.revision;
        PENDING_INTERACTIONS.put(boatId, new PendingInteraction(
                revision,
                now + INTERACTION_TIMEOUT_MS
        ));
        return true;
    }

    public static void clear() {
        LEASHES.clear();
        PENDING_INTERACTIONS.clear();
    }

    private static final class LeashState {
        private final UUID holderId;
        private final long revision;

        private LeashState(UUID holderId, long revision) {
            this.holderId = holderId;
            this.revision = revision;
        }
    }

    private static final class PendingInteraction {
        private final long revision;
        private final long expiresAt;

        private PendingInteraction(long revision, long expiresAt) {
            this.revision = revision;
            this.expiresAt = expiresAt;
        }
    }
}
