/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client.gui;

import com.ghostglowdev.fce.FactoriocraftEssentials;

import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Renders a slideshow of background images for the main menu.
 * <p>
 * Loads images from configured file paths as {@link DynamicTexture} instances
 * and cycles through them at a configurable interval. Used as a fallback when
 * ffmpeg is not available for video playback.
 */
public class SlideshowRenderer {

    private final List<DynamicTexture> textures = new ArrayList<>();
    private final List<ResourceLocation> locations = new ArrayList<>();
    private int currentIndex = 0;
    private int tickCounter = 0;
    private final int interval;

    public SlideshowRenderer(int interval) {
        this.interval = interval;
    }

    /**
     * Loads an image file as a texture and adds it to the slideshow.
     * Returns true if the image was loaded successfully.
     */
    public boolean addImage(String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        try {
            File file = new File(path);
            if (!file.exists()) {
                FactoriocraftEssentials.LOGGER.warn("Slideshow image not found: {}", path);
                return false;
            }
            BufferedImage image = ImageIO.read(file);
            if (image == null) {
                FactoriocraftEssentials.LOGGER.warn("Failed to read image: {}", path);
                return false;
            }
            DynamicTexture texture = new DynamicTexture(image);
            ResourceLocation loc = new ResourceLocation("fce", "slideshow_" + textures.size());
            FactoriocraftEssentials.LOGGER.info("Slideshow image loaded: {} ({}x{})",
                    path, image.getWidth(), image.getHeight());
            textures.add(texture);
            locations.add(loc);
            return true;
        } catch (IOException e) {
            FactoriocraftEssentials.LOGGER.error("Failed to load slideshow image: {}", path, e);
            return false;
        }
    }

    /**
     * Registers all loaded textures with the given TextureManager.
     * Must be called from the main thread (render thread).
     */
    public void registerTextures(TextureManager tm) {
        for (int i = 0; i < textures.size(); i++) {
            tm.func_110579_a(locations.get(i), textures.get(i)); // loadTexture
        }
    }

    /**
     * Binds the current slideshow image texture.
     */
    public void bindCurrent(TextureManager tm) {
        if (textures.isEmpty()) {
            return;
        }
        tm.func_110577_a(locations.get(currentIndex)); // bindTexture
    }

    /**
     * Advances the slideshow by one tick. Should be called each drawScreen.
     */
    public void tick() {
        if (textures.isEmpty() || interval <= 0) {
            return;
        }
        tickCounter++;
        if (tickCounter >= interval) {
            tickCounter = 0;
            currentIndex = (currentIndex + 1) % textures.size();
        }
    }

    /**
     * Returns whether the slideshow has any images loaded.
     */
    public boolean hasImages() {
        return !textures.isEmpty();
    }

    /**
     * Cleans up all textures.
     */
    public void cleanup() {
        for (DynamicTexture texture : textures) {
            texture.func_174935_a(); // deleteTexture
        }
        textures.clear();
        locations.clear();
        currentIndex = 0;
        tickCounter = 0;
    }
}
