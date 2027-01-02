/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client.gui;

import com.ghostglowdev.fce.FactoriocraftEssentials;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/**
 * Prompts the user to install ffmpeg when a video background is configured but
 * ffmpeg is not available. Clicking "Install" opens the loading/install screen;
 * clicking "Skip" proceeds to the custom main menu without video (slideshow or
 * dark background).
 */
public class GuiFfmpegInstallPrompt extends GuiScreen {

    private static final int BTN_INSTALL = 7000;
    private static final int BTN_SKIP = 7001;

    private GuiButton btnInstall;
    private GuiButton btnSkip;

    @Override
    public void func_73866_w_() { // initGui
        this.field_146292_n.clear(); // buttonList

        int cx = this.field_146294_l / 2; // width / 2
        int x = cx - 100;
        int y = this.field_146295_m / 2 + 20; // height / 2 + 20

        btnInstall = new GuiButton(BTN_INSTALL, x, y, 200, 20, "Install ffmpeg");
        this.field_146292_n.add(btnInstall);
        btnSkip = new GuiButton(BTN_SKIP, x, y + 24, 200, 20, "Skip (no video background)");
        this.field_146292_n.add(btnSkip);
    }

    @Override
    public void func_73863_a(int mouseX, int mouseY, float partialTicks) { // drawScreen
        // Dark background
        func_73734_a(0, 0, this.field_146294_l, this.field_146295_m, 0xFF111111); // drawRect

        int cx = this.field_146294_l / 2;
        int cy = this.field_146295_m / 2 - 40;

        drawCentered("ffmpeg Not Found", cx, cy, 0xFFFFFF);
        drawCentered("Factoriocraft Essentials needs ffmpeg to play video backgrounds.",
                cx, cy + 20, 0x808080);
        drawCentered("Would you like to install it automatically?",
                cx, cy + 38, 0x808080);

        super.func_73863_a(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void func_146284_a(GuiButton button) { // actionPerformed
        if (button == btnInstall) {
            this.field_146297_k.func_147108_a(new GuiFfmpegInstallLoading()); // mc.displayGuiScreen
        } else if (button == btnSkip) {
            this.field_146297_k.func_147108_a(new GuiCustomMainMenu());
        }
    }

    /**
     * Draws a centered string using the default font renderer.
     */
    private void drawCentered(String text, int cx, int cy, int color) {
        int width = this.field_146289_q.func_78256_a(text); // fontRenderer.getStringWidth
        this.field_146289_q.func_78276_b(text, cx - width / 2, cy, color); // drawString
    }
}
