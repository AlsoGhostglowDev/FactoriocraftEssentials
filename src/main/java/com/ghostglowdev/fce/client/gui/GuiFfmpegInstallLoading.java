/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client.gui;

import com.ghostglowdev.fce.FactoriocraftEssentials;

import java.io.File;
import java.text.NumberFormat;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/**
 * Downloads and installs ffmpeg in the background while showing a progress bar,
 * download speed, and ETA.
 * <p>
 * States:
 * <ul>
 *   <li>INSTALLING — downloading + extracting; button shows "Cancel"</li>
 *   <li>DONE — ffmpeg installed; button shows "Go to Main Menu"</li>
 *   <li>FAILED — error message; button shows "Go to Main Menu" (menu opens
 *       without video, falls back to slideshow/dark background)</li>
 * </ul>
 * A single button slot is reused across all states — the button is replaced
 * with a new one (renamed) when the state changes, rather than adding separate
 * Cancel/Retry buttons.
 */
public class GuiFfmpegInstallLoading extends GuiScreen {

    private static final int BTN_ACTION = 7010;

    private GuiButton btnAction;

    private final FfmpegInstaller installer;

    private volatile boolean installing = true;
    private volatile boolean installed = false;
    private volatile boolean failed = false;
    private volatile String installError = null;

    private String status = "Starting...";
    private int progress = 0;
    private long totalBytes = 0;
    private long downloadedBytes = 0;
    private long downloadStartTime = 0;

    private static final NumberFormat PERCENT = NumberFormat.getPercentInstance();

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
        addActionButton();
    }

    private boolean lastStateWasCancel = true;

    /**
     * Adds (or replaces) the action button with text matching the current state.
     */
    private void addActionButton() {
        // Remove any existing action button first
        if (btnAction != null) {
            this.field_146292_n.remove(btnAction);
        }

        int cx = this.field_146294_l / 2; // width / 2
        int x = cx - 100;
        int y = this.field_146295_m / 2 + 50; // height / 2 + 50

        String text = (installing && !installed && !failed) ? "Cancel" : "Go to Main Menu";
        btnAction = new GuiButton(BTN_ACTION, x, y, 200, 20, text);
        this.field_146292_n.add(btnAction);
    }

    @Override
    public void func_73876_c() { // updateScreen
        super.func_73876_c();
        // Refresh button text when state transitions from installing to done/failed
        boolean shouldBeCancel = installing && !installed && !failed;
        if (shouldBeCancel != lastStateWasCancel) {
            lastStateWasCancel = shouldBeCancel;
            addActionButton();
        }
    }

    @Override
    public void func_73863_a(int mouseX, int mouseY, float partialTicks) { // drawScreen
        func_73734_a(0, 0, this.field_146294_l, this.field_146295_m, 0xFF111111); // drawRect

        int cx = this.field_146294_l / 2;
        int cy = this.field_146295_m / 2 - 60;

        if (failed) {
            drawCentered("ffmpeg Installation Failed", cx, cy - 20, 0xFF5555);
            if (installError != null) {
                drawCentered(installError, cx, cy, 0x808080);
            }
            drawCentered("Click below to open the main menu without video.", cx, cy + 20, 0x808080);
        } else if (installed) {
            drawCentered("ffmpeg Installed", cx, cy - 20, 0x55FF55);
            drawCentered("Click below to open the main menu.", cx, cy, 0x808080);
        } else {
            drawCentered("Installing ffmpeg...", cx, cy - 20, 0xFFFFFF);
            drawCentered(status, cx, cy, 0x808080);

            // Total size line
            if (totalBytes > 0) {
                double mb = totalBytes / (1024.0 * 1024.0);
                drawCentered(String.format("~%.1f MB", mb), cx, cy + 20, 0x808080);
            }

            // Speed + ETA line
            if (downloadedBytes > 0 && downloadStartTime > 0) {
                long elapsed = System.currentTimeMillis() - downloadStartTime;
                if (elapsed > 0) {
                    double bytesPerSec = (downloadedBytes * 1000.0) / elapsed;
                    double mbPerSec = bytesPerSec / (1024.0 * 1024.0);
                    StringBuilder line = new StringBuilder();
                    line.append(String.format("%.1f MB/s", mbPerSec));
                    if (totalBytes > 0 && bytesPerSec > 0) {
                        long etaSeconds = (totalBytes - downloadedBytes) / (long) bytesPerSec;
                        line.append("  •  ~").append(etaSeconds).append(" s remaining");
                    }
                    drawCentered(line.toString(), cx, cy + 38, 0x808080);
                }
            }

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
            drawCentered(PERCENT.format(progress / 100.0), cx, this.field_146295_m / 2 - 5, 0xFFFFFF);
        }

        super.func_73863_a(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void func_146284_a(GuiButton button) { // actionPerformed
        if (button == btnAction) {
            if (installing && !installed && !failed) {
                // Cancel — immediately transition state so the button text
                // changes to "Go to Main Menu" without waiting for the
                // background download thread to notice the disconnect.
                installer.cancel();
                installing = false;
                failed = true;
                installError = "Cancelled";
                addActionButton();
            } else {
                // Go to main menu (with video if installed, without if failed)
                this.field_146297_k.func_147108_a(new GuiCustomMainMenu()); // mc.displayGuiScreen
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
                    downloadedBytes = d;
                    totalBytes = t;
                    if (downloadStartTime == 0 && d > 0) {
                        downloadStartTime = System.currentTimeMillis();
                    }
                }

                @Override
                public void onError(Throwable e) {
                    installError = e != null ? e.getMessage() : "Unknown error";
                }
            });
            if (ok) {
                installed = true;
            } else if (installer.isCancelled()) {
                failed = true;
                installError = "Cancelled";
            } else {
                failed = true;
            }
        } catch (Throwable e) {
            failed = true;
            installError = e.getMessage() != null ? e.getMessage() : e.toString();
        } finally {
            installing = false;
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
