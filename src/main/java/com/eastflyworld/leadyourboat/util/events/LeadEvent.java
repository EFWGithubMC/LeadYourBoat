package com.eastflyworld.leadyourboat.util.events;

import java.util.UUID;

import com.eastflyworld.leadyourboat.LeadYourBoat;
import com.eastflyworld.leadyourboat.util.LeadDestroyerMessage;
import com.eastflyworld.leadyourboat.util.handlers.LeadStateHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class LeadEvent {
    @SubscribeEvent
    public void onBoatInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        handleBoatInteract(event, event.getTarget());
    }

    @SubscribeEvent
    public void onBoatInteract(PlayerInteractEvent.EntityInteract event) {
        handleBoatInteract(event, event.getTarget());
    }

    private void handleBoatInteract(PlayerInteractEvent event, Entity target) {
        if (!(target instanceof EntityBoat)
                || !event.getEntityPlayer().isSneaking()
                || event.getHand() != EnumHand.MAIN_HAND) {
            return;
        }

        event.setCancellationResult(EnumActionResult.SUCCESS);
        event.setCanceled(true);
        EntityBoat boat = (EntityBoat) target;
        if (event.getEntityPlayer().world.isRemote) {
            UUID clientHolder = LeadStateHandler.getHolder(boat.getUniqueID());
            if (event.getEntityPlayer().getUniqueID().equals(clientHolder)
                    && LeadStateHandler.requestDetach(boat.getUniqueID())) {
                LeadYourBoat.NETWORK.sendToServer(new LeadDestroyerMessage(
                        boat.dimension,
                        boat.getEntityId(),
                        boat.getUniqueID()
                ));
            }
            return;
        }

        if (LeadYourBoat.getHolder(boat) != null) {
            return;
        }
        LeadYourBoat.toggleLeash(boat, event.getEntityPlayer(), event.getHand());
    }

    @SubscribeEvent
    public void onLeashedBoatAttack(AttackEntityEvent event) {
        if (!(event.getTarget() instanceof EntityBoat)) {
            return;
        }

        EntityBoat boat = (EntityBoat) event.getTarget();
        UUID holder;
        if (event.getEntityPlayer().world.isRemote) {
            holder = LeadStateHandler.getHolder(boat.getUniqueID());
        } else {
            holder = LeadYourBoat.getHolder(boat);
        }

        if (holder == null || !holder.equals(event.getEntityPlayer().getUniqueID())) {
            return;
        }

        event.setCanceled(true);
        if (event.getEntityPlayer().world.isRemote) {
            if (LeadStateHandler.requestDetach(boat.getUniqueID())) {
                LeadYourBoat.NETWORK.sendToServer(new LeadDestroyerMessage(
                        boat.dimension,
                        boat.getEntityId(),
                        boat.getUniqueID()
                ));
            }
        } else {
            LeadYourBoat.destroyLeash(boat, event.getEntityPlayer());
        }
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }

        for (Entity entity : event.world.loadedEntityList) {
            if (entity instanceof EntityBoat) {
                LeadYourBoat.tickLeash((EntityBoat) entity);
            }
        }
    }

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
