package com.eastflyworld.leadyourboat.mixin;

import com.eastflyworld.leadyourboat.LeadYourBoat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityLeashMixin {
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

        NBTTagCompound entityData = entity.getEntityData();
        if (!entityData.hasUniqueId("leadyourboat:holder")) {
            compound.setBoolean("Leashed", false);
            compound.removeTag("Leash");
        } else {
            NBTTagCompound leash = new NBTTagCompound();
            leash.setUniqueId("UUID", entityData.getUniqueId("leadyourboat:holder"));
            compound.setBoolean("Leashed", true);
            compound.setTag("Leash", leash);
        }
        compound.setBoolean("LeadYourBoatConsumedLead", entityData.getBoolean("leadyourboat:consumed_lead"));
        compound.setLong("LeadYourBoatSyncRevision", entityData.getLong("leadyourboat:sync_revision"));
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void leadYourBoat$readLeashData(NBTTagCompound compound, CallbackInfo callback) {
        Entity entity = (Entity) (Object) this;
        if (!(entity instanceof EntityBoat)) {
            return;
        }

        NBTTagCompound entityData = entity.getEntityData();
        if (compound.getBoolean("Leashed") && compound.hasKey("Leash", 10)) {
            NBTTagCompound leash = compound.getCompoundTag("Leash");
            if (leash.hasUniqueId("UUID")) {
                entityData.setUniqueId("leadyourboat:holder", leash.getUniqueId("UUID"));
            }
        } else if (compound.hasKey("Leashed", 1)) {
            entityData.removeTag("leadyourboat:holder");
        }
        if (compound.hasKey("LeadYourBoatConsumedLead", 1)) {
            entityData.setBoolean("leadyourboat:consumed_lead",
                    compound.getBoolean("LeadYourBoatConsumedLead"));
        }
        if (compound.hasKey("LeadYourBoatSyncRevision", 99)) {
            entityData.setLong("leadyourboat:sync_revision",
                    compound.getLong("LeadYourBoatSyncRevision"));
        }
    }
}
