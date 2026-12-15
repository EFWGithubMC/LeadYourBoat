package com.eastflyworld.leadyourboat;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import com.eastflyworld.leadyourboat.proxy.CommonProxy;
import com.eastflyworld.leadyourboat.util.LeadSyncMessage;
import com.eastflyworld.leadyourboat.util.LeadDestroyerMessage;
import com.eastflyworld.leadyourboat.util.events.LeadEvent;
import com.eastflyworld.leadyourboat.util.handlers.LeadDestroyerHandler;
import com.eastflyworld.leadyourboat.util.handlers.LeadSyncHandler;

import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

@Mod(
        modid = LeadYourBoat.MODID,
        name = LeadYourBoat.NAME,
        version = LeadYourBoat.VERSION,
        dependencies = "required-after:mixinbooter@[8.9,)"
)
public class LeadYourBoat {

	public static final String MODID = "leadyourboat";
	public static final String NAME = "Lead Your Boat";
	public static final String VERSION = "0.0.1";
	
	private static final String HOLDER_KEY = MODID + ":holder";
	private static final String CONSUMED_LEAD_KEY = MODID + ":consumed_lead";
	private static final String SYNC_REVISION_KEY = MODID + ":sync_revision";
	private static final Map<UUID, PendingDetach> PENDING_DETACH =
	        new HashMap<UUID, PendingDetach>();
    public static SimpleNetworkWrapper NETWORK;
	
    @SidedProxy(
            clientSide = "com.eastflyworld.leadyourboat.proxy.ClientProxy",
            serverSide = "com.eastflyworld.leadyourboat.proxy.CommonProxy"
    )
    public static CommonProxy proxy;
	
	@EventHandler
	public void preInit(FMLPreInitializationEvent event) {
        NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        NETWORK.registerMessage(LeadSyncHandler.class, LeadSyncMessage.class, 0, Side.CLIENT);
        NETWORK.registerMessage(LeadDestroyerHandler.class, LeadDestroyerMessage.class, 1, Side.SERVER);

        MinecraftForge.EVENT_BUS.register(new LeadEvent());
        proxy.preInit();
	}
	
	@EventHandler
	public void init(FMLInitializationEvent event) {
		
	}
	
	@EventHandler
	public void postInit(FMLPostInitializationEvent event) {
		
	}
	
	@EventHandler
	public void serverInit(FMLServerStartingEvent event) {
		
	}
	
    public static UUID getHolder(EntityBoat boat) {
        NBTTagCompound data = boat.getEntityData();
        return data.hasUniqueId(HOLDER_KEY) ? data.getUniqueId(HOLDER_KEY) : null;
    }

    public static void setHolder(EntityBoat boat, UUID holder, boolean consumedLead) {
        NBTTagCompound data = boat.getEntityData();
        data.setUniqueId(HOLDER_KEY, holder);
        data.setBoolean(CONSUMED_LEAD_KEY, consumedLead);
    }

    public static boolean didConsumeLead(EntityBoat boat) {
        return boat.getEntityData().getBoolean(CONSUMED_LEAD_KEY);
    }

    public static boolean clearHolder(EntityBoat boat) {
        boolean wasLeashed = getHolder(boat) != null;
        NBTTagCompound data = boat.getEntityData();
        data.removeTag(HOLDER_KEY);
        data.removeTag(CONSUMED_LEAD_KEY);
        return wasLeashed;
    }

    public static boolean destroyLeash(EntityBoat boat, EntityPlayer player) {
        UUID holder = getHolder(boat);
        if (!player.isSneaking()
                || !player.isEntityAlive()
                || player.world != boat.world
                || player.getDistanceSq(boat) > 64.0D
                || holder == null
                || !holder.equals(player.getUniqueID())) {
            return false;
        }

        boolean returnLead = didConsumeLead(boat);
        if (!clearHolder(boat)) {
            return false;
        }

        boat.motionX = 0.0D;
        boat.motionY = 0.0D;
        boat.motionZ = 0.0D;
        boat.velocityChanged = true;
        if (returnLead) {
            boat.entityDropItem(new ItemStack(Items.LEAD), 0.0F);
        }
        boat.playSound(SoundEvents.ENTITY_LEASHKNOT_BREAK, 1.0F, 1.0F);
        sync(boat);
        return true;
    }

    public static boolean attachLeash(EntityBoat boat, EntityPlayer player, EnumHand hand) {
        if (!player.isSneaking()
                || hand != EnumHand.MAIN_HAND
                || !player.isEntityAlive()
                || player.world != boat.world
                || getHolder(boat) != null
                || isDetachPending(boat)) {
            return false;
        }

        ItemStack held = player.getHeldItem(hand);
        if (held.isEmpty() || held.getItem() != Items.LEAD) {
            return false;
        }

        boolean consumeLead = !player.capabilities.isCreativeMode;
        setHolder(boat, player.getUniqueID(), consumeLead);
        if (consumeLead) {
            held.shrink(1);
        }
        boat.playSound(SoundEvents.ENTITY_LEASHKNOT_PLACE, 1.0F, 1.0F);
        sync(boat);
        return true;
    }

    public static boolean beginDetach(EntityBoat boat, EntityPlayer player) {
        UUID holder = getHolder(boat);
        if (!player.isSneaking()
                || !player.isEntityAlive()
                || player.world != boat.world
                || player.getDistanceSq(boat) > 64.0D
                || holder == null
                || !player.getUniqueID().equals(holder)
                || isDetachPending(boat)) {
            return false;
        }

        PENDING_DETACH.put(boat.getUniqueID(), new PendingDetach(
                boat.dimension,
                boat.world.getTotalWorldTime() + 2L
        ));
        return true;
    }

    public static boolean isDetachPending(EntityBoat boat) {
        PendingDetach pending = PENDING_DETACH.get(boat.getUniqueID());
        if (pending == null) {
            return false;
        }
        if (pending.dimension != boat.dimension
                || boat.world.getTotalWorldTime() >= pending.expiresAt) {
            PENDING_DETACH.remove(boat.getUniqueID());
            return false;
        }
        return true;
    }

    public static void clearExpiredDetachRequests(World world) {
        Iterator<Map.Entry<UUID, PendingDetach>> iterator = PENDING_DETACH.entrySet().iterator();
        while (iterator.hasNext()) {
            PendingDetach pending = iterator.next().getValue();
            if (pending.dimension == world.provider.getDimension()
                    && world.getTotalWorldTime() >= pending.expiresAt) {
                iterator.remove();
            }
        }
    }

    public static void tickLeash(EntityBoat boat) {
        UUID holderId = getHolder(boat);
        if (holderId == null) {
            return;
        }

        EntityPlayerMP holder = ((WorldServer) boat.world).getMinecraftServer()
                .getPlayerList().getPlayerByUUID(holderId);
        if (holder == null || holder.dimension != boat.dimension) {
            breakLeash(boat);
            return;
        }

        double dx = holder.posX - boat.posX;
        double dy = holder.posY - boat.posY;
        double dz = holder.posZ - boat.posZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (distance > 10.0D) {
            breakLeash(boat);
            return;
        }

        if (distance > 6.0D) {
            double nx = dx / distance;
            double ny = dy / distance;
            double nz = dz / distance;
            boat.motionX += nx * Math.abs(nx) * 0.4D;
            boat.motionY += ny * Math.abs(ny) * 0.4D;
            boat.motionZ += nz * Math.abs(nz) * 0.4D;
        }

    }

    private static void breakLeash(EntityBoat boat) {
        boolean returnLead = didConsumeLead(boat);
        if (!clearHolder(boat)) {
            return;
        }

        boat.motionX = 0.0D;
        boat.motionY = 0.0D;
        boat.motionZ = 0.0D;
        boat.velocityChanged = true;
        if (returnLead) {
            boat.entityDropItem(new ItemStack(Items.LEAD), 0.0F);
        }
        boat.playSound(SoundEvents.ENTITY_LEASHKNOT_BREAK, 1.0F, 1.0F);
        sync(boat);
    }

    public static void sync(EntityBoat boat) {
        NBTTagCompound data = boat.getEntityData();
        long revision = data.getLong(SYNC_REVISION_KEY) + 1L;
        data.setLong(SYNC_REVISION_KEY, revision);
        UUID holder = getHolder(boat);
        LeadSyncMessage message = new LeadSyncMessage(
                boat.dimension,
                boat.getUniqueID(),
                holder,
                revision
        );
        for (net.minecraft.entity.player.EntityPlayer player : boat.world.playerEntities) {
            if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
                NETWORK.sendTo(message, (net.minecraft.entity.player.EntityPlayerMP) player);
            }
        }
    }

    private static final class PendingDetach {
        private final int dimension;
        private final long expiresAt;

        private PendingDetach(int dimension, long expiresAt) {
            this.dimension = dimension;
            this.expiresAt = expiresAt;
        }
    }
}
