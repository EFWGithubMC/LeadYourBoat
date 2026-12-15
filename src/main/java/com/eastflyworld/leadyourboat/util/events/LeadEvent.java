package com.eastflyworld.leadyourboat.util.events;

import com.eastflyworld.leadyourboat.LeadYourBoat;
import com.eastflyworld.leadyourboat.util.handlers.LeadStateHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class LeadEvent {
    @SubscribeEvent
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote) {
            return;
        }

        Entity entity = event.getEntity();
        if (entity instanceof EntityBoat && LeadYourBoat.getHolder((EntityBoat) entity) != null) {
            LeadYourBoat.sync((EntityBoat) entity);
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
            LeadStateHandler.clear();
        }
    }
}
