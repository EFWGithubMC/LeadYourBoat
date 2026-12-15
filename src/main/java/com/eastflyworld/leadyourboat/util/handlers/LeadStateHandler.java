package com.eastflyworld.leadyourboat.util.handlers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class LeadStateHandler {
    private static final Map<UUID, LeashState> LEASHES = new HashMap<UUID, LeashState>();
    private static final Map<UUID, Long> PENDING_DETACH = new HashMap<UUID, Long>();

    private LeadStateHandler() {
    }

    public static void update(UUID boatId, UUID holderId, long revision) {
        LeashState current = LEASHES.get(boatId);
        if (current != null && revision <= current.revision) {
            return;
        }
        Long pendingRevision = PENDING_DETACH.get(boatId);
        if (pendingRevision != null && revision <= pendingRevision.longValue()) {
            return;
        }
        PENDING_DETACH.remove(boatId);
        LEASHES.put(boatId, new LeashState(holderId, revision));
    }

    public static UUID getHolder(UUID boatId) {
        if (PENDING_DETACH.containsKey(boatId)) {
            return null;
        }
        LeashState state = LEASHES.get(boatId);
        return state == null ? null : state.holderId;
    }

    public static boolean requestDetach(UUID boatId) {
        if (PENDING_DETACH.containsKey(boatId)) {
            return false;
        }
        LeashState state = LEASHES.get(boatId);
        if (state == null || state.holderId == null) {
            return false;
        }
        PENDING_DETACH.put(boatId, state.revision);
        return true;
    }

    public static boolean canRequestAttach(UUID boatId) {
        return !isDetachPending(boatId)
                && (LEASHES.get(boatId) == null || LEASHES.get(boatId).holderId == null);
    }

    public static boolean isDetachPending(UUID boatId) {
        return PENDING_DETACH.containsKey(boatId);
    }

    public static void clear() {
        LEASHES.clear();
        PENDING_DETACH.clear();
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
