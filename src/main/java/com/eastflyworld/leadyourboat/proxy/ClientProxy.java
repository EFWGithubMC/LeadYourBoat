package com.eastflyworld.leadyourboat.proxy;

import com.eastflyworld.leadyourboat.util.LeadSyncMessage;
import com.eastflyworld.leadyourboat.util.handlers.LeadRenderHandler;
import com.eastflyworld.leadyourboat.util.handlers.LeadStateHandler;

import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {
    @Override
    public void preInit() {
        MinecraftForge.EVENT_BUS.register(new LeadRenderHandler());
    }

    @Override
    public void handleSync(final LeadSyncMessage message) {
        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                if (Minecraft.getMinecraft().world != null
                        && Minecraft.getMinecraft().world.provider.getDimension() == message.getDimension()) {
                    LeadStateHandler.update(message.getBoatId(), message.getHolderId(), message.getRevision());
                }
            }
        });
    }
}
