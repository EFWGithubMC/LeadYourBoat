package com.eastflyworld.leadyourboat;

import java.util.UUID;

import com.eastflyworld.leadyourboat.proxy.CommonProxy;
import com.eastflyworld.leadyourboat.util.BoatLeashActionHandler;
import com.eastflyworld.leadyourboat.util.BoatLeashActionMessage;
import com.eastflyworld.leadyourboat.util.LeadSyncMessage;
import com.eastflyworld.leadyourboat.util.events.LeadEvent;
import com.eastflyworld.leadyourboat.util.handlers.LeadSyncHandler;

import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumHand;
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

@Mod(modid = LeadYourBoat.MODID, name = LeadYourBoat.NAME, version = LeadYourBoat.VERSION)
public class LeadYourBoat {

	public static final String MODID = "leadyourboat";
	public static final String NAME = "Lead Your Boat";
	public static final String VERSION = "0.0.1";
	
    private static final String HOLDER_KEY = MODID + ":holder";
    private static final String CONSUMED_LEAD_KEY = MODID + ":consumed_lead";
    private static final String SYNC_REVISION_KEY = MODID + ":sync_revision";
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
        NETWORK.registerMessage(BoatLeashActionHandler.class, BoatLeashActionMessage.class, 1, Side.SERVER);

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
        boat.getEntityData().setUniqueId(HOLDER_KEY, holder);
        boat.getEntityData().setBoolean(CONSUMED_LEAD_KEY, consumedLead);
    }

    public static boolean didConsumeLead(EntityBoat boat) {
        return boat.getEntityData().getBoolean(CONSUMED_LEAD_KEY);
    }

    public static boolean clearHolder(EntityBoat boat) {
        boolean wasLeashed = getHolder(boat) != null;
        boat.getEntityData().removeTag(HOLDER_KEY);
        boat.getEntityData().removeTag(CONSUMED_LEAD_KEY);
        return wasLeashed;
    }

    public static boolean toggleLeash(EntityBoat boat, EntityPlayer player, EnumHand hand) {
        UUID holder = getHolder(boat);
        if (holder == null) {
            ItemStack held = player.getHeldItem(hand);
            if (held.isEmpty() || held.getItem() != Items.LEAD) {
                return false;
            }

            boolean consumeLead = !player.capabilities.isCreativeMode;
            boat.getEntityData().setUniqueId(HOLDER_KEY, player.getUniqueID());
            boat.getEntityData().setBoolean(CONSUMED_LEAD_KEY, consumeLead);
            if (consumeLead) {
                held.shrink(1);
            }
            boat.playSound(SoundEvents.ENTITY_LEASHKNOT_PLACE, 1.0F, 1.0F);
        } else {
            if (!holder.equals(player.getUniqueID())) {
                return false;
            }

            boolean returnLead = didConsumeLead(boat);
            clearHolder(boat);
            if (returnLead) {
                boat.entityDropItem(new ItemStack(Items.LEAD), 0.0F);
            }
            boat.playSound(SoundEvents.ENTITY_LEASHKNOT_BREAK, 1.0F, 1.0F);
        }

        sync(boat);
        return true;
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
}
