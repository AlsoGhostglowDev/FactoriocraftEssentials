/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client.gui;

import com.ghostglowdev.fce.FactoriocraftEssentials;

import java.io.File;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/**
 * Downloads and installs ffmpeg in the background while showing a progress bar.
 * States:
 * <ul>
 *   <li>INSTALLING — downloading + extracting, progress bar shown</li>
 *   <li>DONE — ffmpeg installed; "Go to Main Menu" opens the menu with video</li>
 *   <li>FAILED — error message + "Retry"; "Go to Main Menu" opens the menu
 *       without video (slideshow or dark background)</li>
 * </ul>
 */
public class GuiFfmpegInstallLoading extends GuiScreen {

    private static final int BTN_GOTO_MENU = 7010;
    private static final int BTN_RETRY = 7011;

    private GuiButton btnGoToMenu;
    private GuiButton btnRetry;

    private final FfmpegInstaller installer;

    private volatile boolean installing = true;
    private volatile boolean installed = false;
    private volatile boolean failed = false;
    private volatile Throwable installError = null;

    private String status = "Starting...";
    private int progress = 0;

    public GuiFfmpegInstallLoading() {
        // Game dir is the parent of the config dir: .../.minecraft/config/fce.json
        // -> .minecraft/config -> .minecraft
        File configDir = FactoriocraftEssentials.config.getConfigFile().getParentFile();
        File gameDir = configDir.getParentFile();
        this.installer = new FfmpegInstaller(gameDir);
    }

    @Override
    public void func_73866_w_() { // initGui
        this.field_146292_n.clear(); // buttonList

        int cx = this.field_146294_l / 2; // width / 2
        int x = cx - 100;
        int y = this.field_146295_m / 2 + 50; // height / 2 + 50

        btnGoToMenu = new GuiButton(BTN_GOTO_MENU, x, y, 200, 20, "Go to Main Menu");
        this.field_146292_n.add(btnGoToMenu);

        btnRetry = new GuiButton(BTN_RETRY, x, y + 24, 200, 20, "Retry");
        this.field_146292_n.add(btnRetry);

        // Kick off the install on a background thread
        installing = true;
        Thread t = new Thread(this::runInstall, "FCE-FfmpegInstaller");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void func_73863_a(int mouseX, int mouseY, float partialTicks) { // drawScreen
        func_73734_a(0, 0, this.field_146294_l, this.field_146295_m, 0xFF111111); // drawRect

        int cx = this.field_146294_l / 2;
        int cy = this.field_146295_m / 2 - 60;

        if (failed) {
            drawCentered("ffmpeg Installation Failed", cx, cy - 20, 0xFF5555);
            if (installError != null) {
                drawCentered(installError.getMessage(), cx, cy, 0x808080);
            }
        } else if (installed) {
            drawCentered("ffmpeg Installed", cx, cy - 20, 0x55FF55);
            drawCentered("Click below to open the main menu.", cx, cy, 0x808080);
        } else {
            drawCentered("Installing ffmpeg...", cx, cy - 20, 0xFFFFFF);
            drawCentered(status, cx, cy, 0x808080);

            // Progress bar
            int barWidth = 200;
            int barHeight = 10;
            int barX = cx - barWidth / 2;
            int barY = this.field_146295_m / 2 + 10;
            func_73734_a(barX, barY, barX + barWidth, barY + barHeight, 0xFF333333); // drawRect
            if (progress > 0) {
                int filled = barWidth * progress / 100;
                func_73734_a(barX, barY, barX + filled, barY + barHeight, 0xFF00AA00); // drawRect
            }
            drawCentered(progress + "%", cx, this.field_146295_m / 2 - 5, 0xFFFFFF);
        }

        super.func_73863_a(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void func_146284_a(GuiButton button) { // actionPerformed
        if (button == btnGoToMenu) {
            // Always allowed: on success the menu gets video; on failure it falls
            // back to slideshow/dark background.
            this.field_146297_k.func_147108_a(new GuiCustomMainMenu()); // mc.displayGuiScreen
        } else if (button == btnRetry) {
            if (failed) {
                installing = true;
                failed = false;
                installed = false;
                progress = 0;
                status = "Starting...";
                installError = null;
                Thread t = new Thread(this::runInstall, "FCE-FfmpegInstaller");
                t.setDaemon(true);
                t.start();
            }
        }
    }

    private void runInstall() {
        try {
            boolean ok = installer.install(new FfmpegInstaller.ProgressCallback() {
                @Override
                public void onStatus(String s) {
                    status = s;
                }

                @Override
                public void onProgress(int p, long d, long t) {
                    progress = p;
                }

                @Override
                public void onError(Throwable e) {
                    installError = e;
                }
            });
            if (ok) {
                installed = true;
            } else {
                failed = true;
            }
        } catch (Throwable e) {
            failed = true;
            installError = e;
        }
    }

    private void drawCentered(String text, int cx, int cy, int color) {
        int width = this.field_146289_q.func_78256_a(text); // fontRenderer.getStringWidth
        this.field_146289_q.func_78276_b(text, cx - width / 2, cy, color); // drawString
    }
}
