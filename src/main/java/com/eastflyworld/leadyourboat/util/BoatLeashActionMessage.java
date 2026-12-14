package com.eastflyworld.leadyourboat.util;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.EnumHand;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

public class BoatLeashActionMessage implements IMessage {
    private int entityId;
    private EnumHand hand;

    public BoatLeashActionMessage() {
    }

    public BoatLeashActionMessage(int entityId, EnumHand hand) {
        this.entityId = entityId;
        this.hand = hand;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entityId = buf.readInt();
        int handIndex = buf.readUnsignedByte();
        hand = handIndex < EnumHand.values().length ? EnumHand.values()[handIndex] : EnumHand.MAIN_HAND;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeByte(hand.ordinal());
    }

    public int getEntityId() {
        return entityId;
    }

    public EnumHand getHand() {
        return hand;
    }
}
