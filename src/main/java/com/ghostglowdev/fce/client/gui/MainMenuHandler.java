/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client.gui;

import com.ghostglowdev.fce.FactoriocraftEssentials;
import com.ghostglowdev.fce.client.gui.FfmpegInstaller;
import com.ghostglowdev.fce.config.ModConfig;

import net.minecraft.client.gui.GuiMainMenu;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Replaces the vanilla {@link GuiMainMenu} with our {@link GuiCustomMainMenu}.
 * <p>
 * Hooks {@link GuiOpenEvent} on {@code LOWEST} priority so we intercept the menu
 * before other mods can. When the vanilla main menu is about to open, we call
 * {@code event.setGui(...)} to swap in our custom screen.
 * <p>
 * If a video background is configured but ffmpeg is not available, we show an
 * install prompt first so the user can install ffmpeg before reaching the menu.
 * <p>
 * Gated by {@link ModConfig#mainMenuEnabled}.
 */
public class MainMenuHandler {

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        ModConfig cfg = FactoriocraftEssentials.config;
        if (cfg == null || !cfg.mainMenuEnabled) {
            return;
        }

        if (!(event.getGui() instanceof GuiMainMenu)
                || event.getGui() instanceof GuiCustomMainMenu) {
            return;
        }

        boolean videoConfigured = cfg.mainMenuVideo != null && !cfg.mainMenuVideo.isEmpty();
        boolean ffmpegAvailable = FfmpegInstaller.isAvailable();

        if (videoConfigured && !ffmpegAvailable && !cfg.mainMenuFfmpegPromptSkipped) {
            event.setGui(new GuiFfmpegInstallPrompt());
            FactoriocraftEssentials.LOGGER.info("ffmpeg not available; showing install prompt");
        } else {
            event.setGui(new GuiCustomMainMenu());
            FactoriocraftEssentials.LOGGER.info("Swapped vanilla main menu for custom main menu");
        }
    }
}
