/*
 * Copyright (c) 2026 GhostglowDev
 * SPDX-License-Identifier: MIT
 */

package com.ghostglowdev.fce.client;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;

import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.JTextArea;

import com.ghostglowdev.fce.FactoriocraftEssentials;

public class ConsoleWindow {

    private static JFrame frame;
    private static JTextArea textArea;
    private static PrintStream consoleStream;
    private static PrintStream originalOut;
    private static PrintStream originalErr;
    private static boolean visible = false;

    /**
     * Toggles the console window open/closed.
     */
    public static void toggle() {
        visible = !visible;
        if (visible) {
            show();
        } else {
            hide();
        }
    }

    /**
     * Shows the console window and redirects System.out/System.err into it.
     */
    private static void show() {
        SwingUtilities.invokeLater(() -> {
            if (frame == null) {
                frame = new JFrame("Factoriocraft Console");
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                frame.setSize(800, 400);
                frame.setLocationRelativeTo(null);

                textArea = new JTextArea();
                textArea.setEditable(false);
                textArea.setBackground(Color.BLACK);
                textArea.setForeground(Color.WHITE);
                textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));

                JScrollPane scrollPane = new JScrollPane(textArea);
                frame.add(scrollPane, BorderLayout.CENTER);

                // Remember original streams
                originalOut = System.out;
                originalErr = System.err;

                // Redirect System.out/System.err into the console window
                consoleStream = new PrintStream(new ConsoleOutputStream(), true);
                System.setOut(consoleStream);
                System.setErr(consoleStream);

                frame.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowClosed(java.awt.event.WindowEvent e) {
                        visible = false;
                        restoreStreams();
                    }
                });
            }
            frame.setVisible(true);
            frame.toFront();
        });
    }

    /**
     * Hides the console window and restores original System.out/System.err.
     */
    private static void hide() {
        SwingUtilities.invokeLater(() -> {
            if (frame != null) {
                frame.setVisible(false);
            }
            restoreStreams();
        });
    }

    private static void restoreStreams() {
        if (originalOut != null) System.setOut(originalOut);
        if (originalErr != null) System.setErr(originalErr);
    }

    /**
     * Appends a line of text to the console window (thread-safe).
     */
    public static void appendLine(String text) {
        SwingUtilities.invokeLater(() -> {
            if (textArea != null && visible) {
                textArea.append(text);
                if (!text.endsWith("\n")) {
                    textArea.append("\n");
                }
                textArea.setCaretPosition(textArea.getDocument().getLength());
            }
        });
    }

    /**
     * Returns whether the console window is currently visible.
     */
    public static boolean isVisible() {
        return visible;
    }

    /**
     * Custom OutputStream that forwards written bytes to the console text area.
     */
    private static class ConsoleOutputStream extends OutputStream {
        private final StringBuilder buffer = new StringBuilder();

        @Override
        public void write(int b) throws IOException {
            char c = (char) b;
            buffer.append(c);
            if (c == '\n') {
                flush();
            }
        }

        @Override
        public void flush() throws IOException {
            if (buffer.length() > 0) {
                String text = buffer.toString();
                buffer.setLength(0);
                appendLine(text);
            }
        }
    }
}
