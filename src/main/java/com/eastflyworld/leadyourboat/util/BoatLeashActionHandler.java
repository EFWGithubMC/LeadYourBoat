package com.eastflyworld.leadyourboat.util;

import com.eastflyworld.leadyourboat.LeadYourBoat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class BoatLeashActionHandler implements IMessageHandler<BoatLeashActionMessage, IMessage> {
    @Override
    public IMessage onMessage(final BoatLeashActionMessage message, final MessageContext context) {
        final EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                if (!player.isEntityAlive() || !player.isSneaking()) {
                    return;
                }

                Entity entity = player.world.getEntityByID(message.getEntityId());
                if (!(entity instanceof EntityBoat) || player.getDistanceSq(entity) > 64.0D) {
                    return;
                }

                LeadYourBoat.toggleLeash((EntityBoat) entity, player, message.getHand());
            }
        });
        return null;
    }
}
