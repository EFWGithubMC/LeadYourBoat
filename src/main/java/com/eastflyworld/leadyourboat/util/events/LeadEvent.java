package com.eastflyworld.leadyourboat.util.events;

import java.util.UUID;

import com.eastflyworld.leadyourboat.LeadYourBoat;
import com.eastflyworld.leadyourboat.util.BoatLeashActionMessage;
import com.eastflyworld.leadyourboat.util.handlers.LeadStateHandler;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class LeadEvent {
    private static final double SLACK_DISTANCE = 6.0D;
    private static final double BREAK_DISTANCE = 10.0D;

    @SubscribeEvent
    public void onBoatInteract(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        EntityPlayer player = event.getEntityPlayer();
        EnumHand hand = event.getHand();

        if (!(target instanceof EntityBoat) || !player.isSneaking()) {
            return;
        }

        EntityBoat boat = (EntityBoat) target;
        // Always send the sneaking boat interaction to the server; it decides whether to attach or release.
        event.setCancellationResult(EnumActionResult.SUCCESS);
        event.setCanceled(true);
        if (player.world.isRemote) {
            LeadYourBoat.NETWORK.sendToServer(new BoatLeashActionMessage(boat.getEntityId(), hand));
        }
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }

        World world = event.world;
        boolean sendPeriodicSync = world.getTotalWorldTime() % 20L == 0L;

        for (Entity entity : world.loadedEntityList) {
            if (!(entity instanceof EntityBoat)) {
                continue;
            }

            EntityBoat boat = (EntityBoat) entity;
            UUID holderId = LeadYourBoat.getHolder(boat);
            if (holderId == null) {
                continue;
            }

            EntityPlayerMP holder = ((WorldServer) world).getMinecraftServer()
                    .getPlayerList().getPlayerByUUID(holderId);
            if (holder == null || holder.dimension != boat.dimension) {
                detachBoat(boat, true);
                continue;
            }

            double dx = holder.posX - boat.posX;
            double dy = holder.posY - boat.posY;
            double dz = holder.posZ - boat.posZ;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

            if (distance > BREAK_DISTANCE) {
                detachBoat(boat, true);
            } else if (distance > SLACK_DISTANCE) {
                double nx = dx / distance;
                double ny = dy / distance;
                double nz = dz / distance;
                boat.motionX += nx * Math.abs(nx) * 0.4D;
                boat.motionY += ny * Math.abs(ny) * 0.4D;
                boat.motionZ += nz * Math.abs(nz) * 0.4D;
            }

            if (sendPeriodicSync && LeadYourBoat.getHolder(boat) != null) {
                LeadYourBoat.sync(boat);
            }
        }
    }

    private static void detachBoat(EntityBoat boat, boolean playBreakSound) {
        boolean returnLead = LeadYourBoat.didConsumeLead(boat);
        if (!LeadYourBoat.clearHolder(boat)) {
            return;
        }

        if (returnLead) {
            boat.entityDropItem(new ItemStack(Items.LEAD), 0.0F);
        }
        if (playBreakSound) {
            boat.playSound(SoundEvents.ENTITY_LEASHKNOT_BREAK, 1.0F, 1.0F);
        }
        LeadYourBoat.sync(boat);
    }

    @SubscribeEvent
    public void onBoatJoinWorld(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityBoat)) {
            return;
        }

        EntityBoat boat = (EntityBoat) event.getEntity();
        if (LeadYourBoat.getHolder(boat) != null) {
        	LeadYourBoat.sync(boat);
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
        	LeadStateHandler.clear();
        }
    }
}
