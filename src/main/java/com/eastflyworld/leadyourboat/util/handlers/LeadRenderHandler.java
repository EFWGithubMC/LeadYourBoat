package com.eastflyworld.leadyourboat.util.handlers;

import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class LeadRenderHandler {
    private static double interpolate(double start, double end, double partialTicks) {
        return start + (end - start) * partialTicks;
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null) {
            return;
        }

        double partialTicks = event.getPartialTicks();
        double cameraX = minecraft.getRenderManager().viewerPosX;
        double cameraY = minecraft.getRenderManager().viewerPosY;
        double cameraZ = minecraft.getRenderManager().viewerPosZ;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();

        for (Entity entity : minecraft.world.loadedEntityList) {
            if (!(entity instanceof EntityBoat)) {
                continue;
            }

            EntityBoat boat = (EntityBoat) entity;
            UUID holderId = LeadStateHandler.getHolder(boat.getUniqueID());
            if (holderId == null) {
                continue;
            }

            EntityPlayer holder = minecraft.world.getPlayerEntityByUUID(holderId);
            if (holder == null) {
                continue;
            }

            if (boat.getDistance(holder) > 10.0F) {
                LeadStateHandler.update(boat.getUniqueID(), null);
                continue;
            }

            double holderYaw = interpolate(holder.prevRotationYaw, holder.rotationYaw, partialTicks * 0.5D)
                    * 0.01745329238474369D;
            double holderPitch = interpolate(holder.prevRotationPitch, holder.rotationPitch, partialTicks * 0.5D)
                    * 0.01745329238474369D;
            double holderCosYaw = Math.cos(holderYaw);
            double holderSinYaw = Math.sin(holderYaw);
            double holderSinPitch = Math.sin(holderPitch);
            double holderCosPitch = Math.cos(holderPitch);

            double holderX = interpolate(holder.prevPosX, holder.posX, partialTicks)
                    - holderCosYaw * 0.7D - holderSinYaw * 0.5D * holderCosPitch;
            double holderY = interpolate(
                    holder.prevPosY + holder.getEyeHeight() * 0.7D,
                    holder.posY + holder.getEyeHeight() * 0.7D,
                    partialTicks
            ) - holderSinPitch * 0.5D - 0.25D;
            double holderZ = interpolate(holder.prevPosZ, holder.posZ, partialTicks)
                    - holderSinYaw * 0.7D + holderCosYaw * 0.5D * holderCosPitch;

            double boatYaw = interpolate(boat.prevRotationYaw, boat.rotationYaw, partialTicks)
                    * 0.01745329238474369D + Math.PI / 2.0D;
            double boatOffsetX = Math.cos(boatYaw) * boat.width * 0.4D;
            double boatOffsetZ = Math.sin(boatYaw) * boat.width * 0.4D;
            double x = interpolate(boat.prevPosX, boat.posX, partialTicks) + boatOffsetX - cameraX;
            double y = interpolate(boat.prevPosY, boat.posY, partialTicks)
                    - (1.6D - boat.height) * 0.5D - cameraY;
            double z = interpolate(boat.prevPosZ, boat.posZ, partialTicks) + boatOffsetZ - cameraZ;

            double dx = holderX - (x + cameraX);
            double dy = holderY - (y + cameraY);
            double dz = holderZ - (z + cameraZ);

            drawVanillaLeash(tessellator, buffer, x, y, z, dx, dy, dz);
        }

        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
    }

    private static void drawVanillaLeash(Tessellator tessellator, BufferBuilder buffer,
                                         double x, double y, double z,
                                         double dx, double dy, double dz) {
        for (int pass = 0; pass < 2; pass++) {
            buffer.begin(5, DefaultVertexFormats.POSITION_COLOR);

            for (int segment = 0; segment <= 24; segment++) {
                float red = 0.5F;
                float green = 0.4F;
                float blue = 0.3F;

                if (segment % 2 == 0) {
                    red *= 0.7F;
                    green *= 0.7F;
                    blue *= 0.7F;
                }

                double progress = segment / 24.0D;
                double ropeX = x + dx * progress;
                double ropeY = y + dy * (progress * progress + progress) * 0.5D
                        + (24.0D - segment) / 18.0D + 0.125D;
                double ropeZ = z + dz * progress;

                if (pass == 0) {
                    buffer.pos(ropeX, ropeY, ropeZ).color(red, green, blue, 1.0F).endVertex();
                    buffer.pos(ropeX + 0.025D, ropeY + 0.025D, ropeZ)
                            .color(red, green, blue, 1.0F).endVertex();
                } else {
                    buffer.pos(ropeX, ropeY + 0.025D, ropeZ)
                            .color(red, green, blue, 1.0F).endVertex();
                    buffer.pos(ropeX + 0.025D, ropeY, ropeZ + 0.025D)
                            .color(red, green, blue, 1.0F).endVertex();
                }
            }

            tessellator.draw();
        }
    }
}
