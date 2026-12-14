package com.eastflyworld.leadyourboat.util.handlers;

import java.util.UUID;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class LeadRenderHandler {
    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null) {
            return;
        }

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        boolean drawing = false;

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GL11.glLineWidth(2.0F);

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

            if (!drawing) {
                buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
                drawing = true;
            }

            double partialTicks = event.getPartialTicks();
            Vec3d from = new Vec3d(
                    holder.lastTickPosX + (holder.posX - holder.lastTickPosX) * partialTicks,
                    holder.lastTickPosY + (holder.posY - holder.lastTickPosY) * partialTicks + holder.getEyeHeight() * 0.5D,
                    holder.lastTickPosZ + (holder.posZ - holder.lastTickPosZ) * partialTicks
            );
            Vec3d to = new Vec3d(
                    boat.lastTickPosX + (boat.posX - boat.lastTickPosX) * partialTicks,
                    boat.lastTickPosY + (boat.posY - boat.lastTickPosY) * partialTicks + 0.3D,
                    boat.lastTickPosZ + (boat.posZ - boat.lastTickPosZ) * partialTicks
            );
            double cameraX = minecraft.getRenderManager().viewerPosX;
            double cameraY = minecraft.getRenderManager().viewerPosY;
            double cameraZ = minecraft.getRenderManager().viewerPosZ;

            addVertex(buffer, from.x - cameraX, from.y - cameraY, from.z - cameraZ);
            addVertex(buffer, to.x - cameraX, to.y - cameraY, to.z - cameraZ);
        }

        if (drawing) {
            tessellator.draw();
        }

        GL11.glLineWidth(1.0F);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private static void addVertex(BufferBuilder buffer, double x, double y, double z) {
        buffer.pos(x, y, z).color(0.72F, 0.62F, 0.42F, 1.0F).endVertex();
    }
}
