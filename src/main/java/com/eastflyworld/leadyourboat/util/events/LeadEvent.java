package com.eastflyworld.leadyourboat.util.events;

import com.eastflyworld.leadyourboat.LeadYourBoat;
import com.eastflyworld.leadyourboat.util.BoatLeashInteractionMessage;
import com.eastflyworld.leadyourboat.util.handlers.LeadStateHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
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
        cancelInteraction(event);
        if (event.getEntityPlayer().world.isRemote
                && LeadStateHandler.requestInteraction(boat.getUniqueID())) {
            LeadYourBoat.NETWORK.sendToServer(new BoatLeashInteractionMessage(
                    boat.dimension,
                    boat.getEntityId(),
                    boat.getUniqueID()
            ));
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

    @SubscribeEvent
    public void onPlayerLoggedIn(
            net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            syncLoadedBoats((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(
            net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            syncLoadedBoats((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onPlayerStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof EntityBoat
                && event.getEntityPlayer() instanceof EntityPlayerMP) {
            LeadYourBoat.syncTo(
                    (EntityBoat) event.getTarget(),
                    (EntityPlayerMP) event.getEntityPlayer()
            );
        }
    }

    private static void syncLoadedBoats(EntityPlayerMP player) {
        for (Entity entity : player.world.loadedEntityList) {
            if (entity instanceof EntityBoat) {
                LeadYourBoat.syncTo((EntityBoat) entity, player);
            }
        }
    }
}
