/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.config;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

public class ModConfig {

    public String titleOverride = "";
    public String titlePrefix = "";
    public String titlePostfix = "";

    private final Configuration configuration;

    public ModConfig(File configFile) {
        this.configuration = new Configuration(configFile);
        configuration.load();
        syncConfig();
    }

    public void load() {
        if (configuration.hasChanged()) {
            configuration.load();
            syncConfig();
        }
    }

    public void save() {
        if (configuration.hasChanged()) {
            configuration.save();
        }
    }

    private void syncConfig() {
        titleOverride = configuration.get("general", "title_override", "",
            "Override the window title. Use {MOD_VERSION}, {MOD_VERSION_MAJOR}, "
            + "{MOD_VERSION_MINOR}, {MOD_VERSION_PATCH} for mod version placeholders, "
            + "or {PACK_VERSION}, {PACK_VERSION_MAJOR}, {PACK_VERSION_MINOR}, {PACK_VERSION_PATCH} "
            + "for pack version placeholders.").getString();
        titlePrefix = configuration.get("general", "title_prefix", "",
            "Prefix to prepend to the window title.").getString();
        titlePostfix = configuration.get("general", "title_postfix", "",
            "Postfix to append to the window title.").getString();

        if (configuration.hasChanged()) {
            configuration.save();
        }
    }
}
