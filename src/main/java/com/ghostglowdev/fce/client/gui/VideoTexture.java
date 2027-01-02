/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client.gui;

import com.ghostglowdev.fce.FactoriocraftEssentials;

import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.ITickableTextureObject;

import java.io.IOException;
import java.io.InputStream;

/**
 * A {@link DynamicTexture} that plays a video file as an animated background.
 * <p>
 * Spawns an ffmpeg process that decodes the video to raw RGBA frames piped to
 * stdout. A reader thread consumes those frames and converts them to Minecraft's
 * ARGB int[] format. Each tick, the latest frame is uploaded to the OpenGL
 * texture via {@link #func_110550_d()}.
 * <p>
 * Requires ffmpeg to be installed and on the system PATH. If ffmpeg is not found
 * or the video cannot be opened, construction fails silently and the caller
 * should fall back to a static background.
 */
public class VideoTexture extends DynamicTexture implements ITickableTextureObject {

    private final int width;
    private final int height;
    private final int frameSize;
    private final byte[] rgbaBuffer;
    private final int[] argbPixels;
    private final int[] uploadPixels;

    private volatile Process currentProcess;
    private volatile boolean closed = false;

    private volatile boolean frameReady = false;

    private final String videoPath;

    /**
     * Creates a video texture and starts ffmpeg to decode {@code videoPath}.
     *
     * @param width     texture width in pixels
     * @param height    texture height in pixels
     * @param videoPath path to the video file (passed directly to ffmpeg -i)
     */
    public VideoTexture(int width, int height, String videoPath) {
        super(width, height);
        this.width = width;
        this.height = height;
        this.videoPath = videoPath;
        this.frameSize = width * height * 4; // RGBA = 4 bytes per pixel
        this.rgbaBuffer = new byte[frameSize];
        this.argbPixels = new int[width * height];
        this.uploadPixels = new int[width * height];

        Process process = null;
        try {
            ProcessBuilder pb = new ProcessBuilder(
                "ffmpeg",
                "-hide_banner",
                "-loglevel", "error",
                "-i", videoPath,
                "-f", "rawvideo",
                "-pix_fmt", "rgba",
                "-vcodec", "rawvideo",
                "-"
            );
            pb.redirectErrorStream(true);
            process = pb.start();
        } catch (IOException e) {
            FactoriocraftEssentials.LOGGER.error(
                "Failed to start ffmpeg for video background ({})", videoPath, e);
        }

        this.currentProcess = process;

        if (process != null) {
            Thread reader = new Thread(this::readFrames, "FCE-VideoReader");
            reader.setDaemon(true);
            reader.start();
        }
    }

    /**
     * Reader loop: reads raw RGBA frames from ffmpeg stdout, converts to ARGB,
     * and publishes via {@link #setFrame(byte[])}. Loops the video when the
     * stream ends by restarting ffmpeg.
     */
    private void readFrames() {
        while (!closed) {
            Process proc = currentProcess;
            if (proc == null) {
                break;
            }

            try (InputStream is = proc.getInputStream()) {
                while (!closed) {
                    int read;
                    try {
                        read = readFully(is, rgbaBuffer);
                    } catch (IOException e) {
                        if (!closed) {
                            FactoriocraftEssentials.LOGGER.error("Video reader error", e);
                        }
                        break;
                    }

                    if (read < frameSize) {
                        // Stream ended — restart ffmpeg to loop the video
                        break;
                    }

                    setFrame(rgbaBuffer);
                }
            } catch (Exception e) {
                if (!closed) {
                    FactoriocraftEssentials.LOGGER.error("Video reader loop error", e);
                }
            }

            if (closed) {
                break;
            }

            // Restart ffmpeg to loop
            try {
                if (proc != null) {
                    proc.destroy();
                    try {
                        proc.waitFor();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
                Process restarted = new ProcessBuilder(
                    "ffmpeg",
                    "-hide_banner",
                    "-loglevel", "error",
                    "-i", getVideoPath(),
                    "-f", "rawvideo",
                    "-pix_fmt", "rgba",
                    "-vcodec", "rawvideo",
                    "-"
                ).redirectErrorStream(true).start();
                currentProcess = restarted;
            } catch (IOException e) {
                FactoriocraftEssentials.LOGGER.error("Failed to restart ffmpeg for video loop", e);
                break;
            }
        }
    }

    private int readFully(InputStream is, byte[] buf) throws IOException {
        int total = 0;
        while (total < buf.length) {
            int n = is.read(buf, total, buf.length - total);
            if (n < 0) {
                return total;
            }
            total += n;
        }
        return total;
    }

    /**
     * Called by the reader thread to publish a new frame. Blocks until the
     * previous frame has been consumed by {@link #func_110550_d()}.
     */
    public synchronized void setFrame(byte[] frame) {
        while (frameReady && !closed) {
            try {
                wait(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        if (closed) {
            return;
        }
        System.arraycopy(frame, 0, rgbaBuffer, 0, frame.length);
        convertRGBAtoARGB();
        frameReady = true;
        notifyAll();
    }

    /**
     * Converts ffmpeg's RGBA byte layout to Minecraft's ARGB int[] layout.
     */
    private void convertRGBAtoARGB() {
        for (int i = 0; i < width * height; i++) {
            int offset = i * 4;
            int r = rgbaBuffer[offset] & 0xFF;
            int g = rgbaBuffer[offset + 1] & 0xFF;
            int b = rgbaBuffer[offset + 2] & 0xFF;
            int a = rgbaBuffer[offset + 3] & 0xFF;
            argbPixels[i] = (a << 24) | (r << 16) | (g << 8) | b;
        }
    }

    /**
     * ITickable tick — called by TextureManager on the render thread. Uploads
     * the latest decoded frame to the OpenGL texture.
     */
    @Override
    public void func_110550_d() {
        synchronized (this) {
            if (!frameReady) {
                return;
            }
            System.arraycopy(argbPixels, 0, uploadPixels, 0, argbPixels.length);
            frameReady = false;
            notifyAll();
        }

        int[] textureData = func_110565_c(); // getTextureData()
        System.arraycopy(uploadPixels, 0, textureData, 0, uploadPixels.length);
        func_110564_a(); // updateDynamicTexture()
    }

    /**
     * Returns whether a frame is currently ready to be uploaded.
     */
    public boolean isFrameReady() {
        return frameReady;
    }

    @Override
    public void func_174935_a() { // deleteTexture
        close();
    }

    /**
     * Stops the reader thread and kills the ffmpeg process. Call when the
     * texture is no longer needed.
     */
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        Process proc = currentProcess;
        if (proc != null) {
            proc.destroy();
            proc.destroyForcibly();
        }
    }

    // Package-private for testing / restart logic
    String getVideoPath() {
        return videoPath;
    }

    /**
     * Checks whether ffmpeg is installed and on the system PATH.
     * Runs {@code ffmpeg -version} and checks the exit code.
     */
    public static boolean isFfmpegAvailable() {
        try {
            Process pb = new ProcessBuilder("ffmpeg", "-version")
                    .redirectErrorStream(true)
                    .start();
            int exitCode = pb.waitFor();
            return exitCode == 0;
        } catch (Exception e) {
            return false;
        }
    }
}
