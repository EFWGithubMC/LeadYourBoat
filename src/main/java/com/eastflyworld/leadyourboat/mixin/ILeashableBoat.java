package com.eastflyworld.leadyourboat.mixin;

import java.util.UUID;

public interface ILeashableBoat {
    UUID leadYourBoat$getHolder();

    void leadYourBoat$setHolder(UUID holder);

    boolean leadYourBoat$didConsumeLead();

    void leadYourBoat$setConsumedLead(boolean consumed);

    long leadYourBoat$getSyncRevision();

    void leadYourBoat$setSyncRevision(long revision);

    long leadYourBoat$incrementSyncRevision();
}
