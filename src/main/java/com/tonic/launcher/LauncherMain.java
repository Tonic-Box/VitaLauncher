package com.tonic.launcher;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.tonic.launcher.ui.LauncherSettingsPanel;
import com.tonic.launcher.ui.SplashScreen;
import com.tonic.launcher.util.*;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class LauncherMain {
    public static final Path VITA_DIR = Path.of(System.getProperty("user.home"), ".runelite", "vitalite");
    public static final Path JDK_DIR = Path.of(VITA_DIR.toString(), "jdk");
    public static final Path JDK_DIR_MAC = Path.of(VITA_DIR.toString(), "jdk", "Contents", "Home");
    public static final Path JDK_BIN_DIR = Path.of(JDK_DIR.toString(), "bin");
    public static final Path JDK_BIN_DIR_MAC = Path.of(JDK_DIR_MAC.toString(), "bin");
    private static SplashScreen splash;

    public static void main(String[] args) {
        FlatLaf.setGlobalExtraDefaults(Map.of("@background", "#1E232D", "@accentColor", "#4682C8"));
        FlatDarkLaf.setup();
        List<String> releases = releases();
        SwingUtilities.invokeLater(() -> {
            LauncherSettingsPanel settingsPanel = new LauncherSettingsPanel(releases);
            setFrameIcon(settingsPanel);

            settingsPanel.setLaunchCallback((version, cliArgs) -> {
                System.out.println("Launching VitaLite " + version + " with arguments: " + String.join(" ", cliArgs));
                startLaunchSequence(version, cliArgs);
            });

            settingsPanel.setVisible(true);
        });
    }

    private static List<String> releases() {
        try {
            return Versioning.getLatestReleases();
        } catch (IOException e) {
            e.printStackTrace();
            String installed = Versioning.getVitaLiteVersion();
            return installed.equals("0.0.0") ? List.of() : List.of(installed);
        }
    }

    private static void startLaunchSequence(String version, List<String> cliArgs) {
        SwingUtilities.invokeLater(() -> {
            splash = new SplashScreen();
            splash.setVisible(true);
            new Thread(() -> {
                try {
                    performLoadingSequence(version, cliArgs);
                } catch (Exception e) {
                    e.printStackTrace();
                    splash.setError("An error occurred: " + e.getMessage());
                }
            }).start();
        });
    }

    private static void performLoadingSequence(String version, List<String> cliArgs) throws Exception {
        if (version == null) {
            throw new IOException("Could not fetch VitaLite releases");
        }

        // JDK: 0-40% overall
        JDKManager.ensureJDK(splash);

        // Updates: 40-70% overall
        splash.setProgress(0, 40, "Checking for updates...");
        UpdateProcessor.process(splash, version);
        cliArgs.add("--targetBootstrap");
        cliArgs.add(version.split("_")[0]);

        // Launching: 70-99% overall (stay at 99% until callback confirms launch)
        splash.setProgress(100, 99, "Launching VitaLite...");

        // Load JVM args from config
        LauncherConfig config = new LauncherConfig();
        List<String> jvmArgs = new java.util.ArrayList<>(config.getJvmArgs());

        // Add -Xmx if max memory is enabled
        if (config.isMaxMemoryEnabled()) {
            jvmArgs.add("-Xmx" + config.getMaxMemoryValue() + "m");
        }

        JVMLauncher.launchExternalJar(jvmArgs, cliArgs, () -> {
            // Only reaches 100% when VitaLite confirms it's ready
            splash.setProgress(100, 100, "Launch complete!");
            try {
                Thread.sleep(500);
            } catch (InterruptedException ignored) {
            }
            System.exit(0);
        });
    }

    private static void setFrameIcon(JFrame frame) {
        try {
            BufferedImage icon = ImageIO.read(
                    LauncherMain.class.getResourceAsStream("/com/tonic/launcher/window_icon.png")
            );
            if (icon != null) {
                frame.setIconImage(icon);
            }
        } catch (IOException e) {
            System.err.println("Failed to load window icon: " + e.getMessage());
        }
    }
}
