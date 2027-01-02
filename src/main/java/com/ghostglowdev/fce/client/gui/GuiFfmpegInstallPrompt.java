/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client.gui;

import com.ghostglowdev.fce.FactoriocraftEssentials;
import com.ghostglowdev.fce.config.ModConfig;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/**
 * Prompts the user to install ffmpeg when a video background is configured but
 * ffmpeg is not available. Clicking "Install" opens the loading/install screen;
 * clicking "Skip" proceeds to the custom main menu without video (slideshow or
 * dark background).
 * <p>
 * Includes a "Don't show this again: YES/NO" toggle. When set to YES and the
 * user clicks Skip, the preference is saved to the config so the prompt is
 * bypassed in the future (the menu opens without video).
 */
public class GuiFfmpegInstallPrompt extends GuiScreen {

    private static final int BTN_INSTALL = 7000;
    private static final int BTN_SKIP = 7001;
    private static final int BTN_TOGGLE_DONT_SHOW = 7002;

    private GuiButton btnInstall;
    private GuiButton btnSkip;
    private GuiButton btnToggleDontShow;

    private boolean dontShowAgain = false;

    private int cx;
    private int btnX;
    private int btnY;
    private int toggleX;
    private int toggleY;

    @Override
    public void func_73866_w_() { // initGui
        this.field_146292_n.clear(); // buttonList

        cx = this.field_146294_l / 2; // width / 2
        btnX = cx - 100;
        btnY = this.field_146295_m / 2 + 20; // height / 2 + 20
        toggleX = btnX;
        toggleY = btnY + 48;

        btnInstall = new GuiButton(BTN_INSTALL, btnX, btnY, 200, 20, "Install FFmpeg");
        this.field_146292_n.add(btnInstall);
        btnSkip = new GuiButton(BTN_SKIP, btnX, btnY + 24, 200, 20, "Skip");
        this.field_146292_n.add(btnSkip);

        // Don't show again toggle (small button on the skip line)
        String toggleText = dontShowAgain ? "YES" : "NO";
        btnToggleDontShow = new GuiButton(BTN_TOGGLE_DONT_SHOW, toggleX, toggleY, 200, 20, "Don't show this again: " + toggleText);
        this.field_146292_n.add(btnToggleDontShow);
    }

    @Override
    public void func_73863_a(int mouseX, int mouseY, float partialTicks) { // drawScreen
        // Dark background
        func_73734_a(0, 0, this.field_146294_l, this.field_146295_m, 0xFF111111); // drawRect

        int cy = this.field_146295_m / 2 - 40;

        drawCentered("FFmpeg Not Found", cx, cy, 0xFFFFFF);
        drawCentered("Factoriocraft Essentials needs FFmpeg to play videos",
                cx, cy + 20, 0x808080);
        drawCentered("Would you like to install it automatically?",
                cx, cy + 32, 0x808080);

        // Don't show again label next to the toggle button
        // drawCentered("Don't show this again:", toggleX - 75, toggleY + 2, 0x808080);

        super.func_73863_a(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void func_146284_a(GuiButton button) { // actionPerformed
        if (button == btnInstall) {
            this.field_146297_k.func_147108_a(new GuiFfmpegInstallLoading()); // mc.displayGuiScreen
        } else if (button == btnSkip) {
            // Save the "don't show again" preference if toggled to YES
            ModConfig cfg = FactoriocraftEssentials.config;
            if (cfg != null) {
                cfg.mainMenuFfmpegPromptSkipped = dontShowAgain;
            }
            this.field_146297_k.func_147108_a(new GuiCustomMainMenu());
        } else if (button == btnToggleDontShow) {
            dontShowAgain = !dontShowAgain;
            // Recreate the toggle button with updated text (SRG field not accessible)
            this.field_146292_n.remove(btnToggleDontShow);
            String toggleText = dontShowAgain ? "YES" : "NO";
            btnToggleDontShow = new GuiButton(BTN_TOGGLE_DONT_SHOW, toggleX, toggleY, 200, 20, "Don't show this again: " + toggleText);
            this.field_146292_n.add(btnToggleDontShow);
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
