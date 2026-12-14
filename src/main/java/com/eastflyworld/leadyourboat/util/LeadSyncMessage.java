package com.eastflyworld.leadyourboat.util;

import java.util.UUID;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

public class LeadSyncMessage implements IMessage {
    private int dimension;
    private UUID boatId;
    private UUID holderId;
    private long revision;

    public LeadSyncMessage() {
    }

    public LeadSyncMessage(int dimension, UUID boatId, UUID holderId, long revision) {
        this.dimension = dimension;
        this.boatId = boatId;
        this.holderId = holderId;
        this.revision = revision;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        dimension = buf.readInt();
        boatId = new UUID(buf.readLong(), buf.readLong());
        if (buf.readBoolean()) {
            holderId = new UUID(buf.readLong(), buf.readLong());
        } else {
            holderId = null;
        }
        revision = buf.readLong();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(dimension);
        buf.writeLong(boatId.getMostSignificantBits());
        buf.writeLong(boatId.getLeastSignificantBits());
        buf.writeBoolean(holderId != null);
        if (holderId != null) {
            buf.writeLong(holderId.getMostSignificantBits());
            buf.writeLong(holderId.getLeastSignificantBits());
        }
        buf.writeLong(revision);
    }

    public int getDimension() {
        return dimension;
    }

    public UUID getBoatId() {
        return boatId;
    }

    public UUID getHolderId() {
        return holderId;
    }

    public long getRevision() {
        return revision;
    }
}
