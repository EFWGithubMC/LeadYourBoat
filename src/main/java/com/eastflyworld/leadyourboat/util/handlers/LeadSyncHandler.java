package com.eastflyworld.leadyourboat.util.handlers;

import com.eastflyworld.leadyourboat.LeadYourBoat;
import com.eastflyworld.leadyourboat.util.LeadSyncMessage;

import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class LeadSyncHandler implements IMessageHandler<LeadSyncMessage, IMessage> {
    @Override
    public IMessage onMessage(LeadSyncMessage message, MessageContext context) {
        LeadYourBoat.proxy.handleSync(message);
        return null;
    }
}
