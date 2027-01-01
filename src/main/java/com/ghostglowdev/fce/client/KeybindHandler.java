/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client;

import org.lwjgl.input.Keyboard;

import com.ghostglowdev.fce.FactoriocraftEssentials;

public class KeybindHandler {

    /** Whether F1 was pressed in the previous poll (for edge detection). */
    private static boolean f1WasPressed = false;

    /** Polling thread for the F1 keybind. */
    private static Thread pollThread;

    /** Whether the keybind handler has been initialized. */
    private static boolean initialized = false;

    /**
     * Starts polling for F1 key presses. Call this from ClientProxy.init().
     */
    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        pollThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }

                boolean currentlyPressed = Keyboard.isKeyDown(Keyboard.KEY_F1);
                if (currentlyPressed && !f1WasPressed) {
                    // F1 was just pressed — toggle console
                    ConsoleWindow.toggle();
                }
                f1WasPressed = currentlyPressed;
            }
        }, "FCE-ConsoleKeybind");
        pollThread.setDaemon(true);
        pollThread.start();

        FactoriocraftEssentials.LOGGER.info("Registered F1 keybind for console window");
    }

    /**
     * Stops the polling thread. Call this when the mod is unloaded.
     */
    public static void stop() {
        if (pollThread != null) {
            pollThread.interrupt();
            pollThread = null;
        }
        initialized = false;
    }
}
