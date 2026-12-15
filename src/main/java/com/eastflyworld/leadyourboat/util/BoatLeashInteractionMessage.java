package com.eastflyworld.leadyourboat.util;

import java.util.UUID;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

public class BoatLeashInteractionMessage implements IMessage {
    private int dimension;
    private int entityId;
    private UUID boatId;

    public BoatLeashInteractionMessage() {
    }

    public BoatLeashInteractionMessage(int dimension, int entityId, UUID boatId) {
        this.dimension = dimension;
        this.entityId = entityId;
        this.boatId = boatId;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        dimension = buf.readInt();
        entityId = buf.readInt();
        boatId = new UUID(buf.readLong(), buf.readLong());
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(dimension);
        buf.writeInt(entityId);
        buf.writeLong(boatId.getMostSignificantBits());
        buf.writeLong(boatId.getLeastSignificantBits());
    }

    public int getDimension() {
        return dimension;
    }

    public int getEntityId() {
        return entityId;
    }

    public UUID getBoatId() {
        return boatId;
    }
}
