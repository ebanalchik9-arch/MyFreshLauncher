package ru.myclient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class MyLauncher extends JFrame {
    private final JTextField nickField = new JTextField("");
    private final JComboBox<String> versionBox = new JComboBox<>();
    private final JComboBox<String> loaderBox = new JComboBox<>();
    private final JSlider ramSlider = new JSlider(1024, 16384, 4096);
    private final JLabel ramLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();
    private final JProgressBar progressBar = new JProgressBar(0, 100);
    private final JButton playButton = new JButton();
    private final JButton langButton = new JButton();
    private final JTextArea logArea = new JTextArea();

    private JButton navPlayBtn, navFoldersBtn, navSettingsBtn, navLogsBtn, copyLogBtn;
    private JLabel playHeaderLbl, cardNickLbl, cardVerLbl, cardLoaderLbl, foldersHeaderLbl, settingsHeaderLbl, cardRamLbl, themeLabel;
    private final List<JButton> folderBtns = new ArrayList<>();

    private final List<List<String>> allVersions = new ArrayList<>();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private String savedVersion = "MyFreshClient 1.21.11 (Fabric + HUD)";
    private int savedLoaderIdx = 0;
    private boolean isDarkTheme = true;
    private boolean isRuLang = true; private boolean langChosen = false;
        private boolean snowEnabled = true;

    class SnowGlassPane extends JComponent {
        private final int count = 160;
        private final double[] sx = new double[count];
        private final double[] sy = new double[count];
        private final double[] sp = new double[count];
        private final double[] phase = new double[count];
        private final int[] sz = new int[count];
        private boolean initialized = false;
        private double tick = 0;

        SnowGlassPane() {
            new javax.swing.Timer(25, e -> {
                if (!snowEnabled) return;
                int w = getWidth();
                int h = getHeight();
                if (w <= 0 || h <= 0) return;
                Random r = new Random();
                if (!initialized) {
                    for (int i = 0; i < count; i++) {
                        sx[i] = r.nextDouble() * w;
                        sy[i] = r.nextDouble() * h;
                        int layer = i % 3;
                        sz[i] = 2 + layer * 2;
                        sp[i] = 0.7 + layer * 0.75 + r.nextDouble() * 0.4;
                        phase[i] = r.nextDouble() * Math.PI * 2;
                    }
                    initialized = true;
                }
                tick += 0.035;
                for (int i = 0; i < count; i++) {
                    sy[i] += sp[i];
                    sx[i] += Math.sin(tick + phase[i]) * (0.35 + sz[i] * 0.12);
                    if (sy[i] > h + 8) {
                        sy[i] = -8;
                        sx[i] = r.nextDouble() * w;
                    }
                    if (sx[i] < -8) sx[i] = w + 8;
                    if (sx[i] > w + 8) sx[i] = -8;
                }
                repaint();
            }).start();
        }

        @Override public boolean contains(int x, int y) { return false; }

        @Override protected void paintComponent(Graphics g) {
            if (!snowEnabled || !initialized) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (int i = 0; i < count; i++) {
                int x = (int) sx[i];
                int y = (int) sy[i];
                int s = sz[i];
                int alpha = 85 + s * 22;
                g2.setColor(isDarkTheme ? new Color(220, 240, 255, alpha / 3) : new Color(110, 175, 245, alpha / 3));
                g2.fillOval(x - 2, y - 2, s + 4, s + 4);
                g2.setColor(isDarkTheme ? new Color(255, 255, 255, Math.min(220, alpha)) : new Color(80, 155, 235, Math.min(220, alpha)));
                g2.fillOval(x, y, s, s);
            }
            g2.dispose();
        }
    }

    private ThemeSwitch themeSwitch;

    private final List<JPanel> darkPanels = new ArrayList<>();
    private final List<JPanel> sidePanels = new ArrayList<>();
    private final List<JPanel> cardPanels = new ArrayList<>();
    private final List<JLabel> mainLabels = new ArrayList<>();
    private final List<JLabel> dimLabels = new ArrayList<>();
    private final List<JButton> cardButtons = new ArrayList<>();

    private static final Color ACCENT = new Color(64, 201, 128);
    private float themeProgress = 1.0f;
    private javax.swing.Timer themeTimer;

    private static Color blend(Color c1, Color c2, float t) {
        float inv = 1.0f - t;
        return new Color(
            Math.round(c1.getRed() * inv + c2.getRed() * t),
            Math.round(c1.getGreen() * inv + c2.getGreen() * t),
            Math.round(c1.getBlue() * inv + c2.getBlue() * t)
        );
    }

    class ThemeSwitch extends JComponent {
        ThemeSwitch() {
            setPreferredSize(new Dimension(54, 28));
            setMaximumSize(new Dimension(54, 28));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    isDarkTheme = !isDarkTheme;
                    saveConfig();
                    startThemeAnimation();
                }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(blend(new Color(205, 212, 226), new Color(48, 54, 70), themeProgress));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
            g2.setColor(blend(new Color(255, 195, 50), ACCENT, themeProgress));
            int knobX = Math.round(4 + (getWidth() - 28) * themeProgress);
            g2.fillOval(knobX, 4, 20, 20);
            g2.dispose();
        }
    }

    private void startThemeAnimation() {
        if (themeTimer != null && themeTimer.isRunning()) themeTimer.stop();
        themeTimer = new javax.swing.Timer(15, e -> {
            float target = isDarkTheme ? 1.0f : 0.0f;
            float diff = target - themeProgress;
            if (Math.abs(diff) < 0.04f) {
                themeProgress = target;
                applyThemeStep(themeProgress);
                ((javax.swing.Timer) e.getSource()).stop();
            } else {
                themeProgress += diff * 0.25f;
                applyThemeStep(themeProgress);
            }
        });
        themeTimer.start();
    }

    public MyLauncher() {
        setTitle("MyFreshLauncher Pro — New Year Edition \u2744");
        setSize(860, 540);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);
        setLayout(new BorderLayout());

        for (String d : new String[]{"run", "run/mods", "run/resourcepacks", "run/shaderpacks", "run/saves", "run/screenshots", "game_data", "game_data/java8", "game_data/versions", "game_data/libraries", "game_data/natives", "game_data/assets/indexes", "game_data/assets/objects"}) {
            new File(d).mkdirs();
        }

        themeSwitch = new ThemeSwitch();
        add(buildSidebar(), BorderLayout.WEST);
        add(buildMainArea(), BorderLayout.CENTER);
        loadConfig();
        applyLanguage();
        applyTheme();

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { saveConfig(); }
        });

        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                boolean wide = getWidth() >= 1100;
                int sideW = wide ? 285 : 210;
                int btnW = wide ? 245 : 180;
                int btnH = wide ? 48 : 40;
                int fontSz = wide ? 15 : 13;
                if (!sidePanels.isEmpty()) {
                    JPanel side = sidePanels.get(0);
                    side.setPreferredSize(new Dimension(sideW, getHeight()));
                    for (Component c : side.getComponents()) {
                        if (c instanceof JButton b) {
                            b.setMaximumSize(new Dimension(btnW, btnH));
                            b.setPreferredSize(new Dimension(btnW, btnH));
                            b.setFont(new Font("Segoe UI", Font.BOLD, fontSz));
                        } else if (c instanceof JLabel lbl && "MYFRESH".equals(lbl.getText())) {
                            lbl.setFont(new Font("Segoe UI", Font.BOLD, wide ? 30 : 24));
                        } else if (c instanceof JPanel row) {
                            row.setMaximumSize(new Dimension(btnW, 36));
                        }
                    }
                    side.revalidate();
                }
            }
        });

        SnowGlassPane snowPane = new SnowGlassPane(); setGlassPane(snowPane); snowPane.setVisible(true); fetchVersionsAsync();
    }

    private void applyLanguage() {
        int curLoader = loaderBox.getSelectedIndex() >= 0 ? loaderBox.getSelectedIndex() : savedLoaderIdx;
        loaderBox.removeAllItems();
        if (isRuLang) {
            navPlayBtn.setText("Главная / Играть");
            navFoldersBtn.setText("Папки и Моды");
            navSettingsBtn.setText("Настройки Java");
            navLogsBtn.setText("Консоль логов");
            langButton.setText("Язык: Русский");
            playHeaderLbl.setText("Профиль игрока и выбор ядра");
            cardNickLbl.setText("Аккаунт (Оффлайн никнейм — пустое поле = случайный ник)");
            cardVerLbl.setText("Версия игры (от 1.0 до новейших)");
            cardLoaderLbl.setText("Модификация / Загрузчик (FPS и Моды)");
            loaderBox.addItem("Fabric + FPS Boost (Sodium)");
            loaderBox.addItem("REALISTIC+GRAPHIC SHADERS"); loaderBox.addItem("Fabric (Для модов)");
            loaderBox.addItem("Vanilla (Чистая)");
            loaderBox.addItem("Forge (Ручной профиль)");
            loaderBox.addItem("OptiFine (Ручной профиль)");
            foldersHeaderLbl.setText("Директории клиента (.minecraft архитектура)");
            String[] fNames = {
                "Открыть: Папка модов (mods)",
                "Открыть: Ресурспаки (resourcepacks)",
                "Открыть: Шейдеры (shaderpacks)",
                "Открыть: Сохранения миров (saves)",
                "Открыть: Скриншоты (screenshots)",
                "Открыть: Профили Forge / OptiFine (versions)"
            };
            for (int i = 0; i < folderBtns.size() && i < fNames.length; i++) folderBtns.get(i).setText(fNames[i]);
            settingsHeaderLbl.setText("Настройки производительности и памяти");
            cardRamLbl.setText("Оперативная память (JVM Heap)");
            copyLogBtn.setText("Скопировать весь лог");
            playButton.setText("ИГРАТЬ");
            if (themeLabel != null) themeLabel.setText(isDarkTheme ? "Тёмная тема" : "Светлая тема");
            if (!allVersions.isEmpty()) statusLabel.setText("Доступно версий: " + (allVersions.size() + 1)); else statusLabel.setText("Готов к запуску.");
} else {
navPlayBtn.setText("Home / Play");
navFoldersBtn.setText("Folders & Mods");
navSettingsBtn.setText("Java Settings");
navLogsBtn.setText("Log Console");
langButton.setText("Language: English");
playHeaderLbl.setText("Player Profile & Mod Loader");
cardNickLbl.setText("Account (Offline Username — leave empty for random guest)");
cardVerLbl.setText("Game Version (from 1.0 to latest)");
cardLoaderLbl.setText("Mod Loader & Optimization (FPS / Mods)");
loaderBox.addItem("Fabric + FPS Boost (Sodium)");
loaderBox.addItem("REALISTIC+GRAPHIC SHADERS"); loaderBox.addItem("Fabric (Modded)");
loaderBox.addItem("Vanilla (Unmodified)");
loaderBox.addItem("Forge (Manual Profile)");
loaderBox.addItem("OptiFine (Manual Profile)");
foldersHeaderLbl.setText("Client Directories (.minecraft structure)");
String[] fNames = {
"Open: Mods Folder (mods)",
"Open: Resource Packs (resourcepacks)",
"Open: Shader Packs (shaderpacks)",
"Open: World Saves (saves)",
"Open: Screenshots (screenshots)",
"Open: Forge / OptiFine Profiles (versions)"
};
for (int i = 0; i < folderBtns.size() && i < fNames.length; i++) folderBtns.get(i).setText(fNames[i]);
settingsHeaderLbl.setText("Performance & Memory Settings");
cardRamLbl.setText("Allocated Memory (JVM Heap)");
copyLogBtn.setText("Copy Full Log");
playButton.setText("PLAY");
if (themeLabel != null) themeLabel.setText(isDarkTheme ? "Dark Theme" : "Light Theme");
if (!allVersions.isEmpty()) statusLabel.setText("Available versions: " + (allVersions.size() + 1)); else statusLabel.setText("Ready to launch.");
}
if (curLoader >= 0 && curLoader < loaderBox.getItemCount()) loaderBox.setSelectedIndex(curLoader);
updateRamLabel();
}
private void updateRamLabel() {
int mb = ramSlider.getValue();
if (isRuLang) {
ramLabel.setText("Выделенная RAM: " + mb + " МБ (" + String.format(Locale.US, "%.1f", mb / 1024.0) + " ГБ)");
} else {
ramLabel.setText("Allocated RAM: " + mb + " MB (" + String.format(Locale.US, "%.1f", mb / 1024.0) + " GB)");
}
}
private void applyTheme() {
themeProgress = isDarkTheme ? 1.0f : 0.0f;
applyThemeStep(themeProgress);
}
private void applyThemeStep(float t) {
Color bgDark = blend(new Color(242, 244, 248), new Color(18, 20, 26), t);
Color bgSide = blend(new Color(228, 232, 240), new Color(24, 27, 35), t);
Color bgCard = blend(Color.WHITE, new Color(30, 34, 44), t);
Color textMain = blend(new Color(24, 28, 36), new Color(240, 242, 248), t);
Color textDim = blend(new Color(95, 105, 125), new Color(145, 152, 170), t);
Color borderCol = blend(new Color(200, 206, 218), new Color(60, 66, 85), t);
contentPanel.setBackground(bgDark);
for (JPanel p : darkPanels) p.setBackground(bgDark);
for (JPanel p : sidePanels) p.setBackground(bgSide);
for (JPanel p : cardPanels) p.setBackground(bgCard);
for (JLabel l : mainLabels) l.setForeground(textMain);
for (JLabel l : dimLabels) l.setForeground(textDim);
for (JButton b : cardButtons) {
b.setBackground(bgCard);
b.setForeground(textMain);
}
nickField.setBackground(bgDark);
nickField.setForeground(textMain);
nickField.setCaretColor(textMain);
nickField.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(borderCol), new EmptyBorder(5, 10, 5, 10)));
versionBox.setBackground(bgDark);
versionBox.setForeground(textMain);
loaderBox.setBackground(bgDark);
loaderBox.setForeground(blend(new Color(28, 145, 85), ACCENT, t));
ramSlider.setBackground(bgCard);
ramLabel.setForeground(blend(new Color(28, 145, 85), ACCENT, t));
statusLabel.setForeground(textDim);
progressBar.setBackground(bgDark);
logArea.setBackground(blend(new Color(250, 251, 253), new Color(12, 14, 18), t));
logArea.setForeground(blend(new Color(30, 40, 55), new Color(180, 230, 190), t));
if (themeSwitch != null) themeSwitch.repaint();
if (themeLabel != null) {
themeLabel.setText(isRuLang ? (isDarkTheme ? "Тёмная тема" : "Светлая тема") : (isDarkTheme ? "Dark Theme" : "Light Theme"));
}
repaint();
}
private JPanel buildSidebar() {
JPanel side = new JPanel();
side.setPreferredSize(new Dimension(210, 540));
side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
side.setBorder(new EmptyBorder(22, 16, 22, 16));
sidePanels.add(side);
JLabel logo = new JLabel("MYFRESH");
logo.setFont(new Font("Segoe UI", Font.BOLD, 24));
logo.setForeground(ACCENT);
logo.setAlignmentX(Component.LEFT_ALIGNMENT);
JLabel badge = new JLabel("NEW YEAR EDITION \u2744"); badge.setForeground(new Color(120, 210, 255));
badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
badge.setAlignmentX(Component.LEFT_ALIGNMENT);
dimLabels.add(badge);
side.add(logo);
side.add(badge);
side.add(Box.createVerticalStrut(28));
navPlayBtn = navBtn("Главная / Играть", "play");
navFoldersBtn = navBtn("Папки и Моды", "folders");
navSettingsBtn = navBtn("Настройки Java", "settings");
navLogsBtn = navBtn("Консоль логов", "logs");
side.add(navPlayBtn);
side.add(Box.createVerticalStrut(8));
side.add(navFoldersBtn);
side.add(Box.createVerticalStrut(8));
side.add(navSettingsBtn);
side.add(Box.createVerticalStrut(8));
side.add(navLogsBtn);
side.add(Box.createVerticalGlue());
langButton.setMaximumSize(new Dimension(180, 38));
langButton.setPreferredSize(new Dimension(180, 38));
langButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
langButton.setFocusPainted(false);
langButton.setBorder(new EmptyBorder(6, 14, 6, 14));
langButton.setHorizontalAlignment(SwingConstants.LEFT);
langButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
langButton.setAlignmentX(Component.LEFT_ALIGNMENT);
langButton.addActionListener(e -> {
isRuLang = !isRuLang;
applyLanguage();
saveConfig();
});
cardButtons.add(langButton);
        JPanel langSnowRow = new JPanel(new BorderLayout(6, 0));
        langSnowRow.setMaximumSize(new Dimension(180, 38));
        langSnowRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidePanels.add(langSnowRow);

        JButton snowBtn = new JButton("\u2744");
        snowBtn.setPreferredSize(new Dimension(42, 38));
        snowBtn.setFont(new Font("Segoe UI Symbol", Font.BOLD, 15));
        snowBtn.setFocusPainted(false);
        snowBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        snowBtn.setToolTipText("Snow ON / OFF");
        snowBtn.addActionListener(e -> {
            snowEnabled = !snowEnabled;
            getGlassPane().repaint();
        });
        cardButtons.add(snowBtn);

        langSnowRow.add(langButton, BorderLayout.CENTER);
        langSnowRow.add(snowBtn, BorderLayout.EAST);
        side.add(langSnowRow);
side.add(Box.createVerticalStrut(10));
JPanel themeRow = new JPanel(new BorderLayout(8, 0));
themeRow.setMaximumSize(new Dimension(180, 32));
themeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
sidePanels.add(themeRow);
themeLabel = new JLabel("Тёмная тема");
themeLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
dimLabels.add(themeLabel);
themeRow.add(themeLabel, BorderLayout.WEST);
themeRow.add(themeSwitch, BorderLayout.EAST);
side.add(themeRow);
return side;
}
private JButton navBtn(String text, String page) {
JButton b = new JButton(text);
b.setMaximumSize(new Dimension(180, 40));
b.setFont(new Font("Segoe UI", Font.BOLD, 13));
b.setFocusPainted(false);
b.setBorder(new EmptyBorder(8, 14, 8, 14));
b.setHorizontalAlignment(SwingConstants.LEFT);
b.setCursor(new Cursor(Cursor.HAND_CURSOR));
b.addActionListener(e -> cardLayout.show(contentPanel, page));
cardButtons.add(b);
return b;
}
private JPanel centerWrap(JPanel inner) {
JPanel holder = new JPanel(new GridBagLayout());
darkPanels.add(holder);
GridBagConstraints gbc = new GridBagConstraints();
gbc.gridx = 0; gbc.gridy = 0;
gbc.weightx = 1.0; gbc.weighty = 1.0;
gbc.anchor = GridBagConstraints.CENTER;
holder.add(inner, gbc);
return holder;
}
private JPanel buildMainArea() {
contentPanel.add(centerWrap(buildPlayPage()), "play");
contentPanel.add(centerWrap(buildFoldersPage()), "folders");
contentPanel.add(centerWrap(buildSettingsPage()), "settings");
contentPanel.add(buildLogsPage(), "logs");
JPanel wrapper = new JPanel(new BorderLayout());
darkPanels.add(wrapper);
wrapper.add(contentPanel, BorderLayout.CENTER);
JPanel bottom = new JPanel(new BorderLayout(12, 6));
bottom.setBorder(new EmptyBorder(12, 20, 12, 20));
sidePanels.add(bottom);
statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
progressBar.setPreferredSize(new Dimension(600, 6));
progressBar.setForeground(ACCENT);
progressBar.setBorderPainted(false);
playButton.setPreferredSize(new Dimension(180, 44));
playButton.setFont(new Font("Segoe UI", Font.BOLD, 16));
playButton.setBackground(ACCENT);
playButton.setForeground(Color.WHITE);
playButton.setFocusPainted(false);
playButton.setBorderPainted(false);
playButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
playButton.addActionListener(e -> launchSelected());
JPanel leftBottom = new JPanel(new BorderLayout(0, 6));
leftBottom.setOpaque(false);
leftBottom.add(statusLabel, BorderLayout.NORTH);
leftBottom.add(progressBar, BorderLayout.SOUTH);
bottom.add(leftBottom, BorderLayout.CENTER);
bottom.add(playButton, BorderLayout.EAST);
wrapper.add(bottom, BorderLayout.SOUTH);
return wrapper;
}
private JPanel buildPlayPage() {
JPanel p = new JPanel();
p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
p.setBorder(new EmptyBorder(20, 28, 20, 28));
darkPanels.add(p);
playHeaderLbl = new JLabel();
playHeaderLbl.setFont(new Font("Segoe UI", Font.BOLD, 20));
playHeaderLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
mainLabels.add(playHeaderLbl);
JPanel card1 = createCard();
cardNickLbl = (JLabel) card1.getComponent(0);
nickField.setMaximumSize(new Dimension(688, 40));
nickField.setPreferredSize(new Dimension(688, 40));
nickField.setFont(new Font("Segoe UI", Font.BOLD, 15));
nickField.setAlignmentX(Component.LEFT_ALIGNMENT);
card1.add(nickField);
JPanel card2 = createCard();
cardVerLbl = (JLabel) card2.getComponent(0);
versionBox.setMaximumSize(new Dimension(688, 40));
versionBox.setPreferredSize(new Dimension(688, 40));
versionBox.setFont(new Font("Segoe UI", Font.BOLD, 14));
versionBox.setAlignmentX(Component.LEFT_ALIGNMENT);
card2.add(versionBox);
JPanel card3 = createCard();
cardLoaderLbl = (JLabel) card3.getComponent(0);
loaderBox.setMaximumSize(new Dimension(688, 40));
loaderBox.setPreferredSize(new Dimension(688, 40));
loaderBox.setFont(new Font("Segoe UI", Font.BOLD, 14));
loaderBox.setAlignmentX(Component.LEFT_ALIGNMENT);
card3.add(loaderBox);
p.add(playHeaderLbl);
p.add(Box.createVerticalStrut(14));
p.add(card1);
p.add(Box.createVerticalStrut(12));
p.add(card2);
p.add(Box.createVerticalStrut(12));
p.add(card3);
return p;
}
private JPanel buildFoldersPage() {
JPanel p = new JPanel();
p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
p.setBorder(new EmptyBorder(24, 28, 24, 28));
darkPanels.add(p);
foldersHeaderLbl = new JLabel();
foldersHeaderLbl.setFont(new Font("Segoe UI", Font.BOLD, 20));
foldersHeaderLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
mainLabels.add(foldersHeaderLbl);
p.add(foldersHeaderLbl);
p.add(Box.createVerticalStrut(16));
String[] paths = {"run/mods", "run/resourcepacks", "run/shaderpacks", "run/saves", "run/screenshots", "game_data/versions"};
for (String path : paths) {
JButton btn = new JButton();
btn.setMaximumSize(new Dimension(720, 42));
btn.setPreferredSize(new Dimension(720, 42));
btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
btn.setFocusPainted(false);
btn.setAlignmentX(Component.LEFT_ALIGNMENT);
btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
btn.addActionListener(e -> {
try { Desktop.getDesktop().open(new File(path)); } catch (Exception ex) { log("Error: " + ex.getMessage()); }
});
cardButtons.add(btn);
folderBtns.add(btn);
p.add(btn);
p.add(Box.createVerticalStrut(8));
}
return p;
}
private JPanel buildSettingsPage() {
JPanel p = new JPanel();
p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
p.setBorder(new EmptyBorder(24, 28, 24, 28));
darkPanels.add(p);
settingsHeaderLbl = new JLabel();
settingsHeaderLbl.setFont(new Font("Segoe UI", Font.BOLD, 20));
settingsHeaderLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
mainLabels.add(settingsHeaderLbl);
JPanel card = createCard();
cardRamLbl = (JLabel) card.getComponent(0);
ramLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
ramLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
ramSlider.setMajorTickSpacing(1024);
ramSlider.setMinorTickSpacing(512);
ramSlider.setSnapToTicks(true);
ramSlider.setMaximumSize(new Dimension(688, 40));
ramSlider.setAlignmentX(Component.LEFT_ALIGNMENT);
ramSlider.addChangeListener(e -> { updateRamLabel(); if (!ramSlider.getValueIsAdjusting()) saveConfig(); });
card.add(ramLabel);
card.add(Box.createVerticalStrut(6));
card.add(ramSlider);
p.add(settingsHeaderLbl);
p.add(Box.createVerticalStrut(16));
p.add(card);
return p;
}
private JPanel buildLogsPage() {
JPanel p = new JPanel(new BorderLayout(0, 8));
p.setBorder(new EmptyBorder(20, 24, 20, 24));
darkPanels.add(p);
logArea.setEditable(false);
logArea.setLineWrap(true);
logArea.setWrapStyleWord(true);
logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
p.add(new JScrollPane(logArea), BorderLayout.CENTER);
copyLogBtn = new JButton();
copyLogBtn.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(logArea.getText()), null));
cardButtons.add(copyLogBtn);
p.add(copyLogBtn, BorderLayout.SOUTH);
return p;
}
private JPanel createCard() {
JPanel card = new JPanel();
card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
card.setBorder(new EmptyBorder(12, 16, 12, 16));
card.setMaximumSize(new Dimension(720, 108));
card.setPreferredSize(new Dimension(720, 104));
card.setAlignmentX(Component.LEFT_ALIGNMENT);
cardPanels.add(card);
JLabel lbl = new JLabel();
lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
dimLabels.add(lbl);
card.add(lbl);
card.add(Box.createVerticalStrut(6));
return card;
}
private static String extractVal(String src, String key, int from) {
char q = 34;
String token = q + key + q;
int k = src.indexOf(token, from);
if (k < 0) return null;
int colon = src.indexOf(':', k + token.length());
int q1 = src.indexOf(q, colon + 1);
int q2 = src.indexOf(q, q1 + 1);
if (q1 < 0 || q2 < 0) return null;
return src.substring(q1 + 1, q2);
}
private void fetchVersionsAsync() {
new Thread(() -> {
try {
HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
HttpRequest req = HttpRequest.newBuilder(URI.create("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json")).build();
String json = client.send(req, HttpResponse.BodyHandlers.ofString()).body();
int idx = json.indexOf("versions");
while (idx > 0) {
String id = extractVal(json, "id", idx);
String type = extractVal(json, "type", idx);
String url = extractVal(json, "url", idx);
if (id == null || url == null) break;
if ("release".equals(type)) allVersions.add(List.of(id, type, url));
idx = json.indexOf(url, idx) + url.length();
}
SwingUtilities.invokeLater(() -> {
versionBox.removeAllItems();
versionBox.addItem("MyFreshClient 1.21.11 (Fabric + HUD)");
for (List<String> v : allVersions) versionBox.addItem(v.get(0));
versionBox.setSelectedItem(savedVersion);
statusLabel.setText(isRuLang ? ("Доступно версий: " + (allVersions.size() + 1)) : ("Available versions: " + (allVersions.size() + 1)));
});
} catch (Exception e) {
SwingUtilities.invokeLater(() -> {
versionBox.addItem("MyFreshClient 1.21.11 (Fabric + HUD)");
statusLabel.setText(isRuLang ? "Оффлайн-режим: доступна сборка 1.21.11" : "Offline mode: 1.21.11 build available");
});
}
}).start();
}
private void launchSelected() {
String nick = nickField.getText().trim();
if (nick.isEmpty()) nick = "Player_" + (1000 + new Random().nextInt(9000));
int ramMb = ramSlider.getValue();
String sel = (String) versionBox.getSelectedItem();
int loaderIdx = loaderBox.getSelectedIndex();
if (sel == null) return;
saveConfig();
playButton.setEnabled(false);
progressBar.setIndeterminate(true);
statusLabel.setText(isRuLang ? ("Подготовка " + sel + " для " + nick + "...") : ("Preparing " + sel + " for " + nick + "..."));
final String fNick = nick;
new Thread(() -> {
try {
String targetMcVer = sel.startsWith("MyFreshClient") ? "1.21.11" : sel;
                boolean canMod = targetMcVer.startsWith("1.14") || targetMcVer.startsWith("1.15") || targetMcVer.startsWith("1.16") || targetMcVer.startsWith("1.17") || targetMcVer.startsWith("1.18") || targetMcVer.startsWith("1.19") || targetMcVer.startsWith("1.2") || targetMcVer.startsWith("2");
                if (loaderIdx == 1 && canMod) {
                    ensureRealisticShadersInstalled(targetMcVer);
                } else if (loaderIdx == 0 && canMod) {
ensureSodiumInstalled(sel.startsWith("MyFreshClient") ? "1.21.11" : sel);
}
if (sel.startsWith("MyFreshClient") && loaderIdx != 1) {
String jh = System.getProperty("java.home").replace("\\", "/"); Files.writeString(Path.of("gradle.properties"), "org.gradle.jvmargs=-Xmx2G\norg.gradle.configuration-cache=false\norg.gradle.java.home=" + jh + "\nplayerNick=" + fNick + "\nplayerRam=" + ramMb + "M\n");
ProcessBuilder pb = new ProcessBuilder("cmd.exe", "/c", "gradlew.bat", "runClient", "--no-configuration-cache");
pb.directory(new File("."));
pb.redirectErrorStream(true);
Process p = pb.start();
try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
String line;
while ((line = br.readLine()) != null) log(line);
}
p.waitFor();
} else {
String verUrl = null;
for (List<String> v : allVersions) if (v.get(0).equals(sel)) verUrl = v.get(2);
if (verUrl != null) downloadAndRunGame(sel, verUrl, loaderIdx, fNick, ramMb);
}
} catch (Exception ex) {
log("ERROR: " + ex.getMessage());
} finally {
SwingUtilities.invokeLater(() -> {
playButton.setEnabled(true);
progressBar.setIndeterminate(false);
statusLabel.setText(isRuLang ? "Готов к запуску." : "Ready to launch.");
});
}
}).start();
}
    private void downloadModrinthAsset(String slug, String mcVer, String loaderParam, String ext, File targetDir) {
        try {
            String checkPrefix = slug.equals("P7dR8mSH") ? "fabric-api" : slug.split("-")[0];
            File[] existing = targetDir.listFiles((d, name) -> name.toLowerCase().contains(checkPrefix));
            if (existing != null && existing.length > 0) return;

            HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
            String base = "https://" + "api.modrinth" + ".com/v2/project/" + slug + "/version";
            List<String> tryVers = new ArrayList<>();
            tryVers.add(mcVer);
            int lastDot = mcVer.lastIndexOf('.');
            if (lastDot > 2) tryVers.add(mcVer.substring(0, lastDot));

            String json = "[]";
            for (String v : tryVers) {
                String qUrl = loaderParam != null
                    ? base + "?loaders=%5B%22" + loaderParam + "%22%5D&game_versions=%5B%22" + v + "%22%5D"
                    : base + "?game_versions=%5B%22" + v + "%22%5D";
                json = client.send(HttpRequest.newBuilder(URI.create(qUrl)).header("User-Agent", "MyFreshLauncher").build(), HttpResponse.BodyHandlers.ofString()).body();
                if (json.contains(ext)) break;
            }
            if (!json.contains(ext) && (ext.equals(".zip") || loaderParam != null)) {
                String fallbackUrl = loaderParam != null ? base + "?loaders=%5B%22" + loaderParam + "%22%5D" : base;
                json = client.send(HttpRequest.newBuilder(URI.create(fallbackUrl)).header("User-Agent", "MyFreshLauncher").build(), HttpResponse.BodyHandlers.ofString()).body();
            }

            int urlPos = json.indexOf((char)34 + "url" + (char)34);
            if (urlPos > 0) {
                String modUrl = extractVal(json, "url", urlPos - 2);
                String fileName = extractVal(json, "filename", urlPos - 2);
                if (modUrl != null && fileName != null && modUrl.endsWith(ext)) {
                    targetDir.mkdirs();
                    client.send(HttpRequest.newBuilder(URI.create(modUrl)).build(), HttpResponse.BodyHandlers.ofFile(new File(targetDir, fileName).toPath()));
                    log("Installed " + checkPrefix + " for " + mcVer + ": " + fileName);
                }
            }
        } catch (Exception e) {
            log("Modrinth download skipped (" + slug + "): " + e.getMessage());
        }
    }

    private void buildBuiltin3DGrassPack(File rpDir) {
        File outZip = new File(rpDir, "MyFresh3DGrass.zip");
        try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(new FileOutputStream(outZip))) {
            String mcmeta = "{\"pack\":{\"pack_format\":75,\"supported_formats\":[15,999],\"min_format\":15,\"max_format\":999,\"description\":\"MyFresh 3D Grass & Lush Leaves\"}}";
            zos.putNextEntry(new ZipEntry("pack.mcmeta"));
            zos.write(mcmeta.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            zos.closeEntry();

            // 1. Блок травы: сплошная зелёная трава со всех боков и сверху
            String grassBlockModel = "{\"parent\":\"minecraft:block/cube_all\",\"textures\":{\"all\":\"minecraft:block/grass_block_top\",\"particle\":\"minecraft:block/dirt\"},\"elements\":[{\"from\":[0,0,0],\"to\":[16,16,16],\"faces\":{\"down\":{\"uv\":[0,0,16,16],\"texture\":\"#particle\",\"cullface\":\"down\"},\"up\":{\"uv\":[0,0,16,16],\"texture\":\"#all\",\"cullface\":\"up\",\"tintindex\":0},\"north\":{\"uv\":[0,0,16,16],\"texture\":\"#all\",\"cullface\":\"north\",\"tintindex\":0},\"south\":{\"uv\":[0,0,16,16],\"texture\":\"#all\",\"cullface\":\"south\",\"tintindex\":0},\"west\":{\"uv\":[0,0,16,16],\"texture\":\"#all\",\"cullface\":\"west\",\"tintindex\":0},\"east\":{\"uv\":[0,0,16,16],\"texture\":\"#all\",\"cullface\":\"east\",\"tintindex\":0}}}]}";
            zos.putNextEntry(new ZipEntry("assets/minecraft/models/block/grass_block.json"));
            zos.write(grassBlockModel.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            zos.closeEntry();

            // 2. Густая 3D-трава с наклонными травинками (видно объём даже сверху вниз)
            String[] grassBlocks = {"short_grass", "grass", "fern", "tall_grass_bottom", "tall_grass_top", "large_fern_bottom", "large_fern_top"};
            for (String gb : grassBlocks) {
                String tex = gb.equals("grass") ? "short_grass" : gb;
                String modelJson = "{\"ambientocclusion\":false,\"textures\":{\"cross\":\"minecraft:block/" + tex + "\",\"particle\":\"minecraft:block/" + tex + "\"},\"elements\":["
                    + "{\"from\":[-1,0,8],\"to\":[17,16,8],\"rotation\":{\"origin\":[8,8,8],\"axis\":\"y\",\"angle\":45,\"rescale\":true},\"shade\":false,\"faces\":{\"north\":{\"uv\":[0,0,16,16],\"texture\":\"#cross\",\"tintindex\":0},\"south\":{\"uv\":[0,0,16,16],\"texture\":\"#cross\",\"tintindex\":0}}},"
                    + "{\"from\":[8,0,-1],\"to\":[8,16,17],\"rotation\":{\"origin\":[8,8,8],\"axis\":\"y\",\"angle\":45,\"rescale\":true},\"shade\":false,\"faces\":{\"west\":{\"uv\":[0,0,16,16],\"texture\":\"#cross\",\"tintindex\":0},\"east\":{\"uv\":[0,0,16,16],\"texture\":\"#cross\",\"tintindex\":0}}},"
                    + "{\"from\":[-1,0,4],\"to\":[17,15,4],\"rotation\":{\"origin\":[8,0,4],\"axis\":\"x\",\"angle\":22.5,\"rescale\":true},\"shade\":false,\"faces\":{\"north\":{\"uv\":[0,0,16,16],\"texture\":\"#cross\",\"tintindex\":0},\"south\":{\"uv\":[0,0,16,16],\"texture\":\"#cross\",\"tintindex\":0}}},"
                    + "{\"from\":[-1,0,12],\"to\":[17,15,12],\"rotation\":{\"origin\":[8,0,12],\"axis\":\"x\",\"angle\":-22.5,\"rescale\":true},\"shade\":false,\"faces\":{\"north\":{\"uv\":[0,0,16,16],\"texture\":\"#cross\",\"tintindex\":0},\"south\":{\"uv\":[0,0,16,16],\"texture\":\"#cross\",\"tintindex\":0}}},"
                    + "{\"from\":[4,0,-1],\"to\":[4,15,17],\"rotation\":{\"origin\":[4,0,8],\"axis\":\"z\",\"angle\":-22.5,\"rescale\":true},\"shade\":false,\"faces\":{\"west\":{\"uv\":[0,0,16,16],\"texture\":\"#cross\",\"tintindex\":0},\"east\":{\"uv\":[0,0,16,16],\"texture\":\"#cross\",\"tintindex\":0}}},"
                    + "{\"from\":[12,0,-1],\"to\":[12,15,17],\"rotation\":{\"origin\":[12,0,8],\"axis\":\"z\",\"angle\":22.5,\"rescale\":true},\"shade\":false,\"faces\":{\"west\":{\"uv\":[0,0,16,16],\"texture\":\"#cross\",\"tintindex\":0},\"east\":{\"uv\":[0,0,16,16],\"texture\":\"#cross\",\"tintindex\":0}}}"
                    + "]}";
                zos.putNextEntry(new ZipEntry("assets/minecraft/models/block/" + gb + ".json"));
                zos.write(modelJson.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                zos.closeEntry();
            }

            // 3. Объёмная пушистая 3D-листва деревьев
            String[] leafTypes = {"oak_leaves", "birch_leaves", "spruce_leaves", "jungle_leaves", "acacia_leaves", "dark_oak_leaves", "mangrove_leaves", "azalea_leaves", "flowering_azalea_leaves", "cherry_leaves", "pale_oak_leaves"};
            for (String lf : leafTypes) {
                boolean noTint = lf.equals("cherry_leaves") || lf.equals("azalea_leaves") || lf.equals("flowering_azalea_leaves");
                String tintStr = noTint ? "" : ",\"tintindex\":0";
                String leafJson = "{\"parent\":\"minecraft:block/leaves\",\"textures\":{\"all\":\"minecraft:block/" + lf + "\"},\"elements\":["
                    + "{\"from\":[0,0,0],\"to\":[16,16,16],\"faces\":{\"down\":{\"uv\":[0,0,16,16],\"texture\":\"#all\",\"cullface\":\"down\"" + tintStr + "},\"up\":{\"uv\":[0,0,16,16],\"texture\":\"#all\",\"cullface\":\"up\"" + tintStr + "},\"north\":{\"uv\":[0,0,16,16],\"texture\":\"#all\",\"cullface\":\"north\"" + tintStr + "},\"south\":{\"uv\":[0,0,16,16],\"texture\":\"#all\",\"cullface\":\"south\"" + tintStr + "},\"west\":{\"uv\":[0,0,16,16],\"texture\":\"#all\",\"cullface\":\"west\"" + tintStr + "},\"east\":{\"uv\":[0,0,16,16],\"texture\":\"#all\",\"cullface\":\"east\"" + tintStr + "}}},"
                    + "{\"from\":[-5,-4,8],\"to\":[21,20,8],\"rotation\":{\"origin\":[8,8,8],\"axis\":\"y\",\"angle\":45,\"rescale\":true},\"shade\":false,\"faces\":{\"north\":{\"uv\":[0,0,16,16],\"texture\":\"#all\"" + tintStr + "},\"south\":{\"uv\":[0,0,16,16],\"texture\":\"#all\"" + tintStr + "}}},"
                    + "{\"from\":[8,-4,-5],\"to\":[8,20,21],\"rotation\":{\"origin\":[8,8,8],\"axis\":\"y\",\"angle\":45,\"rescale\":true},\"shade\":false,\"faces\":{\"west\":{\"uv\":[0,0,16,16],\"texture\":\"#all\"" + tintStr + "},\"east\":{\"uv\":[0,0,16,16],\"texture\":\"#all\"" + tintStr + "}}},"
                    + "{\"from\":[-4,8,-4],\"to\":[20,8,20],\"rotation\":{\"origin\":[8,8,8],\"axis\":\"x\",\"angle\":22.5,\"rescale\":true},\"shade\":false,\"faces\":{\"up\":{\"uv\":[0,0,16,16],\"texture\":\"#all\"" + tintStr + "},\"down\":{\"uv\":[0,0,16,16],\"texture\":\"#all\"" + tintStr + "}}}"
                    + "]}";
                zos.putNextEntry(new ZipEntry("assets/minecraft/models/block/" + lf + ".json"));
                zos.write(leafJson.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                zos.closeEntry();
            }
        } catch (Exception ignored) {}
    }

    private void ensureRealisticShadersInstalled(String mcVer) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(isRuLang ? "Оптимизация шейдеров и 3D-травы под " + mcVer + "..." : "Optimizing shaders & 3D grass for " + mcVer + "..."));
        File baseDir = new File("game_data/instances/" + mcVer);
        File modsDir = new File(baseDir, "mods");
        File shadersDir = new File(baseDir, "shaderpacks");
        File rpDir = new File(baseDir, "resourcepacks");
        File cfgDir = new File(baseDir, "config");
        modsDir.mkdirs(); shadersDir.mkdirs(); rpDir.mkdirs(); cfgDir.mkdirs();

        if (mcVer.equals("1.21.11")) {
            File libsDir = new File("build/libs");
            if (libsDir.exists()) {
                File[] builtJars = libsDir.listFiles((d, n) -> n.endsWith(".jar") && !n.contains("sources"));
                if (builtJars != null && builtJars.length > 0) {
                    try { Files.copy(builtJars[0].toPath(), new File(modsDir, builtJars[0].getName()).toPath(), StandardCopyOption.REPLACE_EXISTING); } catch (Exception ignored) {}
                }
            }
        }

        downloadModrinthAsset("P7dR8mSH", mcVer, "fabric", ".jar", modsDir);
        downloadModrinthAsset("sodium", mcVer, "fabric", ".jar", modsDir);
        downloadModrinthAsset("iris", mcVer, "fabric", ".jar", modsDir);
        downloadModrinthAsset("bettergrassify", mcVer, "fabric", ".jar", modsDir);
        downloadModrinthAsset("lambdynamiclights", mcVer, "fabric", ".jar", modsDir);

        downloadModrinthAsset("complementary-reimagined", mcVer, null, ".zip", shadersDir);
        downloadModrinthAsset("motschens-better-leaves", mcVer, null, ".zip", rpDir);
        buildBuiltin3DGrassPack(rpDir);

        try {
            File[] packs = shadersDir.listFiles((d, name) -> name.toLowerCase().endsWith(".zip"));
            if (packs != null && packs.length > 0) {
                Files.write(new File(cfgDir, "iris.properties").toPath(), List.of(
                    "shaderPack=" + packs[0].getName(),
                    "enableShaders=true"
                ));
                Files.write(new File(shadersDir, packs[0].getName() + ".txt").toPath(), List.of(
                    "WAVING_GRASS=true",
                    "WAVING_LEAVES=true",
                    "WAVING_FOLIAGE=true",
                    "WAVING_SPEED=1.35",
"WAVING_AMPLITUDE=1.50",
"CAVE_SMOKE=true",
"GLOWING_ORE_MASTER=2",
"SHADOW_QUALITY=2",
"LIGHT_SHAFT=true",
"CLOUD_STYLE_DEFINE=1"
));
}
File[] rps = rpDir.listFiles((d, name) -> name.toLowerCase().endsWith(".zip"));
if (rps != null && rps.length > 0) {
File optFile = new File(baseDir, "options.txt");
List optLines = optFile.exists() ? new ArrayList<>(Files.readAllLines(optFile.toPath())) : new ArrayList<>();
StringBuilder sb = new StringBuilder("resourcePacks:["vanilla","fabric"");
StringBuilder incSb = new StringBuilder("incompatibleResourcePacks:[");
for (int k = 0; k < rps.length; k++) {
sb.append(","file/").append(rps[k].getName()).append(""");
if (k > 0) incSb.append(",");
incSb.append(""file/").append(rps[k].getName()).append(""");
}
sb.append("]");
incSb.append("]");
boolean updatedRp = false;
boolean updatedInc = false;
for (int i = 0; i < optLines.size(); i++) {
if (optLines.get(i).startsWith("resourcePacks:")) {
optLines.set(i, sb.toString());
updatedRp = true;
} else if (optLines.get(i).startsWith("incompatibleResourcePacks:")) {
optLines.set(i, incSb.toString());
updatedInc = true;
}
}
if (!updatedRp) optLines.add(sb.toString());
if (!updatedInc) optLines.add(incSb.toString());
Files.write(optFile.toPath(), optLines);
}} catch (Exception ignored) {}
    }

    private void ensureRealisticShadersInstalled(String mcVer) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(isRuLang ? "Оптимизация шейдеров и 3D-травы под " + mcVer + "..." : "Optimizing shaders & 3D grass for " + mcVer + "..."));
        File baseDir = new File("game_data/instances/" + mcVer);
        File modsDir = new File(baseDir, "mods");
        File shadersDir = new File(baseDir, "shaderpacks");
        File rpDir = new File(baseDir, "resourcepacks");
        File cfgDir = new File(baseDir, "config");
        modsDir.mkdirs(); shadersDir.mkdirs(); rpDir.mkdirs(); cfgDir.mkdirs();

        if (mcVer.equals("1.21.11")) {
            File libsDir = new File("build/libs");
            if (libsDir.exists()) {
                File[] builtJars = libsDir.listFiles((d, n) -> n.endsWith(".jar") && !n.contains("sources"));
                if (builtJars != null && builtJars.length > 0) {
                    try { Files.copy(builtJars[0].toPath(), new File(modsDir, builtJars[0].getName()).toPath(), StandardCopyOption.REPLACE_EXISTING); } catch (Exception ignored) {}
                }
            }
        }

        downloadModrinthAsset("P7dR8mSH", mcVer, "fabric", ".jar", modsDir);
        downloadModrinthAsset("sodium", mcVer, "fabric", ".jar", modsDir);
        downloadModrinthAsset("iris", mcVer, "fabric", ".jar", modsDir);
        downloadModrinthAsset("bettergrassify", mcVer, "fabric", ".jar", modsDir);
        downloadModrinthAsset("lambdynamiclights", mcVer, "fabric", ".jar", modsDir);

        downloadModrinthAsset("complementary-reimagined", mcVer, null, ".zip", shadersDir);
        downloadModrinthAsset("motschens-better-leaves", mcVer, null, ".zip", rpDir);
        buildBuiltin3DGrassPack(rpDir);

        try {
            File[] packs = shadersDir.listFiles((d, name) -> name.toLowerCase().endsWith(".zip"));
            if (packs != null && packs.length > 0) {
                Files.write(new File(cfgDir, "iris.properties").toPath(), List.of(
                    "shaderPack=" + packs[0].getName(),
                    "enableShaders=true"
                ));
                Files.write(new File(shadersDir, packs[0].getName() + ".txt").toPath(), List.of(
                    "WAVING_GRASS=true",
                    "WAVING_LEAVES=true",
                    "WAVING_FOLIAGE=true",
                    "WAVING_SPEED=1.35",
                    "WAVING_AMPLITUDE=1.50",
                    "CAVE_SMOKE=true",
                    "GLOWING_ORE_MASTER=2",
                    "SHADOW_QUALITY=2",
                    "LIGHT_SHAFT=true",
                    "CLOUD_STYLE_DEFINE=1"
                ));
            }

            File[] rps = rpDir.listFiles((d, name) -> name.toLowerCase().endsWith(".zip"));
            if (rps != null && rps.length > 0) {
                File optFile = new File(baseDir, "options.txt");
                List<String> optLines = optFile.exists() ? new ArrayList<>(Files.readAllLines(optFile.toPath())) : new ArrayList<>();
                StringBuilder sb = new StringBuilder("resourcePacks:[\"vanilla\",\"fabric\"");
                for (File rp : rps) sb.append(",\"file/").append(rp.getName()).append("\"");
                sb.append("]");
                boolean updated = false;
                for (int i = 0; i < optLines.size(); i++) {
                    if (optLines.get(i).startsWith("resourcePacks:")) {
                        optLines.set(i, sb.toString());
                        updated = true;
                        break;
                    }
                }
                if (!updated) optLines.add(sb.toString());
Files.write(optFile.toPath(), optLines);
}
} catch (Exception ignored) {}
}private void ensureSodiumInstalled(String mcVer) {
try {
File modsDir = mcVer.equals("1.21.11") ? new File("run/mods") : new File("game_data/instances/" + mcVer + "/mods"); modsDir.mkdirs();
File[] existing = modsDir.listFiles((d, name) -> name.toLowerCase().contains("sodium") && name.contains(mcVer));
if (existing != null && existing.length > 0) return;
HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
            String qUrl = "https://" + "api.modrinth" + ".com/v2/project/sodium/version?loaders=%5B%22fabric%22%5D&game_versions=%5B%22" + mcVer + "%22%5D"; String json = client.send(HttpRequest.newBuilder(URI.create(qUrl)).header("User-Agent", "MyFreshLauncher").build(), HttpResponse.BodyHandlers.ofString()).body();
            int vIdx = json.indexOf((char)34 + "url" + (char)34);
            if (vIdx > 0) {
                int urlPos = vIdx;
String modUrl = extractVal(json, "url", urlPos - 2);
String fileName = extractVal(json, "filename", urlPos - 2);
if (modUrl != null && fileName != null && modUrl.endsWith(".jar")) {
client.send(HttpRequest.newBuilder(URI.create(modUrl)).build(), HttpResponse.BodyHandlers.ofFile(new File(modsDir, fileName).toPath()));
log("Installed Sodium: " + fileName);
}
}
} catch (Exception e) {
log("Sodium auto-download skipped: " + e.getMessage());
}
}
private void extractNatives(File jarFile, File nativesDir) {
try (ZipInputStream zis = new ZipInputStream(new FileInputStream(jarFile))) {
ZipEntry entry;
while ((entry = zis.getNextEntry()) != null) {
if (!entry.isDirectory() && entry.getName().endsWith(".dll")) {
String name = new File(entry.getName()).getName();
File out = new File(nativesDir, name);
if (!out.exists()) Files.copy(zis, out.toPath(), StandardCopyOption.REPLACE_EXISTING);
}
}
} catch (Exception ignored) {}
}
private String ensureJava8() {
String existing = findJava8();
if (existing != null) return existing;
File j8Dir = new File("game_data/java8");
File j8Exe = new File(j8Dir, "bin/java.exe");
if (j8Exe.exists()) return j8Exe.getAbsolutePath();
try {
SwingUtilities.invokeLater(() -> statusLabel.setText(isRuLang ? "Автоустановка Java 8 для старых версий..." : "Auto-installing Java 8 for legacy versions..."));
log("[INFO] Downloading portable Eclipse Temurin JRE 8...");
j8Dir.mkdirs();
File zipFile = new File("game_data/jre8.zip");
HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
client.send(HttpRequest.newBuilder(URI.create("https://api.adoptium.net/v3/binary/latest/8/ga/windows/x64/jre/hotspot/normal/eclipse")).build(), HttpResponse.BodyHandlers.ofFile(zipFile.toPath()));
try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile))) {
ZipEntry entry;
while ((entry = zis.getNextEntry()) != null) {
String name = entry.getName();
int slash = name.indexOf('/');
if (slash < 0 || slash == name.length() - 1) continue;
String rel = name.substring(slash + 1);
File out = new File(j8Dir, rel);
if (entry.isDirectory()) out.mkdirs();
else { out.getParentFile().mkdirs(); Files.copy(zis, out.toPath(), StandardCopyOption.REPLACE_EXISTING); }
}
}
zipFile.delete();
if (j8Exe.exists()) return j8Exe.getAbsolutePath();
} catch (Exception e) {
log("[ERROR] Failed to install Java 8: " + e.getMessage());
}
return null;
}
    private String findJava25() {
        String[] roots = {"C:\\Program Files\\Eclipse Adoptium", "C:\\Program Files\\Java", "C:\\Program Files\\Zulu", "C:\\Program Files\\BellSoft", "game_data"};
        for (String r : roots) {
            File dir = new File(r);
            if (!dir.exists() || !dir.isDirectory()) continue;
            File[] subs = dir.listFiles();
            if (subs == null) continue;
            for (File sub : subs) {
                if (sub.getName().contains("25")) {
                    File exe = new File(sub, "bin/java.exe");
                    if (exe.exists()) return exe.getAbsolutePath();
                }
            }
        }
        return null;
    }

    private String findJava8() {
String[] roots = {"C:\\Program Files\\Eclipse Adoptium", "C:\\Program Files\\Java", "C:\\Program Files (x86)\\Java", "C:\\Program Files\\Zulu", "C:\\Program Files\\BellSoft", "game_data"};
for (String r : roots) {
File dir = new File(r);
if (!dir.exists() || !dir.isDirectory()) continue;
File[] subs = dir.listFiles();
if (subs == null) continue;
for (File sub : subs) {
String n = sub.getName().toLowerCase();
if (n.contains("8") || n.contains("1.8")) {
File exe = new File(sub, "bin/java.exe");
if (exe.exists()) return exe.getAbsolutePath();
}
}
}
return null;
}
private void downloadAndRunGame(String verId, String verUrl, int loaderIdx, String nick, int ramMb) throws Exception {
HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
String verJson = client.send(HttpRequest.newBuilder(URI.create(verUrl)).build(), HttpResponse.BodyHandlers.ofString()).body();
File verDir = new File("game_data/versions/" + verId);
File natDir = new File("game_data/natives/" + verId);
verDir.mkdirs();
natDir.mkdirs();
File clientJar = new File(verDir, verId + ".jar");
int endJar = verJson.indexOf("/client.jar" + (char)34);
int startJar = endJar >= 0 ? verJson.lastIndexOf((char)34, endJar) : -1;
String clientUrl = (startJar >= 0 && endJar > startJar) ? verJson.substring(startJar + 1, endJar + 11) : null;
if (clientUrl != null && (!clientJar.exists() || clientJar.length() < 500000)) {
client.send(HttpRequest.newBuilder(URI.create(clientUrl)).build(), HttpResponse.BodyHandlers.ofFile(clientJar.toPath()));
}
int aIdx = verJson.indexOf((char)34 + "assetIndex" + (char)34);
String assetId = aIdx >= 0 ? extractVal(verJson, "id", aIdx) : "legacy";
String assetUrl = aIdx >= 0 ? extractVal(verJson, "url", aIdx) : null;
if (assetUrl != null) {
File idxFile = new File("game_data/assets/indexes/" + assetId + ".json");
if (!idxFile.exists() || idxFile.length() == 0) {
client.send(HttpRequest.newBuilder(URI.create(assetUrl)).build(), HttpResponse.BodyHandlers.ofFile(idxFile.toPath()));
}
if (idxFile.exists()) {
String idxJson = Files.readString(idxFile.toPath());
List<String> hashes = new ArrayList<>();
String hKey = (char)34 + "hash" + (char)34;
int hPos = 0;
while ((hPos = idxJson.indexOf(hKey, hPos)) >= 0) {
String h = extractVal(idxJson, "hash", hPos);
if (h != null && h.length() >= 40) hashes.add(h);
hPos += 6;
}
ExecutorService pool = Executors.newFixedThreadPool(24);
for (String h : hashes) {
File objF = new File("game_data/assets/objects/" + h.substring(0, 2) + "/" + h);
if (!objF.exists() || objF.length() == 0) {
pool.submit(() -> {
try {
objF.getParentFile().mkdirs();
client.send(HttpRequest.newBuilder(URI.create("https://resources.download.minecraft.net/" + h.substring(0, 2) + "/" + h)).build(), HttpResponse.BodyHandlers.ofFile(objF.toPath()));
} catch (Exception ignored) {}
});
}
}
pool.shutdown();
pool.awaitTermination(10, TimeUnit.MINUTES);
}
}
List<String> cp = new ArrayList<>();
cp.add(clientJar.getAbsolutePath());
int libPos = verJson.indexOf((char)34 + "libraries" + (char)34);
while (libPos > 0) {
int artPos = verJson.indexOf((char)34 + "artifact" + (char)34, libPos);
if (artPos < 0) break;
String path = extractVal(verJson, "path", artPos);
String url = extractVal(verJson, "url", artPos);
if (path == null || url == null) break;
libPos = verJson.indexOf(url, artPos) + url.length();
if (path.contains("linux") || path.contains("macos") || path.contains("osx")) continue;
File lf = new File("game_data/libraries/" + path);
if (!lf.exists() || lf.length() == 0) {
lf.getParentFile().mkdirs();
try { client.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofFile(lf.toPath())); } catch (Exception ignored) {}
}
if (lf.exists()) {
if (path.contains("natives-windows")) extractNatives(lf, natDir);
else if (!path.contains("natives")) cp.add(lf.getAbsolutePath());
}
}
String cleanJson = verJson.replace("$" + "{arch}", "64");
for (String suffix : new String[]{"-natives-windows.jar", "-natives-windows-64.jar"}) {
String target = suffix + (char)34;
int endUrl = 0;
while ((endUrl = cleanJson.indexOf(target, endUrl)) >= 0) {
int startUrl = cleanJson.lastIndexOf((char)34, endUrl);
if (startUrl >= 0) {
String nUrl = cleanJson.substring(startUrl + 1, endUrl + suffix.length());
if (nUrl.startsWith("http")) {
String fName = nUrl.substring(nUrl.lastIndexOf('/') + 1);
File nlf = new File("game_data/libraries/natives_cache/" + fName);
if (!nlf.exists() || nlf.length() == 0) {
nlf.getParentFile().mkdirs();
try { client.send(HttpRequest.newBuilder(URI.create(nUrl)).build(), HttpResponse.BodyHandlers.ofFile(nlf.toPath())); } catch (Exception ignored) {}
}
if (nlf.exists()) extractNatives(nlf, natDir);
}
}
endUrl += target.length();
}
}
String mainClass = extractVal(verJson, "mainClass", 0);
if (mainClass == null) mainClass = "net.minecraft.client.main.Main";
        boolean isModern = verId.startsWith("1.14") || verId.startsWith("1.15") || verId.startsWith("1.16") || verId.startsWith("1.17") || verId.startsWith("1.18") || verId.startsWith("1.19") || verId.startsWith("1.2") || verId.startsWith("2");
if ((loaderIdx == 0 || loaderIdx == 1 || loaderIdx == 2) && isModern) {
try {
String fabJson = client.send(HttpRequest.newBuilder(URI.create("https://meta.fabricmc.net/v2/versions/loader/" + verId)).build(), HttpResponse.BodyHandlers.ofString()).body();
String loaderVer = extractVal(fabJson, "version", fabJson.indexOf((char)34 + "loader" + (char)34));
if (loaderVer != null) {
String profJson = client.send(HttpRequest.newBuilder(URI.create("https://meta.fabricmc.net/v2/versions/loader/" + verId + "/" + loaderVer + "/profile/json")).build(), HttpResponse.BodyHandlers.ofString()).body();
String fabMain = extractVal(profJson, "mainClass", 0);
if (fabMain != null) mainClass = fabMain;
int fPos = profJson.indexOf((char)34 + "libraries" + (char)34);
while (fPos > 0) {
String name = extractVal(profJson, "name", fPos);
String baseUrl = extractVal(profJson, "url", fPos);
if (name == null) break;
fPos = profJson.indexOf(name, fPos) + name.length();
String[] pts = name.split(":");
if (pts.length == 3) {
String relPath = pts[0].replace('.', '/') + "/" + pts[1] + "/" + pts[2] + "/" + pts[1] + "-" + pts[2] + ".jar";
File flf = new File("game_data/libraries/" + relPath);
if (!flf.exists()) {
flf.getParentFile().mkdirs();
String dl = (baseUrl != null ? baseUrl : "https://maven.fabricmc.net/") + relPath;
try { client.send(HttpRequest.newBuilder(URI.create(dl)).build(), HttpResponse.BodyHandlers.ofFile(flf.toPath())); } catch (Exception ignored) {}
}
if (flf.exists()) cp.add(flf.getAbsolutePath());
}
}
}
} catch (Exception ignored) {}
}
boolean isLegacy = verId.matches("1\\.([0-9]|1[0-6])(\\.\\d+)?");
String javaBin = "java";
if (isLegacy) {
String j8 = ensureJava8();
if (j8 != null) javaBin = j8;
}
File instDir = new File("game_data/instances/" + verId);
instDir.mkdirs();
List<String> cmd = new ArrayList<>();
cmd.add(javaBin);
cmd.add("-Xmx" + ramMb + "M");
cmd.add("-Djava.library.path=" + natDir.getAbsolutePath());
cmd.add("-Dminecraft.applet.TargetDirectory=" + instDir.getAbsolutePath());
cmd.add("-cp");
cmd.add(String.join(File.pathSeparator, cp));
cmd.add(mainClass);
if (mainClass.contains("MinecraftApplet") || mainClass.endsWith(".Minecraft")) {
cmd.add(nick);
cmd.add("0");
} else {
cmd.add("--username"); cmd.add(nick);
cmd.add("--version"); cmd.add(verId);
cmd.add("--gameDir"); cmd.add(instDir.getAbsolutePath());
cmd.add("--assetsDir"); cmd.add(new File("game_data/assets").getAbsolutePath());
cmd.add("--assetIndex"); cmd.add(assetId);
cmd.add("--accessToken"); cmd.add("0");
cmd.add("--userType"); cmd.add("legacy");
cmd.add("--userProperties"); cmd.add("{}");
cmd.add("--uuid"); cmd.add("00000000-0000-0000-0000-000000000000");
}
ProcessBuilder pb = new ProcessBuilder(cmd);
pb.redirectErrorStream(true);
Process p = pb.start();
try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
String l;
while ((l = br.readLine()) != null) log(l);
}
p.waitFor();
}
private void loadConfig() {
File cfg = new File("launcher_config.properties");
if (!cfg.exists()) return;
try (FileInputStream fis = new FileInputStream(cfg)) {
Properties p = new Properties();
p.load(fis);
nickField.setText(p.getProperty("nick", ""));
int ram = Integer.parseInt(p.getProperty("ram", "4096"));
ramSlider.setValue(Math.max(1024, Math.min(16384, ram)));
savedVersion = p.getProperty("version", savedVersion);
savedLoaderIdx = Integer.parseInt(p.getProperty("loaderIdx", "0"));
isDarkTheme = Boolean.parseBoolean(p.getProperty("darkTheme", "true"));
isRuLang = Boolean.parseBoolean(p.getProperty("ruLang", "true")); langChosen = Boolean.parseBoolean(p.getProperty("langChosen", "false"));
} catch (Exception ignored) {}
}
private void saveConfig() {
try (FileOutputStream fos = new FileOutputStream("launcher_config.properties")) {
Properties p = new Properties();
p.setProperty("nick", nickField.getText().trim());
p.setProperty("ram", String.valueOf(ramSlider.getValue()));
p.setProperty("darkTheme", String.valueOf(isDarkTheme));
p.setProperty("ruLang", String.valueOf(isRuLang)); p.setProperty("langChosen", "true");
p.setProperty("loaderIdx", String.valueOf(Math.max(0, loaderBox.getSelectedIndex())));
if (versionBox.getSelectedItem() != null) p.setProperty("version", versionBox.getSelectedItem().toString());
p.store(fos, "MyFreshLauncher Config");
} catch (Exception ignored) {}
}
private void log(String s) {
SwingUtilities.invokeLater(() -> {
logArea.append(s + "\n");
logArea.setCaretPosition(logArea.getDocument().getLength());
});
}
private static void showLanguageDialogAndStart() {
        File cfg = new File("launcher_config.properties");
        boolean alreadyChosen = false;
        if (cfg.exists()) {
            try (FileInputStream fis = new FileInputStream(cfg)) {
                Properties p = new Properties();
                p.load(fis);
                alreadyChosen = Boolean.parseBoolean(p.getProperty("langChosen", "false"));
            } catch (Exception ignored) {}
        }

        if (alreadyChosen) {
            new MyLauncher().setVisible(true);
            return;
        }

        JFrame dlg = new JFrame("Language choice / Выбор языка");
        dlg.setSize(450, 275);
        dlg.setLocationRelativeTo(null);
        dlg.setResizable(false);
        dlg.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        Color bg = new Color(18, 20, 26);
        Color card = new Color(30, 34, 44);
        Color activeCol = new Color(64, 201, 128);

        JPanel root = new JPanel();
        root.setBackground(bg);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(new EmptyBorder(26, 28, 26, 28));

        JLabel title = new JLabel("Language choice / Выбор языка");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(new Color(240, 242, 248));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        final boolean[] selectedRu = {false};

        JPanel btnRow = new JPanel(new GridLayout(1, 2, 14, 0));
        btnRow.setBackground(bg);
        btnRow.setMaximumSize(new Dimension(380, 48));
        btnRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton enBtn = new JButton("English");
        JButton ruBtn = new JButton("Русский");
        JButton applyBtn = new JButton("Apply / Выбрать");

        for (JButton b : new JButton[]{enBtn, ruBtn}) {
            b.setFont(new Font("Segoe UI", Font.BOLD, 15));
            b.setFocusPainted(false);
            b.setCursor(new Cursor(Cursor.HAND_CURSOR));
            b.setForeground(Color.WHITE);
        }

        Runnable updateChoice = () -> {
            enBtn.setBackground(!selectedRu[0] ? activeCol : card);
            enBtn.setBorder(BorderFactory.createLineBorder(!selectedRu[0] ? activeCol : new Color(65, 72, 90), 2));
            ruBtn.setBackground(selectedRu[0] ? activeCol : card);
            ruBtn.setBorder(BorderFactory.createLineBorder(selectedRu[0] ? activeCol : new Color(65, 72, 90), 2));
            applyBtn.setText(selectedRu[0] ? "Выбрать" : "Apply");
        };

        enBtn.addActionListener(e -> { selectedRu[0] = false; updateChoice.run(); });
        ruBtn.addActionListener(e -> { selectedRu[0] = true; updateChoice.run(); });

        btnRow.add(enBtn);
        btnRow.add(ruBtn);

        applyBtn.setMaximumSize(new Dimension(380, 46));
        applyBtn.setPreferredSize(new Dimension(380, 46));
        applyBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        applyBtn.setBackground(new Color(45, 155, 98));
        applyBtn.setForeground(Color.WHITE);
        applyBtn.setFocusPainted(false);
        applyBtn.setBorderPainted(false);
        applyBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        applyBtn.setAlignmentX(Component.CENTER_ALIGNMENT);

        applyBtn.addActionListener(e -> {
            try {
                Properties p = new Properties();
                if (cfg.exists()) try (FileInputStream fis = new FileInputStream(cfg)) { p.load(fis); }
                p.setProperty("ruLang", String.valueOf(selectedRu[0]));
                p.setProperty("langChosen", "true");
                try (FileOutputStream fos = new FileOutputStream(cfg)) { p.store(fos, "MyFreshLauncher Config"); }
            } catch (Exception ignored) {}
            dlg.dispose();
            new MyLauncher().setVisible(true);
        });

        updateChoice.run();

        root.add(title);
        root.add(Box.createVerticalStrut(26));
        root.add(btnRow);
        root.add(Box.createVerticalStrut(22));
        root.add(applyBtn);

        dlg.setContentPane(root);
        dlg.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MyLauncher::showLanguageDialogAndStart);
    }
}