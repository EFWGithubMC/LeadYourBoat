package com.eastflyworld.leadyourboat.mixin;

import java.util.UUID;

import com.eastflyworld.leadyourboat.LeadYourBoat;
import com.eastflyworld.leadyourboat.api.ILeashableBoat;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityBoat.class)
public abstract class EntityBoatMixin implements ILeashableBoat {
    @Unique
    private UUID leadYourBoat$holder;

    @Unique
    private boolean leadYourBoat$consumedLead;

    @Unique
    private long leadYourBoat$syncRevision;

    @Override
    public UUID leadYourBoat$getHolder() {
        return leadYourBoat$holder;
    }

    @Override
    public void leadYourBoat$setHolder(UUID holder) {
        leadYourBoat$holder = holder;
    }

    @Override
    public boolean leadYourBoat$didConsumeLead() {
        return leadYourBoat$consumedLead;
    }

    @Override
    public void leadYourBoat$setConsumedLead(boolean consumed) {
        leadYourBoat$consumedLead = consumed;
    }

    @Override
    public long leadYourBoat$getSyncRevision() {
        return leadYourBoat$syncRevision;
    }

    @Override
    public void leadYourBoat$setSyncRevision(long revision) {
        leadYourBoat$syncRevision = revision;
    }

    @Override
    public long leadYourBoat$incrementSyncRevision() {
        return ++leadYourBoat$syncRevision;
    }

    @Inject(method = "processInitialInteract", at = @At("HEAD"), cancellable = true)
    private void leadYourBoat$handleLeashInteraction(EntityPlayer player, EnumHand hand,
                                                      CallbackInfoReturnable<Boolean> callback) {
        if (!player.isSneaking()) {
            return;
        }

        if (!player.world.isRemote) {
            LeadYourBoat.toggleLeash((EntityBoat) (Object) this, player, hand);
        }
        callback.setReturnValue(Boolean.TRUE);
    }

    @Inject(method = "onUpdate", at = @At("TAIL"))
    private void leadYourBoat$updateTether(CallbackInfo callback) {
        EntityBoat boat = (EntityBoat) (Object) this;
        if (!boat.world.isRemote) {
            LeadYourBoat.tickLeash(boat);
        }
    }
}
