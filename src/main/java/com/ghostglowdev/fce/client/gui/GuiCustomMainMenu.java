/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client.gui;

import com.ghostglowdev.fce.FactoriocraftEssentials;
import com.ghostglowdev.fce.config.ModConfig;

import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;

/**
 * Custom main menu screen that fully replaces the vanilla {@link net.minecraft.client.gui.GuiMainMenu}.
 * <p>
 * Modeled after lumien231's Custom Main Menu mod (MIT licensed), but with hardcoded features
 * instead of JSON configuration. Minecraft classes are accessed directly using SRG names
 * (e.g. {@code field_146297_k} for {@code mc}) because they come from an SRG-mapped jar
 * on the compile classpath.
 * <p>
 * Background selection logic:
 * <ul>
 *   <li>If ffmpeg is installed AND {@link ModConfig#mainMenuVideo} is set → play video via {@link VideoTexture}</li>
 *   <li>Else if slideshow images are configured → cycle through images via {@link SlideshowRenderer}</li>
 *   <li>Else → dark solid background ({@code 0xFF111111})</li>
 * </ul>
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

    // Background
    private VideoTexture videoTexture;
    private ResourceLocation videoLoc;
    private SlideshowRenderer slideshow;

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

        // --- Background: video or slideshow or dark ---
        initBackground();
    }

    /**
     * Decides which background to use: video (if ffmpeg available + video path set),
     * slideshow (if images configured), or dark solid (fallback).
     */
    private void initBackground() {
        ModConfig cfg = FactoriocraftEssentials.config;
        if (cfg == null) {
            return;
        }

        boolean ffmpegAvailable = VideoTexture.isFfmpegAvailable();
        boolean videoConfigured = cfg.mainMenuVideo != null && !cfg.mainMenuVideo.isEmpty();

        if (ffmpegAvailable && videoConfigured) {
            try {
                videoTexture = new VideoTexture(this.field_146294_l, this.field_146295_m,
                        cfg.mainMenuVideo);
                videoLoc = new ResourceLocation("fce", "main_menu_video");
                TextureManager tm = this.field_146297_k.func_110434_K(); // mc.getTextureManager()
                tm.func_110580_a(videoLoc, videoTexture); // loadTickableTexture
                FactoriocraftEssentials.LOGGER.info("Video background enabled: {}",
                        cfg.mainMenuVideo);
            } catch (Exception e) {
                FactoriocraftEssentials.LOGGER.error("Failed to initialize video background", e);
                videoTexture = null;
                videoLoc = null;
                initSlideshow(); // fallback to slideshow
            }
        } else {
            initSlideshow();
        }
    }

    /**
     * Initializes the slideshow background from config.
     */
    private void initSlideshow() {
        ModConfig cfg = FactoriocraftEssentials.config;
        if (cfg == null) {
            return;
        }

        List<String> images = cfg.mainMenuSlideshowImages;
        if (images == null || images.isEmpty()) {
            return; // no slideshow configured → dark background
        }

        slideshow = new SlideshowRenderer(cfg.mainMenuSlideshowInterval);
        for (String path : images) {
            String trimmed = path.trim();
            if (!trimmed.isEmpty()) {
                slideshow.addImage(trimmed);
            }
        }

        if (slideshow.hasImages()) {
            TextureManager tm = this.field_146297_k.func_110434_K(); // mc.getTextureManager()
            slideshow.registerTextures(tm);
            FactoriocraftEssentials.LOGGER.info("Slideshow background enabled with {} image(s)",
                    slideshow.hasImages() ? "configured" : "0");
        } else {
            slideshow = null;
        }
    }

    /*──────────────────────────── drawScreen ──────────────────────────────────*/
    // SRG: func_73863_a(int, int, float)  MCP: drawScreen(int, int, float)
    @Override
    public void func_73863_a(int mouseX, int mouseY, float partialTicks) {
        // --- Background ---
        if (videoTexture != null && videoLoc != null) {
            drawVideoBackground();
        } else if (slideshow != null && slideshow.hasImages()) {
            drawSlideshowBackground();
        } else {
            drawCustomBackground();
        }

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

    /*──────────────────────────── screen closed ───────────────────────────────*/
    // SRG: func_146269_k()  MCP: onGuiClosed()
    @Override
    public void func_146269_k() {
        if (videoTexture != null) {
            videoTexture.close();
            videoTexture = null;
        }
        if (slideshow != null) {
            slideshow.cleanup();
            slideshow = null;
        }
        super.func_146269_k();
    }

    /*──────────────────────────── video background ────────────────────────────*/
    /**
     * Binds the video texture and draws a full-screen textured quad.
     */
    private void drawVideoBackground() {
        TextureManager tm = this.field_146297_k.func_110434_K(); // mc.getTextureManager()
        tm.func_110577_a(videoLoc); // bindTexture

        Tessellator tessellator = Tessellator.func_178181_a(); // getInstance()
        BufferBuilder buffer = tessellator.func_178180_c(); // getBuffer()
        int w = this.field_146294_l;
        int h = this.field_146295_m;

        // SRG: func_181668_a(int, VertexFormat)  MCP: begin(int, VertexFormat)
        buffer.func_181668_a(7, DefaultVertexFormats.field_181704_d); // GL_QUADS, POSITION_TEX_COLOR

        buffer.func_178987_a(0, h, 0);   // pos(x, y, z)
        buffer.func_187315_a(0, 1);      // tex(u, v)
        buffer.func_178962_a(255, 255, 255, 255); // color(r, g, b, a)
        buffer.func_181675_d();          // endVertex()

        buffer.func_178987_a(0, 0, 0);
        buffer.func_187315_a(0, 0);
        buffer.func_178962_a(255, 255, 255, 255);
        buffer.func_181675_d();

        buffer.func_178987_a(w, 0, 0);
        buffer.func_187315_a(1, 0);
        buffer.func_178962_a(255, 255, 255, 255);
        buffer.func_181675_d();

        buffer.func_178987_a(w, h, 0);
        buffer.func_187315_a(1, 1);
        buffer.func_178962_a(255, 255, 255, 255);
        buffer.func_181675_d();

        tessellator.func_78381_a(); // draw()
    }

    /*──────────────────────────── slideshow background ────────────────────────*/
    /**
     * Advances the slideshow tick, binds the current image, and draws it.
     */
    private void drawSlideshowBackground() {
        slideshow.tick();
        TextureManager tm = this.field_146297_k.func_110434_K(); // mc.getTextureManager()
        slideshow.bindCurrent(tm);

        Tessellator tessellator = Tessellator.func_178181_a();
        BufferBuilder buffer = tessellator.func_178180_c();
        int w = this.field_146294_l;
        int h = this.field_146295_m;

        buffer.func_181668_a(7, DefaultVertexFormats.field_181704_d);

        buffer.func_178987_a(0, h, 0);
        buffer.func_187315_a(0, 1);
        buffer.func_178962_a(255, 255, 255, 255);
        buffer.func_181675_d();

        buffer.func_178987_a(0, 0, 0);
        buffer.func_187315_a(0, 0);
        buffer.func_178962_a(255, 255, 255, 255);
        buffer.func_181675_d();

        buffer.func_178987_a(w, 0, 0);
        buffer.func_187315_a(1, 0);
        buffer.func_178962_a(255, 255, 255, 255);
        buffer.func_181675_d();

        buffer.func_178987_a(w, h, 0);
        buffer.func_187315_a(1, 1);
        buffer.func_178962_a(255, 255, 255, 255);
        buffer.func_181675_d();

        tessellator.func_78381_a();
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
