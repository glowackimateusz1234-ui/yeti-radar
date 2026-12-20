package com.yetiradar;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Yeti Radar
 * <p>
 * The "Yeti" on anarchia.gg's Christmas event zone is a reskinned vanilla
 * Iron Golem. This mod scans nearby Iron Golem entities on the client side
 * and draws a small HUD readout (arrow + distance) pointing to the closest
 * one, so you can find it without walking around blind.
 * <p>
 * Purely client-side, read-only: it only reads entity positions the client
 * already receives from the server and renders text on your own screen. It
 * does not modify gameplay, send extra packets, or give any advantage beyond
 * "which way do I walk".
 */
public class YetiRadarClient implements ClientModInitializer {

    // How far around the player to look for golems, in blocks.
    private static final double SEARCH_RADIUS = 96.0;

    private static final String[] ARROWS = {"\u2191", "\u2197", "\u2192", "\u2198", "\u2193", "\u2199", "\u2190", "\u2196"};

    @Override
    public void onInitializeClient() {
        HudRenderCallback.EVENT.register(this::renderHud);
    }

    private void renderHud(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) {
            return;
        }

        Vec3d playerPos = client.player.getPos();
        Box searchBox = new Box(
                playerPos.x - SEARCH_RADIUS, playerPos.y - SEARCH_RADIUS, playerPos.z - SEARCH_RADIUS,
                playerPos.x + SEARCH_RADIUS, playerPos.y + SEARCH_RADIUS, playerPos.z + SEARCH_RADIUS
        );

        List<IronGolemEntity> golems = client.world.getEntitiesByClass(
                IronGolemEntity.class, searchBox, golem -> true
        );

        if (golems.isEmpty()) {
            drawLabel(context, client, "Yeti: brak w zasi\u0119gu " + (int) SEARCH_RADIUS + "m", 0x808080);
            return;
        }

        IronGolemEntity nearest = null;
        double nearestDistSq = Double.MAX_VALUE;
        for (IronGolemEntity golem : golems) {
            double distSq = golem.getPos().squaredDistanceTo(playerPos);
            if (distSq < nearestDistSq) {
                nearestDistSq = distSq;
                nearest = golem;
            }
        }
        if (nearest == null) {
            return;
        }

        double distance = Math.sqrt(nearestDistSq);
        double dx = nearest.getX() - playerPos.x;
        double dz = nearest.getZ() - playerPos.z;

        // Angle to target in Minecraft's yaw convention (0 = south, clockwise).
        double angleToTarget = Math.toDegrees(Math.atan2(-dx, dz));
        double relativeAngle = MathHelper.wrapDegrees(angleToTarget - client.player.getYaw());

        String arrow = arrowForAngle(relativeAngle);
        String label = String.format("%s Yeti: %.0fm", arrow, distance);
        drawLabel(context, client, label, 0x55FFFF);
    }

    private void drawLabel(DrawContext context, MinecraftClient client, String label, int color) {
        TextRenderer textRenderer = client.textRenderer;
        int screenWidth = context.getScaledWindowWidth();
        int textWidth = textRenderer.getWidth(label);
        context.drawTextWithShadow(textRenderer, Text.literal(label), (screenWidth - textWidth) / 2, 40, color);
    }

    private String arrowForAngle(double relativeAngleDegrees) {
        double angle = (relativeAngleDegrees + 360.0) % 360.0;
        int index = (int) Math.round(angle / 45.0) % 8;
        return ARROWS[index];
    }
}
