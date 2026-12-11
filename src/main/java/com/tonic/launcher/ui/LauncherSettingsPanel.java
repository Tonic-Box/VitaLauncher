package com.tonic.launcher.ui;

import com.tonic.launcher.util.LauncherConfig;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class LauncherSettingsPanel extends JFrame {
    private static final int WIDTH = 500;
    private static final int LABEL_WIDTH = 130;
    private static final int ROW_GAP = 10;
    private static final Color TITLE_COLOR = new Color(150, 200, 255);
    private static final String PLACEHOLDER = "JTextField.placeholderText";
    private final LauncherConfig config = new LauncherConfig();

    // Checkboxes
    private JCheckBox noPluginsCheckbox;
    private JCheckBox minCheckbox;
    private JCheckBox noMusicCheckbox;
    private JCheckBox rsdumpCheckbox;
    private JCheckBox proxyCheckbox;
    private JCheckBox mouseHookCheckbox;

    // Text fields
    private JTextField rsdumpField;
    private JTextField proxyField;
    private JTextField loginField;

    // Combo boxes
    private JComboBox<String> versionCombo;
    private final List<String> releases;

    // Memory settings
    private JSpinner maxMemorySpinner;

    // JVM Args
    private JTextArea jvmArgsArea;

    // Launch callback
    private LaunchCallback launchCallback;

    private Point initialClick;

    public LauncherSettingsPanel(List<String> releases) {
        this.releases = releases;
        setTitle("VitaLite Launcher");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setUndecorated(true);

        initComponents();
        pack();

        // Make window rounded
        setShape(new java.awt.geom.RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 20, 20));
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        JPanel mainPanel = new JPanel(new BorderLayout());

        // Title panel with drag support
        JPanel titlePanel = createTitlePanel();
        makeDraggable(titlePanel);
        mainPanel.add(titlePanel, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("General", createGeneralTab());
        tabs.addTab("Advanced", createAdvancedTab());
        mainPanel.add(tabs, BorderLayout.CENTER);

        // Launch button panel
        mainPanel.add(createButtonPanel(), BorderLayout.SOUTH);

        mainPanel.setPreferredSize(new Dimension(WIDTH, mainPanel.getPreferredSize().height));
        setContentPane(mainPanel);
    }

    private JPanel createTitlePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 10, 6, 10));

        JButton closeButton = createCloseButton();

        JLabel titleLabel = new JLabel("VitaLite", SwingConstants.CENTER);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 30f));
        titleLabel.setForeground(TITLE_COLOR);
        titleLabel.setPreferredSize(new Dimension(titleLabel.getPreferredSize().width, closeButton.getPreferredSize().height));

        panel.add(Box.createRigidArea(closeButton.getPreferredSize()), BorderLayout.WEST);
        panel.add(titleLabel, BorderLayout.CENTER);
        panel.add(closeButton, BorderLayout.EAST);

        return panel;
    }

    private JButton createCloseButton() {
        JButton button = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Draw background
                g2d.setColor(getBackground());
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);

                // Draw X
                g2d.setColor(getForeground());
                g2d.setStroke(new BasicStroke(2));
                int padding = 10;
                g2d.drawLine(padding, padding, getWidth() - padding, getHeight() - padding);
                g2d.drawLine(getWidth() - padding, padding, padding, getHeight() - padding);
            }
        };

        button.setPreferredSize(new Dimension(35, 35));
        button.setForeground(new Color(150, 160, 180));
        button.setBackground(new Color(40, 45, 55));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(new Color(220, 60, 60));
                button.setForeground(Color.WHITE);
                button.repaint();
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(new Color(40, 45, 55));
                button.setForeground(new Color(150, 160, 180));
                button.repaint();
            }
        });

        button.addActionListener(e -> System.exit(0));

        return button;
    }

    private void makeDraggable(JPanel panel) {
        panel.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mousePressed(java.awt.event.MouseEvent e) {
                initialClick = e.getPoint();
            }
        });

        panel.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            public void mouseDragged(java.awt.event.MouseEvent e) {
                // Get location of window
                int thisX = getLocation().x;
                int thisY = getLocation().y;

                // Determine how much the mouse moved since the initial click
                int xMoved = e.getX() - initialClick.x;
                int yMoved = e.getY() - initialClick.y;

                // Move window to this position
                int X = thisX + xMoved;
                int Y = thisY + yMoved;
                setLocation(X, Y);
            }
        });
    }

    private JPanel createGeneralTab() {
        JPanel panel = createTab();

        versionCombo = new JComboBox<>(releases.toArray(new String[0]));
        versionCombo.setToolTipText("VitaLite release to launch, newest first");
        panel.add(row(new JLabel("Version"), versionCombo));

        loginField = new JTextField(config.getLoginString());
        loginField.putClientProperty(PLACEHOLDER, "sessionID:characterID:displayName");
        loginField.setToolTipText("Jagex account: sessionID:characterID:displayName (or path to RL credentials file)");
        loginField.getDocument().addDocumentListener((SimpleDocumentListener) e -> config.setLoginString(loginField.getText()));
        panel.add(row(new JLabel("Login"), loginField));

        noPluginsCheckbox = checkbox("Disable Plugins", "Disables loading of core plugins", config.isNoPlugins(), config::setNoPlugins);
        minCheckbox = checkbox("Minimal Memory", "Runs JVM with minimal allocated memory", config.isMin(), config::setMin);
        noMusicCheckbox = checkbox("Disable Music", "Prevent the loading of music tracks", config.isNoMusic(), config::setNoMusic);
        mouseHookCheckbox = checkbox("Disable RL DLL", "Disable RuneLites mouse hook DLL from loading or being called.", config.isMouseHook(), config::setMouseHook);

        JPanel options = new JPanel(new GridLayout(2, 2, 15, ROW_GAP));
        options.add(noPluginsCheckbox);
        options.add(minCheckbox);
        options.add(noMusicCheckbox);
        options.add(mouseHookCheckbox);

        JLabel optionsLabel = new JLabel("Options");
        optionsLabel.setVerticalAlignment(SwingConstants.TOP);
        optionsLabel.setBorder(new EmptyBorder(3, 0, 0, 0));
        panel.add(row(optionsLabel, options));

        return panel;
    }

    private JPanel createAdvancedTab() {
        JPanel panel = createTab();

        int memoryValue = Math.max(320, Math.min(8192, config.getMaxMemoryValue()));
        maxMemorySpinner = new JSpinner(new SpinnerNumberModel(memoryValue, 320, 8192, 64));
        maxMemorySpinner.setPreferredSize(new Dimension(90, maxMemorySpinner.getPreferredSize().height));
        maxMemorySpinner.setEnabled(config.isMaxMemoryEnabled());
        maxMemorySpinner.addChangeListener(e -> config.setMaxMemoryValue((Integer) maxMemorySpinner.getValue()));

        JCheckBox maxMemoryCheckbox = checkbox("Max Memory", "Set maximum JVM memory (-Xmx)", config.isMaxMemoryEnabled(), enabled -> {
            config.setMaxMemoryEnabled(enabled);
            maxMemorySpinner.setEnabled(enabled);
        });

        JPanel memory = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        memory.add(maxMemorySpinner);
        memory.add(new JLabel("MB"));
        panel.add(row(maxMemoryCheckbox, memory));

        rsdumpField = optionalField(config.getRsDumpPath(), "Path to dump the gamepack to", config.isRsDump(), config::setRsDumpPath);
        rsdumpCheckbox = checkbox("RS Dump Path", null, config.isRsDump(), enabled -> {
            config.setRsDump(enabled);
            rsdumpField.setEnabled(enabled);
        });
        panel.add(row(rsdumpCheckbox, rsdumpField));

        proxyField = optionalField(config.getProxyData(), "ip:port or ip:port:username:password", config.isProxy(), config::setProxyData);
        proxyCheckbox = checkbox("Proxy Server", null, config.isProxy(), enabled -> {
            config.setProxy(enabled);
            proxyField.setEnabled(enabled);
        });
        panel.add(row(proxyCheckbox, proxyField));

        JButton resetButton = new JButton("Reset to defaults");
        resetButton.addActionListener(e -> resetJvmArgsToDefaults());

        JPanel jvmHeader = new JPanel(new BorderLayout());
        jvmHeader.add(new JLabel("JVM Arguments"), BorderLayout.WEST);
        jvmHeader.add(resetButton, BorderLayout.EAST);
        jvmHeader.setBorder(new EmptyBorder(ROW_GAP, 0, 6, 0));
        jvmHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        jvmHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, jvmHeader.getPreferredSize().height));
        panel.add(jvmHeader);

        jvmArgsArea = new JTextArea(String.join("\n", config.getJvmArgs()), 8, 0);
        jvmArgsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        jvmArgsArea.setLineWrap(true);
        jvmArgsArea.getDocument().addDocumentListener((SimpleDocumentListener) e -> saveJvmArgsToConfig());

        JScrollPane scrollPane = new JScrollPane(jvmArgsArea);
        scrollPane.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(scrollPane);

        return panel;
    }

    private JPanel createTab() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(16, 20, 6, 20));
        return panel;
    }

    private JPanel row(JComponent label, JComponent field) {
        label.setPreferredSize(new Dimension(LABEL_WIDTH, label.getPreferredSize().height));

        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.add(label, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        row.setBorder(new EmptyBorder(0, 0, ROW_GAP, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private JCheckBox checkbox(String text, String tooltip, boolean selected, Consumer<Boolean> onChange) {
        JCheckBox checkbox = new JCheckBox(text, selected);
        checkbox.setToolTipText(tooltip);
        checkbox.addActionListener(e -> onChange.accept(checkbox.isSelected()));
        return checkbox;
    }

    private JTextField optionalField(String text, String placeholder, boolean enabled, Consumer<String> onChange) {
        JTextField field = new JTextField(text);
        field.putClientProperty(PLACEHOLDER, placeholder);
        field.setEnabled(enabled);
        field.getDocument().addDocumentListener((SimpleDocumentListener) e -> onChange.accept(field.getText()));
        return field;
    }

    private void resetJvmArgsToDefaults() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Reset JVM arguments to defaults?",
                "Confirm Reset",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            jvmArgsArea.setText(String.join("\n", LauncherConfig.getDefaultJvmArgs()));
        }
    }

    private void saveJvmArgsToConfig() {
        List<String> args = new ArrayList<>();
        for (String line : jvmArgsArea.getText().split("\n")) {
            if (!line.trim().isEmpty()) {
                args.add(line.trim());
            }
        }
        config.setJvmArgs(args);
    }

    private JPanel createButtonPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(12, 20, 20, 20));

        JButton launchButton = new JButton("Launch");
        launchButton.setFont(launchButton.getFont().deriveFont(Font.BOLD, 15f));
        launchButton.setPreferredSize(new Dimension(0, 40));
        launchButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        launchButton.addActionListener(e -> onLaunch());
        getRootPane().setDefaultButton(launchButton);

        panel.add(launchButton, BorderLayout.CENTER);

        return panel;
    }

    private void onLaunch() {
        List<String> args = buildCliArguments();

        if (launchCallback != null) {
            launchCallback.onLaunch((String) versionCombo.getSelectedItem(), args);
        }

        dispose();
    }

    public List<String> buildCliArguments() {
        List<String> args = new ArrayList<>();

        if (rsdumpCheckbox.isSelected() && !rsdumpField.getText().trim().isEmpty()) {
            args.add("--rsdump");
            args.add(rsdumpField.getText().trim());
        }

        if (noPluginsCheckbox.isSelected()) {
            args.add("-noPlugins");
        }

        if (minCheckbox.isSelected()) {
            args.add("-min");
        }

        if (noMusicCheckbox.isSelected()) {
            args.add("-noMusic");
        }

        if (mouseHookCheckbox.isSelected()) {
            args.add("-disableMouseHook");
        }

        if (proxyCheckbox.isSelected() && !proxyField.getText().trim().isEmpty()) {
            args.add("--proxy");
            args.add(proxyField.getText().trim());
        }

        if (!loginField.getText().trim().isEmpty()) {
            args.add("--jagexLogin");
            args.add(loginField.getText().trim());
        }

        return args;
    }

    public void setLaunchCallback(LaunchCallback callback) {
        this.launchCallback = callback;
    }

    @FunctionalInterface
    public interface LaunchCallback {
        void onLaunch(String version, List<String> args);
    }

    interface SimpleDocumentListener extends DocumentListener {
        void update(DocumentEvent e);

        @Override
        default void insertUpdate(DocumentEvent e) {
            update(e);
        }

        @Override
        default void removeUpdate(DocumentEvent e) {
            update(e);
        }

        @Override
        default void changedUpdate(DocumentEvent e) {
            update(e);
        }
    }
}
