package com.eastflyworld.leadyourboat.util.events;

import java.util.UUID;

import com.eastflyworld.leadyourboat.LeadYourBoat;
import com.eastflyworld.leadyourboat.util.LeadDestroyerMessage;
import com.eastflyworld.leadyourboat.util.handlers.LeadStateHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.init.Items;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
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

        EntityBoat boat = (EntityBoat) target;
        if (event.getEntityPlayer().world.isRemote) {
            if (LeadStateHandler.isDetachPending(boat.getUniqueID())) {
                cancelInteraction(event);
                return;
            }

            UUID clientHolder = LeadStateHandler.getHolder(boat.getUniqueID());
            if (clientHolder != null) {
                if (event.getEntityPlayer().getUniqueID().equals(clientHolder)
                        && LeadStateHandler.requestDetach(boat.getUniqueID())) {
                    LeadYourBoat.NETWORK.sendToServer(new LeadDestroyerMessage(
                            boat.dimension,
                            boat.getEntityId(),
                            boat.getUniqueID()
                    ));
                }
                cancelInteraction(event);
            } else if (LeadStateHandler.canRequestAttach(boat.getUniqueID())
                    && !event.getEntityPlayer().getHeldItem(event.getHand()).isEmpty()
                    && event.getEntityPlayer().getHeldItem(event.getHand()).getItem()
                            == Items.LEAD) {
                cancelInteraction(event);
            }
            return;
        }

        UUID holder = LeadYourBoat.getHolder(boat);
        if (LeadYourBoat.isDetachPending(boat)) {
            cancelInteraction(event);
        } else if (holder == null) {
            if (LeadYourBoat.attachLeash(boat, event.getEntityPlayer(), event.getHand())) {
                cancelInteraction(event);
            }
        } else if (holder.equals(event.getEntityPlayer().getUniqueID())) {
            cancelInteraction(event);
        }
    }

    private static void cancelInteraction(PlayerInteractEvent event) {
        event.setCancellationResult(EnumActionResult.SUCCESS);
        event.setCanceled(true);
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
        LeadYourBoat.clearExpiredDetachRequests(event.world);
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
