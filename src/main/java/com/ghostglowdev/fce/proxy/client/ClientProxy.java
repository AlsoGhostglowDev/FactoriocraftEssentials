/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.proxy.client;

import com.ghostglowdev.fce.FactoriocraftEssentials;
import com.ghostglowdev.fce.client.KeybindHandler;
import com.ghostglowdev.fce.client.gui.MainMenuHandler;
import com.ghostglowdev.fce.config.ModConfig;
import com.ghostglowdev.fce.proxy.CommonProxy;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        applyTitle();
        KeybindHandler.init();
        MinecraftForge.EVENT_BUS.register(new MainMenuHandler());
        FactoriocraftEssentials.LOGGER.info("Registered custom main menu handler");
    }

    /**
     * Builds and applies the Minecraft window title based on config.
     * Uses reflection to avoid compile-time dependency on net.minecraft classes.
     */
    public static void applyTitle() {
        ModConfig cfg = FactoriocraftEssentials.config;
        if (cfg == null) {
            return;
        }

        String override = cfg.titleOverride;
        String prefix = cfg.titlePrefix;
        String postfix = cfg.titlePostfix;

        // Replace version placeholders in the override
        if (override != null && !override.isEmpty()) {
            override = override.replace("{MOD_VERSION}", FactoriocraftEssentials.MOD_VERSION)
                .replace("{MOD_VERSION_MAJOR}", getVersionPart(FactoriocraftEssentials.MOD_VERSION, 0))
                .replace("{MOD_VERSION_MINOR}", getVersionPart(FactoriocraftEssentials.MOD_VERSION, 1))
                .replace("{MOD_VERSION_PATCH}", getVersionPart(FactoriocraftEssentials.MOD_VERSION, 2))
                .replace("{PACK_VERSION}", FactoriocraftEssentials.PACK_VERSION)
                .replace("{PACK_VERSION_MAJOR}", getVersionPart(FactoriocraftEssentials.PACK_VERSION, 0))
                .replace("{PACK_VERSION_MINOR}", getVersionPart(FactoriocraftEssentials.PACK_VERSION, 1))
                .replace("{PACK_VERSION_PATCH}", getVersionPart(FactoriocraftEssentials.PACK_VERSION, 2));
        }

        StringBuilder sb = new StringBuilder();
        if (prefix != null && !prefix.isEmpty()) {
            sb.append(prefix).append(" ");
        }
        sb.append(override != null && !override.isEmpty() ? override
            : "Factoriocraft v" + FactoriocraftEssentials.PACK_VERSION);
        if (postfix != null && !postfix.isEmpty()) {
            sb.append(" ").append(postfix);
        }

        String title = sb.toString();

        try {
            Class<?> displayClass = Class.forName("org.lwjgl.opengl.Display");
            displayClass.getMethod("setTitle", String.class).invoke(null, title);
            FactoriocraftEssentials.LOGGER.info("Window title set to: {}", title);
        } catch (Exception e) {
            FactoriocraftEssentials.LOGGER.error("Failed to set window title", e);
        }
    }

    /**
     * Extracts a numeric version component from a version string.
     * index 0 = major, 1 = minor, 2 = patch.
     * Handles versions like "0.0.1-master.4.local" -> major=0, minor=0, patch=1.
     */
    private static String getVersionPart(String version, int index) {
        String[] parts = version.split("\\.");
        if (parts.length > index) {
            return parts[index].replaceAll("[^0-9].*", "");
        }
        return "0";
    }
}
