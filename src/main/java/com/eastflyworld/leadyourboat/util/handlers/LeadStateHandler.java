package com.eastflyworld.leadyourboat.util.handlers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class LeadStateHandler {
    private static final Map<UUID, UUID> HOLDERS = new HashMap<UUID, UUID>();

    private LeadStateHandler() {
    }

    public static void update(UUID boatId, UUID holderId) {
        if (holderId == null) {
            HOLDERS.remove(boatId);
        } else {
            HOLDERS.put(boatId, holderId);
        }
    }

    public static UUID getHolder(UUID boatId) {
        return HOLDERS.get(boatId);
    }

    public static void clear() {
        HOLDERS.clear();
    }
}
