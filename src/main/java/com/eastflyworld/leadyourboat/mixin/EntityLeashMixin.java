package com.eastflyworld.leadyourboat.mixin;

import java.util.UUID;

import com.eastflyworld.leadyourboat.LeadYourBoat;
import com.eastflyworld.leadyourboat.api.ILeashableBoat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityLeashMixin implements ILeashableBoat {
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
        Entity entity = (Entity) (Object) this;
        if (!(entity instanceof EntityBoat) || !player.isSneaking()) {
            return;
        }

        if (!player.world.isRemote) {
            LeadYourBoat.toggleLeash((EntityBoat) entity, player, hand);
        }
        callback.setReturnValue(Boolean.TRUE);
    }

    @Inject(method = "writeToNBT", at = @At("TAIL"))
    private void leadYourBoat$writeLeashData(NBTTagCompound compound,
                                              CallbackInfoReturnable<NBTTagCompound> callback) {
        Entity entity = (Entity) (Object) this;
        if (!(entity instanceof EntityBoat)) {
            return;
        }

        ILeashableBoat leashable = (ILeashableBoat) entity;
        UUID holder = leashable.leadYourBoat$getHolder();
        if (holder == null) {
            compound.setBoolean("Leashed", false);
            compound.removeTag("Leash");
        } else {
            NBTTagCompound leash = new NBTTagCompound();
            leash.setUniqueId("UUID", holder);
            compound.setBoolean("Leashed", true);
            compound.setTag("Leash", leash);
        }
        compound.setBoolean("LeadYourBoatConsumedLead", leashable.leadYourBoat$didConsumeLead());
        compound.setLong("LeadYourBoatSyncRevision", leashable.leadYourBoat$getSyncRevision());
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void leadYourBoat$readLeashData(NBTTagCompound compound, CallbackInfo callback) {
        Entity entity = (Entity) (Object) this;
        if (!(entity instanceof EntityBoat)) {
            return;
        }

        ILeashableBoat leashable = (ILeashableBoat) entity;
        UUID holder = null;
        if (compound.getBoolean("Leashed") && compound.hasKey("Leash", 10)) {
            NBTTagCompound leash = compound.getCompoundTag("Leash");
            if (leash.hasUniqueId("UUID")) {
                holder = leash.getUniqueId("UUID");
            }
        }
        leashable.leadYourBoat$setHolder(holder);
        leashable.leadYourBoat$setConsumedLead(compound.getBoolean("LeadYourBoatConsumedLead"));
        leashable.leadYourBoat$setSyncRevision(compound.getLong("LeadYourBoatSyncRevision"));

        NBTTagCompound legacyData = entity.getEntityData();
        if (holder == null && legacyData.hasUniqueId("leadyourboat:holder")) {
            leashable.leadYourBoat$setHolder(legacyData.getUniqueId("leadyourboat:holder"));
            leashable.leadYourBoat$setConsumedLead(legacyData.getBoolean("leadyourboat:consumed_lead"));
            legacyData.removeTag("leadyourboat:holder");
            legacyData.removeTag("leadyourboat:consumed_lead");
        }
        if (legacyData.hasKey("leadyourboat:sync_revision", 99)) {
            leashable.leadYourBoat$setSyncRevision(Math.max(
                    leashable.leadYourBoat$getSyncRevision(),
                    legacyData.getLong("leadyourboat:sync_revision")
            ));
            legacyData.removeTag("leadyourboat:sync_revision");
        }
    }
}
