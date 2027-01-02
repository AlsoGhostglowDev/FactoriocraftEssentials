/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client.gui;

import com.ghostglowdev.fce.FactoriocraftEssentials;
import com.ghostglowdev.fce.config.ModConfig;

import net.minecraft.client.gui.GuiMainMenu;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Replaces the vanilla {@link GuiMainMenu} with our {@link GuiCustomMainMenu}.
 * <p>
 * Hooks {@link GuiOpenEvent} on {@code LOWEST} priority so we intercept the menu
 * before other mods can. When the vanilla main menu is about to open, we call
 * {@code event.setGui(new GuiCustomMainMenu())} to swap in our custom screen.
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

        if (event.getGui() instanceof GuiMainMenu && !(event.getGui() instanceof GuiCustomMainMenu)) {
            event.setGui(new GuiCustomMainMenu());
            FactoriocraftEssentials.LOGGER.info("Swapped vanilla main menu for custom main menu");
        }
    }
}
