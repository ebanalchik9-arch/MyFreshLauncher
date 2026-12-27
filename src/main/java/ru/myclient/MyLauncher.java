package ru.myclient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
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
    private final JComboBox<String> loaderBox = new JComboBox<>(new String[]{
        "Fabric + FPS Boost (Sodium)",
        "Fabric (Для модов)",
        "Vanilla (Чистая)",
        "Forge (Ручной профиль)",
        "OptiFine (Ручной профиль)"
    });
    private final JSlider ramSlider = new JSlider(1024, 16384, 4096);
    private final JLabel ramLabel = new JLabel("Выделенная RAM: 4096 МБ (4.0 ГБ)");
    private final JLabel statusLabel = new JLabel("Загрузка списка версий Mojang...");
    private final JProgressBar progressBar = new JProgressBar(0, 100);
    private final JButton playButton = new JButton("ИГРАТЬ");
    private final JTextArea logArea = new JTextArea();

    private final List<List<String>> allVersions = new ArrayList<>();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private String savedVersion = "MyFreshClient 1.21.11 (Fabric + HUD)";
    private String savedLoader = "Fabric + FPS Boost (Sodium)";
    private boolean isDarkTheme = true;
    private ThemeSwitch themeSwitch; private JLabel themeLabel;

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
            setToolTipText("Переключить тему (Тёмная / Светлая)");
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
        setTitle("MyFreshLauncher Pro — Vanilla / Fabric / Forge / OptiFine");
        setSize(860, 540);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);
        setLayout(new BorderLayout());

        for (String d : new String[]{"run", "run/mods", "run/resourcepacks", "run/shaderpacks", "run/saves", "run/screenshots", "game_data/versions", "game_data/libraries", "game_data/natives", "game_data/assets/indexes", "game_data/assets/objects"}) {
            new File(d).mkdirs();
        }

        themeSwitch = new ThemeSwitch();
        add(buildSidebar(), BorderLayout.WEST);
        add(buildMainArea(), BorderLayout.CENTER);
        loadConfig();
        applyTheme();
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { saveConfig(); }
        });
                addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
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
        fetchVersionsAsync();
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

        if (themeSwitch != null) themeSwitch.repaint(); if (themeLabel != null) themeLabel.setText(isDarkTheme ? "Тёмная тема" : "Светлая тема");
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

        JLabel badge = new JLabel("CLIENT & LAUNCHER");
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);
        dimLabels.add(badge);

        side.add(logo);
        side.add(badge);
        side.add(Box.createVerticalStrut(28));

        side.add(navBtn("Главная / Играть", "play"));
        side.add(Box.createVerticalStrut(8));
        side.add(navBtn("Папки и Моды", "folders"));
        side.add(Box.createVerticalStrut(8));
        side.add(navBtn("Настройки Java", "settings"));
        side.add(Box.createVerticalStrut(8));
        side.add(navBtn("Консоль логов", "logs"));

        side.add(Box.createVerticalGlue());

        JPanel themeRow = new JPanel(new BorderLayout(8, 0));
        themeRow.setMaximumSize(new Dimension(180, 32));
        themeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidePanels.add(themeRow);

        themeLabel = new JLabel("Тёмная тема"); JLabel tLbl = themeLabel;
        tLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        dimLabels.add(tLbl);

        themeRow.add(tLbl, BorderLayout.WEST);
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
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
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
JLabel h1 = new JLabel("Профиль игрока и выбор ядра");
h1.setFont(new Font("Segoe UI", Font.BOLD, 20));
h1.setAlignmentX(Component.LEFT_ALIGNMENT);
mainLabels.add(h1);
JPanel card1 = createCard("Аккаунт (Оффлайн никнейм — пустое поле = случайный ник)");
nickField.setMaximumSize(new Dimension(688, 40));
nickField.setPreferredSize(new Dimension(688, 40));
nickField.setFont(new Font("Segoe UI", Font.BOLD, 15));
nickField.setAlignmentX(Component.LEFT_ALIGNMENT);
card1.add(nickField);
JPanel card2 = createCard("Версия игры (от 1.0 до новейших)");
versionBox.setMaximumSize(new Dimension(688, 40));
versionBox.setPreferredSize(new Dimension(688, 40));
versionBox.setFont(new Font("Segoe UI", Font.BOLD, 14));
versionBox.setAlignmentX(Component.LEFT_ALIGNMENT);
card2.add(versionBox);
JPanel card3 = createCard("Модификация / Загрузчик (FPS и Моды)");
loaderBox.setMaximumSize(new Dimension(688, 40));
loaderBox.setPreferredSize(new Dimension(688, 40));
loaderBox.setFont(new Font("Segoe UI", Font.BOLD, 14));
loaderBox.setAlignmentX(Component.LEFT_ALIGNMENT);
card3.add(loaderBox);
p.add(h1);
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
JLabel h1 = new JLabel("Директории клиента (.minecraft архитектура)");
h1.setFont(new Font("Segoe UI", Font.BOLD, 20));
h1.setAlignmentX(Component.LEFT_ALIGNMENT);
mainLabels.add(h1);
p.add(h1);
p.add(Box.createVerticalStrut(16));
String[][] dirs = {
{"Папка модов (mods)", "run/mods"},
{"Ресурспаки (resourcepacks)", "run/resourcepacks"},
{"Шейдеры (shaderpacks)", "run/shaderpacks"},
{"Сохранения миров (saves)", "run/saves"},
{"Скриншоты (screenshots)", "run/screenshots"},
{"Профили Forge / OptiFine (versions)", "game_data/versions"}
};
for (String[] d : dirs) {
JButton btn = new JButton("Открыть: " + d[0]);
btn.setMaximumSize(new Dimension(720, 42));
btn.setPreferredSize(new Dimension(720, 42));
btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
btn.setFocusPainted(false);
btn.setAlignmentX(Component.LEFT_ALIGNMENT);
btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
btn.addActionListener(e -> {
try { Desktop.getDesktop().open(new File(d[1])); } catch (Exception ex) { log("Ошибка: " + ex.getMessage()); }
});
cardButtons.add(btn);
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
JLabel h1 = new JLabel("Настройки производительности и памяти");
h1.setFont(new Font("Segoe UI", Font.BOLD, 20));
h1.setAlignmentX(Component.LEFT_ALIGNMENT);
mainLabels.add(h1);
JPanel card = createCard("Оперативная память (JVM Heap)");
ramLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
ramLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
ramSlider.setMajorTickSpacing(1024);
ramSlider.setMinorTickSpacing(512);
ramSlider.setSnapToTicks(true);
ramSlider.setMaximumSize(new Dimension(688, 40));
ramSlider.setAlignmentX(Component.LEFT_ALIGNMENT);
ramSlider.addChangeListener(e -> {
int mb = ramSlider.getValue();
ramLabel.setText("Выделенная RAM: " + mb + " МБ (" + String.format(Locale.US, "%.1f", mb / 1024.0) + " ГБ)");
});
card.add(ramLabel);
card.add(Box.createVerticalStrut(6));
card.add(ramSlider);
p.add(h1);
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
JButton copyBtn = new JButton("Скопировать весь лог");
copyBtn.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(logArea.getText()), null));
cardButtons.add(copyBtn);
p.add(copyBtn, BorderLayout.SOUTH);
return p;
}
private JPanel createCard(String title) {
JPanel card = new JPanel();
card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
card.setBorder(new EmptyBorder(12, 16, 12, 16));
card.setMaximumSize(new Dimension(720, 108));
card.setPreferredSize(new Dimension(720, 104));
card.setAlignmentX(Component.LEFT_ALIGNMENT);
cardPanels.add(card);
JLabel lbl = new JLabel(title);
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
loaderBox.setSelectedItem(savedLoader);
statusLabel.setText("Доступно версий: " + (allVersions.size() + 1) + " | Выбрано ядро: " + loaderBox.getSelectedItem());
});
} catch (Exception e) {
SwingUtilities.invokeLater(() -> {
versionBox.addItem("MyFreshClient 1.21.11 (Fabric + HUD)");
statusLabel.setText("Оффлайн-режим: доступна сборка 1.21.11");
});
}
}).start();
}
private void launchSelected() {
String nick = nickField.getText().trim();
if (nick.isEmpty()) nick = "Player_" + (1000 + new Random().nextInt(9000));
int ramMb = ramSlider.getValue();
String sel = (String) versionBox.getSelectedItem();
String loader = (String) loaderBox.getSelectedItem();
if (sel == null || loader == null) return;
saveConfig();
playButton.setEnabled(false);
progressBar.setIndeterminate(true);
statusLabel.setText("Подготовка " + sel + " [" + loader + "] для " + nick + "...");
final String fNick = nick;
new Thread(() -> {
try {
if (loader.contains("Sodium") && (sel.startsWith("MyFreshClient") || sel.matches("1\\.(1[4-9]|2\\d).*"))) {
ensureSodiumInstalled(sel.startsWith("MyFreshClient") ? "1.21.11" : sel);
}
if (sel.startsWith("MyFreshClient")) {
Files.writeString(Path.of("gradle.properties"), "org.gradle.jvmargs=-Xmx2G\norg.gradle.configuration-cache=false\nplayerNick=" + fNick + "\nplayerRam=" + ramMb + "M\n");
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
if (verUrl != null) downloadAndRunGame(sel, verUrl, loader, fNick, ramMb);
}
} catch (Exception ex) {
log("ОШИБКА: " + ex.getMessage());
} finally {
SwingUtilities.invokeLater(() -> {
playButton.setEnabled(true);
progressBar.setIndeterminate(false);
statusLabel.setText("Готов к запуску.");
});
}
}).start();
}
private void ensureSodiumInstalled(String mcVer) {
try {
File modsDir = new File("run/mods");
File[] existing = modsDir.listFiles((d, name) -> name.toLowerCase().contains("sodium") && name.contains(mcVer));
if (existing != null && existing.length > 0) return;
SwingUtilities.invokeLater(() -> statusLabel.setText("Скачивание мода оптимизации Sodium для " + mcVer + "..."));
HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
String json = client.send(HttpRequest.newBuilder(URI.create("https://api.modrinth.com/v2/project/sodium/version")).header("User-Agent", "MyFreshLauncher").build(), HttpResponse.BodyHandlers.ofString()).body();
int vIdx = json.indexOf((char)34 + mcVer + (char)34);
if (vIdx > 0) {
int urlPos = json.indexOf((char)34 + "url" + (char)34, vIdx);
String modUrl = extractVal(json, "url", urlPos - 2);
String fileName = extractVal(json, "filename", urlPos - 2);
if (modUrl != null && fileName != null && modUrl.endsWith(".jar")) {
client.send(HttpRequest.newBuilder(URI.create(modUrl)).build(), HttpResponse.BodyHandlers.ofFile(new File(modsDir, fileName).toPath()));
log("Установлен мод оптимизации: " + fileName);
}
}
} catch (Exception e) {
log("Не удалось авто-скачать Sodium: " + e.getMessage());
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
            SwingUtilities.invokeLater(() -> statusLabel.setText("Автоустановка Java 8 для старых версий (один раз)..."));
            log("Java 8 не найдена на ПК. Скачиваю портативную Eclipse Temurin JRE 8...");
            j8Dir.mkdirs();
            File zipFile = new File("game_data/jre8.zip");
            HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
            client.send(HttpRequest.newBuilder(URI.create("https://api.adoptium.net/v3/binary/latest/8/ga/windows/x64/jre/hotspot/normal/eclipse")).build(), HttpResponse.BodyHandlers.ofFile(zipFile.toPath()));

            log("Распаковка Java 8 в game_data/java8...");
            try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile))) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    String name = entry.getName();
                    int slash = name.indexOf('/');
                    if (slash < 0 || slash == name.length() - 1) continue;
                    String rel = name.substring(slash + 1);
                    File out = new File(j8Dir, rel);
                    if (entry.isDirectory()) {
                        out.mkdirs();
                    } else {
                        out.getParentFile().mkdirs();
                        Files.copy(zis, out.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
            zipFile.delete();
            if (j8Exe.exists()) {
                log("Java 8 успешно установлена: " + j8Exe.getAbsolutePath());
                return j8Exe.getAbsolutePath();
            }
        } catch (Exception e) {
            log("Ошибка автоустановки Java 8: " + e.getMessage());
        }
        return null;
    }

    private String findJava8() {
        String[] roots = {
            "C:\\Program Files\\Eclipse Adoptium",
            "C:\\Program Files\\Java",
            "C:\\Program Files (x86)\\Java",
            "C:\\Program Files\\Zulu",
            "C:\\Program Files\\BellSoft",
            "C:\\Program Files\\Amazon Corretto",
            "game_data", "game_data/java8"
        };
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

    private void downloadAndRunGame(String verId, String verUrl, String loader, String nick, int ramMb) throws Exception {
        log("=== Подготовка запуска версии " + verId + " ===");
        HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
        SwingUtilities.invokeLater(() -> statusLabel.setText("Загрузка профиля " + verId + "..."));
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
            SwingUtilities.invokeLater(() -> statusLabel.setText("Скачивание клиента " + verId + ".jar..."));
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
                SwingUtilities.invokeLater(() -> statusLabel.setText("Проверка звуков и ассетов (" + assetId + ")..."));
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
        SwingUtilities.invokeLater(() -> statusLabel.setText("Проверка библиотек для " + verId + "..."));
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

        boolean isModern = verId.matches("1\\.(1[4-9]|2\\d).*") || verId.matches("2[0-9]\\..*");
        if (loader.startsWith("Fabric") && isModern) {
            SwingUtilities.invokeLater(() -> statusLabel.setText("Подключение Fabric Loader для " + verId + "..."));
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
                    log("Fabric Loader " + loaderVer + " подключен к " + verId);
                }
} catch (Exception e) {
log("Fabric недоступен для " + verId + ", запуск Vanilla.");
}
}
boolean isLegacy = verId.matches("1\\.([0-9]|1[0-6])(\\.\\d+)?");
String javaBin = "java";
if (isLegacy) {
String j8 = ensureJava8();
if (j8 != null) {
javaBin = j8;
log("Используется Java 8: " + j8);
} else {
log("ВНИМАНИЕ: Java 8 не найдена! Пробуем системную Java...");
}
}
File instDir = isLegacy ? new File("game_data/instances/" + verId) : new File("run");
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
log("Запуск процесса: " + javaBin + " (Main: " + mainClass + ")");
SwingUtilities.invokeLater(() -> statusLabel.setText("Запуск Minecraft " + verId + "..."));
ProcessBuilder pb = new ProcessBuilder(cmd);
pb.redirectErrorStream(true);
Process p = pb.start();
try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
String l;
while ((l = br.readLine()) != null) log(l);
}
int code = p.waitFor();
log("Процесс игры завершился с кодом: " + code);
}private void loadConfig() {
File cfg = new File("launcher_config.properties");
if (!cfg.exists()) return;
try (FileInputStream fis = new FileInputStream(cfg)) {
Properties p = new Properties();
p.load(fis);
nickField.setText(p.getProperty("nick", ""));
int ram = Integer.parseInt(p.getProperty("ram", "4096"));
ramSlider.setValue(Math.max(1024, Math.min(16384, ram)));
ramLabel.setText("Выделенная RAM: " + ramSlider.getValue() + " МБ (" + String.format(Locale.US, "%.1f", ramSlider.getValue() / 1024.0) + " ГБ)");
savedVersion = p.getProperty("version", savedVersion);
savedLoader = p.getProperty("loader", savedLoader);
isDarkTheme = Boolean.parseBoolean(p.getProperty("darkTheme", "true"));
} catch (Exception ignored) {}
}
private void saveConfig() {
try (FileOutputStream fos = new FileOutputStream("launcher_config.properties")) {
Properties p = new Properties();
p.setProperty("nick", nickField.getText().trim());
p.setProperty("ram", String.valueOf(ramSlider.getValue()));
p.setProperty("darkTheme", String.valueOf(isDarkTheme));
if (versionBox.getSelectedItem() != null) p.setProperty("version", versionBox.getSelectedItem().toString());
if (loaderBox.getSelectedItem() != null) p.setProperty("loader", loaderBox.getSelectedItem().toString());
p.store(fos, "MyFreshLauncher Config");
} catch (Exception ignored) {}
}
private void log(String s) {
SwingUtilities.invokeLater(() -> {
logArea.append(s + "\n");
logArea.setCaretPosition(logArea.getDocument().getLength());
});
}
public static void main(String[] args) {
SwingUtilities.invokeLater(() -> new MyLauncher().setVisible(true));
}
}