/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.ghostglowdev.fce.FactoriocraftEssentials;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class ModConfig {

    public String titleOverride = "Factoriocraft v{PACK_VERSION}";
    public String titlePrefix = "";
    public String titlePostfix = "";

    public boolean mainMenuEnabled = true;
    public String mainMenuTitle = "Factoriocraft Essentials";
    public String mainMenuVideo = ""; // path to video file for main menu background (ffmpeg required)
    public List<String> mainMenuSlideshowImages = new ArrayList<>(); // image paths for slideshow fallback
    public int mainMenuSlideshowInterval = 100; // ticks between slideshow image changes
    public boolean mainMenuFfmpegPromptSkipped = false; // don't show ffmpeg install prompt again

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final File configFile;

    public ModConfig(File configFile) {
        this.configFile = configFile;
        load();
    }

    /**
     * Returns the config file on disk (typically {@code .minecraft/config/fce.json}).
     */
    public File getConfigFile() {
        return configFile;
    }

    public void load() {
        if (!configFile.exists()) {
            save(); // write defaults
            return;
        }

        try {
            String raw = Files.readString(configFile.toPath());
            String cleaned = stripComments(raw);
            JsonObject obj = JsonParser.parseString(cleaned).getAsJsonObject();
            titleOverride = getString(obj, "title_override", "");
            titlePrefix = getString(obj, "title_prefix", "");
            titlePostfix = getString(obj, "title_postfix", "");
            mainMenuEnabled = getBoolean(obj, "main_menu_enabled", true);
            mainMenuTitle = getString(obj, "main_menu_title", "Factoriocraft Essentials");
            mainMenuVideo = getString(obj, "main_menu_video", "");
            mainMenuSlideshowImages = getStringArray(obj, "main_menu_slideshow_images");
            mainMenuSlideshowInterval = getInt(obj, "main_menu_slideshow_interval", 100);
            mainMenuFfmpegPromptSkipped = getBoolean(obj, "main_menu_ffmpeg_prompt_skipped", false);
        } catch (Exception e) {
            FactoriocraftEssentials.LOGGER.error("Failed to load config, using defaults", e);
            save();
        }
    }

    public void save() {
        try {
            configFile.getParentFile().mkdirs();
            JsonObject obj = new JsonObject();
            obj.addProperty("title_override", titleOverride);
            obj.addProperty("title_prefix", titlePrefix);
            obj.addProperty("title_postfix", titlePostfix);
            obj.addProperty("main_menu_enabled", mainMenuEnabled);
            obj.addProperty("main_menu_title", mainMenuTitle);
            obj.addProperty("main_menu_video", mainMenuVideo);
            if (mainMenuSlideshowImages != null) {
                JsonArray arr = new JsonArray();
                for (String img : mainMenuSlideshowImages) {
                    arr.add(img);
                }
                obj.add("main_menu_slideshow_images", arr);
            }
            obj.addProperty("main_menu_slideshow_interval", mainMenuSlideshowInterval);
            obj.addProperty("main_menu_ffmpeg_prompt_skipped", mainMenuFfmpegPromptSkipped);
            try (FileWriter writer = new FileWriter(configFile)) {
                writer.write(buildConfigHeader());
                GSON.toJson(obj, writer);
            }
        } catch (IOException e) {
            FactoriocraftEssentials.LOGGER.error("Failed to save config", e);
        }
    }

    /**
     * Builds a comment header prepended to the saved config file. The header
     * documents each option and is stripped on load by {@link #stripComments},
     * so the file remains valid JSON once comments are removed.
     */
    private static String buildConfigHeader() {
        StringBuilder sb = new StringBuilder();
        sb.append("// Factoriocraft Essentials configuration\n");
        sb.append("//\n");
        sb.append("// Title formatting:\n");
        sb.append("//   {PACK_VERSION} is replaced with the mod version at runtime. (refers to the current Factoriocraft version)\n");
        sb.append("//   {MOD_VERSION} is replaced with the mod version at runtime. (refers to the current FCE version)\n");
        sb.append("//   MAJOR, MINOR and PATCH counterparts are also available. (e.g. {MOD_VERSION_MAJOR})\n");
        sb.append("//   - title_override   - full custom title (overrides prefix/title/postfix when set)\n");
        sb.append("//   - title_prefix     - text shown before the main title\n");
        sb.append("//   - title_postfix    - text shown after the main title\n");
        sb.append("//\n");
        sb.append("// Main menu:\n");
        sb.append("//   - main_menu_enabled - set to false to keep the vanilla Minecraft main menu\n");
        sb.append("//   - main_menu_title   - title displayed on the custom main menu\n");
        sb.append("//\n");
        sb.append("// Background:\n");
        sb.append("//   - main_menu_video   - path to a video file played as the background.\n");
        sb.append("//                        Requires ffmpeg. If ffmpeg is not installed or the\n");
        sb.append("//                        path is empty, the slideshow is used instead.\n");
        sb.append("//\n");
        sb.append("// Slideshow fallback (shown when video is unavailable):\n");
        sb.append("//   - main_menu_slideshow_images - list of image paths, cycled in order:\n");
        sb.append("//       \"assets/fce/textures/menu/slide1.png\"\n");
        sb.append("//       \"assets/fce/textures/menu/slide2.png\"\n");
        sb.append("//   - main_menu_slideshow_interval - the interval in ticks between image changes (20 ticks = 1s)\n");
        sb.append("//\n");
        return sb.toString();
    }

    private static String getString(JsonObject obj, String key, String defaultValue) {
        if (obj.has(key) && obj.get(key).isJsonPrimitive()) {
            return obj.get(key).getAsString();
        }
        return defaultValue;
    }

    private static boolean getBoolean(JsonObject obj, String key, boolean defaultValue) {
        if (obj.has(key) && obj.get(key).isJsonPrimitive()) {
            return obj.get(key).getAsBoolean();
        }
        return defaultValue;
    }

    private static int getInt(JsonObject obj, String key, int defaultValue) {
        if (obj.has(key) && obj.get(key).isJsonPrimitive()) {
            return obj.get(key).getAsInt();
        }
        return defaultValue;
    }

    private static List<String> getStringArray(JsonObject obj, String key) {
        List<String> result = new ArrayList<>();
        if (obj.has(key) && obj.get(key).isJsonArray()) {
            for (JsonElement el : obj.get(key).getAsJsonArray()) {
                if (el.isJsonPrimitive()) {
                    result.add(el.getAsString());
                }
            }
        }
        return result;
    }

    /**
     * Strips JSON comments ({@code //} line comments and {@code /* ...}
     * block comments) from a JSON string while respecting string literals,
     * so that comments inside quoted values are left untouched.
     *
     * @param json the raw JSON text, possibly containing comments
     * @return the JSON text with all comments removed
     */
    private static String stripComments(String json) {
        StringBuilder out = new StringBuilder(json.length());
        int i = 0;
        int n = json.length();
        boolean inString = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        while (i < n) {
            char c = json.charAt(i);

            if (inLineComment) {
                if (c == '\n' || c == '\r') {
                    inLineComment = false;
                    out.append(c); // keep line breaks for line numbering
                }
                i++;
                continue;
            }

            if (inBlockComment) {
                if (c == '*' && i + 1 < n && json.charAt(i + 1) == '/') {
                    inBlockComment = false;
                    i += 2;
                    continue;
                }
                i++;
                continue;
            }

            if (inString) {
                out.append(c);
                if (c == '\\' && i + 1 < n) {
                    out.append(json.charAt(i + 1));
                    i += 2;
                    continue;
                }
                if (c == '"') {
                    inString = false;
                }
                i++;
                continue;
            }

            // Normal state
            if (c == '"') {
                inString = true;
                out.append(c);
                i++;
                continue;
            }

            if (c == '/' && i + 1 < n && json.charAt(i + 1) == '/') {
                inLineComment = true;
                i += 2;
                continue;
            }

            if (c == '/' && i + 1 < n && json.charAt(i + 1) == '*') {
                inBlockComment = true;
                i += 2;
                continue;
            }

            out.append(c);
            i++;
        }

        return out.toString();
    }
}
