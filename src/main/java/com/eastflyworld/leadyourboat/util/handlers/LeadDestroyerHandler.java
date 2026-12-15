package com.eastflyworld.leadyourboat.util.handlers;

import com.eastflyworld.leadyourboat.LeadYourBoat;
import com.eastflyworld.leadyourboat.util.LeadDestroyerMessage;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class LeadDestroyerHandler implements IMessageHandler<LeadDestroyerMessage, IMessage> {
    @Override
    public IMessage onMessage(final LeadDestroyerMessage message, final MessageContext context) {
        final EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                Entity entity = player.world.getEntityByID(message.getEntityId());
                if (!(entity instanceof EntityBoat)) {
                    return;
                }

                EntityBoat boat = (EntityBoat) entity;
                if (!boat.getUniqueID().equals(message.getBoatId())
                        || boat.dimension != message.getDimension()) {
                    return;
                }

                if (!player.isEntityAlive()
                        || player.dimension != message.getDimension()
                        || !player.isSneaking()
                        || player.getDistanceSq(boat) > 64.0D
                        || !LeadYourBoat.beginDetach(boat, player)) {
                    LeadYourBoat.sync(boat);
                    return;
                }

                if (!LeadYourBoat.destroyLeash(boat, player)) {
                    LeadYourBoat.sync(boat);
                }
            }
        });
        return null;
    }
}
