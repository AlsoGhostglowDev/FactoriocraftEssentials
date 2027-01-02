/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client.gui;

import com.ghostglowdev.fce.FactoriocraftEssentials;

import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Installs a portable ffmpeg binary into the Minecraft game directory so that
 * {@link VideoTexture} can play video backgrounds without requiring ffmpeg on
 * the system PATH.
 * <p>
 * Downloads the official gyan.dev ffmpeg-release-essentials.7z (Windows,
 * static build, ~35 MB), extracts {@code bin/ffmpeg.exe} into
 * {@code <game dir>/libs/ffmpeg/ffmpeg.exe}, and reports progress via a
 * callback. All I/O runs on a caller-supplied background thread; this class
 * performs no threading itself.
 * <p>
 * Installation can be cancelled by calling {@link #cancel()}, which sets the
 * {@link #cancelled} flag and disconnects the active HTTP connection so a blocked
 * socket read returns immediately. The download and extraction loops check this
 * flag and stop early.
 */
public class FfmpegInstaller {

    // Public static build from gyan.dev. Contains ffmpeg.exe + ffprobe.exe in bin/.
    private static final String FFMPEG_DOWNLOAD_URL =
        "https://www.gyan.dev/ffmpeg/builds/ffmpeg-release-essentials.7z";

    private static final int DOWNLOAD_BUFFER_SIZE = 8192;

    private final File ffmpegDir;
    private final File ffmpegExe;

    private volatile boolean cancelled = false;
    private volatile HttpURLConnection currentConnection;

    public FfmpegInstaller(File gameDir) {
        this.ffmpegDir = new File(gameDir, "libs/ffmpeg");
        this.ffmpegExe = new File(ffmpegDir, "ffmpeg.exe");
    }

    /**
     * Cancels any in-progress installation. Closes the active HTTP connection so
     * a blocked socket read returns immediately, then the download/extraction loops
     * check the cancelled flag and stop.
     */
    public void cancel() {
        this.cancelled = true;
        HttpURLConnection conn = currentConnection;
        if (conn != null) {
            try {
                conn.disconnect();
            } catch (Exception ignored) {
                // best effort
            }
        }
    }

    /**
     * Returns true if a cancellation has been requested.
     */
    public boolean isCancelled() {
        return cancelled;
    }

    /**
     * Returns true if ffmpeg.exe has already been installed to the game dir.
     */
    public boolean isInstalled() {
        return ffmpegExe.exists();
    }

    /**
     * Returns the installed ffmpeg executable, or null if not installed.
     */
    public File getFfmpegPath() {
        return isInstalled() ? ffmpegExe : null;
    }

    /**
     * Returns true if ffmpeg is available either on the system PATH or already
     * installed to the game directory.
     */
    public static boolean isAvailable() {
        // Check system PATH first (covers manual installs)
        try {
            Process pb = new ProcessBuilder("ffmpeg", "-version")
                    .redirectErrorStream(true)
                    .start();
            if (pb.waitFor() == 0) {
                return true;
            }
        } catch (Exception ignored) {
            // fall through to game-dir check
        }
        // Check our install location
        File gameDir = getGameDir();
        return gameDir != null && new File(gameDir, "libs/ffmpeg/ffmpeg.exe").exists();
    }

    /**
     * Derives the Minecraft game directory from the config file location
     * ({@code .minecraft/config/fce.json} -> {@code .minecraft/}).
     */
    public static File getGameDir() {
        if (FactoriocraftEssentials.config == null
                || FactoriocraftEssentials.config.getConfigFile() == null) {
            return null;
        }
        File configDir = FactoriocraftEssentials.config.getConfigFile().getParentFile();
        if (configDir == null) {
            return null;
        }
        return configDir.getParentFile();
    }

    /**
     * Returns the command to invoke ffmpeg: the absolute path to the installed
     * ffmpeg.exe if available, otherwise the bare "ffmpeg" (relying on PATH).
     */
    public static String getFfmpegCommand() {
        File gameDir = getGameDir();
        if (gameDir != null) {
            File exe = new File(gameDir, "libs/ffmpeg/ffmpeg.exe");
            if (exe.exists()) {
                return exe.getAbsolutePath();
            }
        }
        return "ffmpeg";
    }

    /**
     * Downloads and installs ffmpeg. Reports status/progress through the
     * callback. Returns true on success, false on failure or cancellation.
     */
    public boolean install(ProgressCallback callback) {
        cancelled = false;

        if (isInstalled()) {
            return true;
        }

        try {
            ffmpegDir.mkdirs();

            if (callback != null) {
                callback.onStatus("Downloading ffmpeg...");
            }

            File tempArchive = File.createTempFile("fce-ffmpeg-", ".7z");
            tempArchive.deleteOnExit();

            try {
                downloadFile(new URL(FFMPEG_DOWNLOAD_URL), tempArchive, callback);
                if (cancelled) {
                    return false;
                }
            } finally {
                if (!isInstalled()) {
                    tempArchive.delete();
                }
            }

            if (callback != null) {
                callback.onStatus("Extracting ffmpeg...");
            }

            boolean extracted = extractFfmpegFromSevenZ(tempArchive);
            if (!extracted || cancelled) {
                if (callback != null) {
                    callback.onError(new IOException("ffmpeg.exe not found in download archive"));
                }
                return false;
            }

            return isInstalled();
        } catch (Exception e) {
            FactoriocraftEssentials.LOGGER.error("Failed to install ffmpeg", e);
            if (callback != null) {
                callback.onError(e);
            }
            return false;
        }
    }

    private void downloadFile(URL url, File dest, ProgressCallback callback) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setInstanceFollowRedirects(true);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        currentConnection = conn;
        conn.connect();

        int responseCode = conn.getResponseCode();
        if (responseCode != HttpURLConnection.HTTP_OK) {
            throw new IOException("HTTP " + responseCode + " downloading ffmpeg");
        }

        int contentLength = conn.getContentLength();

        try (InputStream in = conn.getInputStream();
             FileOutputStream out = new FileOutputStream(dest)) {
            byte[] buf = new byte[DOWNLOAD_BUFFER_SIZE];
            int read;
            long total = 0;
            long startTime = System.currentTimeMillis();

            try {
                while ((read = in.read(buf)) != -1) {
                    if (cancelled) {
                        throw new IOException("Cancelled");
                    }
                    out.write(buf, 0, read);
                    total += read;

                    if (callback != null && contentLength > 0) {
                        int percent = (int) (total * 100L / contentLength);
                        callback.onProgress(percent, total, contentLength);
                    }
                }
            } finally {
                currentConnection = null;
            }
        }
    }

    /**
     * Scans the 7z archive for {@code .../bin/ffmpeg.exe} and extracts it to
     * the install directory. Returns true on success.
     */
    private boolean extractFfmpegFromSevenZ(File archive) throws IOException {
        try (SevenZFile sevenZ = new SevenZFile(archive)) {
            ArchiveEntry entry;
            while ((entry = sevenZ.getNextEntry()) != null) {
                if (cancelled) {
                    return false;
                }
                String name = entry.getName().replace('\\', '/');
                if (!entry.isDirectory() && name.endsWith("/bin/ffmpeg.exe")) {
                    Path target = ffmpegExe.toPath();
                    Files.createDirectories(target.getParent());
                    try (InputStream is = sevenZ.getInputStream((SevenZArchiveEntry) entry)) {
                        Files.copy(is, target, StandardCopyOption.REPLACE_EXISTING);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Progress callback used during download and extraction.
     */
    public interface ProgressCallback {
        void onStatus(String status);

        void onProgress(int percent, long downloaded, long total);

        void onError(Throwable e);
    }
}
