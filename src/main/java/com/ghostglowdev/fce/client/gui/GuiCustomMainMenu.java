/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client.gui;

import com.ghostglowdev.fce.FactoriocraftEssentials;
import com.ghostglowdev.fce.config.ModConfig;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;

/**
 * Custom main menu screen that fully replaces the vanilla {@link net.minecraft.client.gui.GuiMainMenu}.
 * <p>
 * Modeled after lumien231's Custom Main Menu mod (MIT licensed), but with hardcoded features
 * instead of JSON configuration. Minecraft classes are accessed directly using SRG names
 * (e.g. {@code field_146297_k} for {@code mc}) because they come from an SRG-mapped jar
 * on the compile classpath.
 * <p>
 * Note: SRG names are mapped to obfuscated names at runtime by Forge's FML, so this code
 * works in both development and production environments.
 */
public class GuiCustomMainMenu extends GuiScreen implements GuiYesNoCallback {

    // Custom button IDs (must not clash with any other mod's ids)
    private static final int BTN_FACTORY = 6000;
    private static final int BTN_OPTIONS = 6001;
    private static final int BTN_QUIT = 6002;
    private static final int BTN_QUIT_CONFIRM = 6003;

    private final ModConfig config;
    private final int buttonWidth = 200;
    private final int buttonHeight = 20;

    private GuiButton btnFactory;
    private GuiButton btnOptions;
    private GuiButton btnQuit;

    public GuiCustomMainMenu() {
        this.config = FactoriocraftEssentials.config;
    }

    /*──────────────────────────── initGui ─────────────────────────────────────*/
    // SRG: func_73866_w_()  MCP: initGui()
    @Override
    public void func_73866_w_() {
        this.field_146292_n.clear(); // buttonList

        int cx = this.field_146294_l / 2;   // width / 2
        int cy = this.field_146295_m / 4;   // height / 4
        int x = cx - buttonWidth / 2;
        int y = cy + 48; // start below the top area

        // --- Custom buttons ---
        btnFactory = new GuiButton(BTN_FACTORY, x, y, buttonWidth, buttonHeight, "Factory");
        this.field_146292_n.add(btnFactory);
        btnOptions = new GuiButton(BTN_OPTIONS, x, y + 24, buttonWidth, buttonHeight, "Options");
        this.field_146292_n.add(btnOptions);
        btnQuit = new GuiButton(BTN_QUIT, x, y + 48, buttonWidth, buttonHeight, "Quit to Desktop");
        this.field_146292_n.add(btnQuit);
    }

    /*──────────────────────────── drawScreen ──────────────────────────────────*/
    // SRG: func_73863_a(int, int, float)  MCP: drawScreen(int, int, float)
    @Override
    public void func_73863_a(int mouseX, int mouseY, float partialTicks) {
        // --- Draw custom background (replaces vanilla panorama) ---
        drawCustomBackground();

        // --- Draw custom title ---
        String title = (config != null && config.mainMenuTitle != null && !config.mainMenuTitle.isEmpty())
                ? config.mainMenuTitle
                : "Factoriocraft Essentials";
        int titleWidth = this.field_146289_q.func_78256_a(title); // fontRenderer.getStringWidth
        int titleX = this.field_146294_l / 2 - titleWidth / 2;
        this.field_146289_q.func_78276_b(title, titleX, 25, 0xFFFFFF); // fontRenderer.drawString

        // --- Draw vanilla buttons on top ---
        super.func_73863_a(mouseX, mouseY, partialTicks);
    }

    /*──────────────────────────── actionPerformed ─────────────────────────────*/
    // SRG: func_146284_a(GuiButton)  MCP: actionPerformed(GuiButton)
    @Override
    protected void func_146284_a(GuiButton button) {
        if (button == btnFactory) {
            FactoriocraftEssentials.LOGGER.info("Factory button clicked on custom main menu");
            // TODO: open factory screen / mod config
        } else if (button == btnOptions) {
            FactoriocraftEssentials.LOGGER.info("Options button clicked on custom main menu");
            // TODO: open options screen
        } else if (button == btnQuit) {
            this.field_146297_k.func_147108_a( // mc.displayGuiScreen
                new GuiYesNo(this, "Quit Game",
                    "Are you sure you want to quit Factoriocraft Essentials?",
                    BTN_QUIT_CONFIRM));
        }
    }

    /*──────────────────────────── confirmClicked ──────────────────────────────*/
    // SRG: func_73878_a(boolean, int)  MCP: confirmClicked(boolean, int)
    @Override
    public void func_73878_a(boolean result, int id) {
        if (id == BTN_QUIT_CONFIRM && result) {
            this.field_146297_k.func_71400_g(); // mc.shutdown()
        }
        this.field_146297_k.func_147108_a(this); // mc.displayGuiScreen(this)
    }

    /*──────────────────────────── background ──────────────────────────────────*/
    /**
     * Draws a custom dark background to replace the vanilla menu panorama.
     * Uses Gui.drawRect (SRG: func_73734_a) via inheritance from Gui.
     */
    private void drawCustomBackground() {
        // SRG: func_73734_a(int, int, int, int, int)  MCP: drawRect(int, int, int, int, int)
        func_73734_a(0, 0, this.field_146294_l, this.field_146295_m, 0xFF111111);
    }
}
