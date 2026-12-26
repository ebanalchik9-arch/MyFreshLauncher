package ru.myclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public class MyClientMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HudRenderCallback.EVENT.register(this::renderHud);
    }

    private void renderHud(GuiGraphics ctx, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        Font tr = mc.font;
        String t1 = "§b§lMyFreshClient §71.21.11";
        String t2 = "§fFPS: §a" + mc.getFps() + " §8| §fXYZ: §e" + (int)mc.player.getX() + " / " + (int)mc.player.getY() + " / " + (int)mc.player.getZ();
        ctx.fill(6, 6, 6 + Math.max(tr.width(t1), tr.width(t2)) + 10, 32, 0x70000000);
        ctx.drawString(tr, t1, 11, 10, 0xFFFFFF, true);
        ctx.drawString(tr, t2, 11, 21, 0xFFFFFF, true);
    }
}