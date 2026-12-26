package ru.myclient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class MyLauncher extends JFrame {
    private final JTextField nickField = new JTextField("");
    private final JComboBox<String> versionBox = new JComboBox<>();
    private final JSlider ramSlider = new JSlider(1024, 16384, 4096);
    private final JLabel ramLabel = new JLabel("Выделенная RAM: 4096 МБ (4.0 ГБ)");
    private final JLabel statusLabel = new JLabel("Загрузка списка версий Mojang...");
    private final JProgressBar progressBar = new JProgressBar(0, 100);
    private final JButton playButton = new JButton("ИГРАТЬ");
    private final JTextArea logArea = new JTextArea();

    private final List<List<String>> allVersions = new ArrayList<>();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);

    private static final Color BG_DARK = new Color(18, 20, 26);
    private static final Color BG_SIDEBAR = new Color(24, 27, 35);
    private static final Color BG_CARD = new Color(30, 34, 44);
    private static final Color ACCENT = new Color(64, 201, 128);
    private static final Color TEXT_MAIN = new Color(240, 242, 248);
    private static final Color TEXT_DIM = new Color(145, 152, 170);

    public MyLauncher() {
        setTitle("MyFreshLauncher Pro — Все версии (1.0 — 26.x)");
        setSize(860, 520);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);
        setLayout(new BorderLayout());

        for (String d : new String[]{"run", "run/mods", "run/resourcepacks", "run/shaderpacks", "run/saves", "run/screenshots", "game_data/versions", "game_data/libraries", "game_data/natives", "game_data/assets/indexes", "game_data/assets/objects"}) {
            new File(d).mkdirs();
        }

        add(buildSidebar(), BorderLayout.WEST);
        add(buildMainArea(), BorderLayout.CENTER);
        loadConfig(); addWindowListener(new java.awt.event.WindowAdapter() { public void windowClosing(java.awt.event.WindowEvent e) { saveConfig(); } }); fetchVersionsAsync();
    }

    private JPanel buildSidebar() {
        JPanel side = new JPanel();
        side.setPreferredSize(new Dimension(210, 520));
        side.setBackground(BG_SIDEBAR);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(new EmptyBorder(22, 16, 22, 16));

        JLabel logo = new JLabel("MYFRESH");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 24));
        logo.setForeground(ACCENT);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel badge = new JLabel("CLIENT & LAUNCHER");
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setForeground(TEXT_DIM);
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);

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
        JLabel verInfo = new JLabel("Ядро: Fabric 1.21.11 + Mojang");
        verInfo.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        verInfo.setForeground(TEXT_DIM);
        side.add(verInfo);
        return side;
    }

    private JButton navBtn(String text, String page) {
        JButton b = new JButton(text);
        b.setMaximumSize(new Dimension(180, 40));
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(TEXT_MAIN);
        b.setBackground(BG_CARD);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(8, 14, 8, 14));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> cardLayout.show(contentPanel, page));
        return b;
    }

    private JPanel buildMainArea() {
        contentPanel.setBackground(BG_DARK);
        contentPanel.add(buildPlayPage(), "play");
        contentPanel.add(buildFoldersPage(), "folders");
        contentPanel.add(buildSettingsPage(), "settings");
        contentPanel.add(buildLogsPage(), "logs");

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(BG_DARK);
        wrapper.add(contentPanel, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(12, 6));
        bottom.setBackground(BG_SIDEBAR);
        bottom.setBorder(new EmptyBorder(12, 20, 12, 20));

        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(TEXT_DIM);

        progressBar.setPreferredSize(new Dimension(600, 6));
        progressBar.setForeground(ACCENT);
        progressBar.setBackground(BG_DARK);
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
        p.setBackground(BG_DARK);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        JLabel h1 = new JLabel("Профиль игрока и выбор версии");
        h1.setFont(new Font("Segoe UI", Font.BOLD, 20));
        h1.setForeground(TEXT_MAIN);

        JPanel card1 = createCard("Аккаунт (Offline / Пиратский вход без Microsoft)");
        nickField.setMaximumSize(new Dimension(560, 38));
        nickField.setFont(new Font("Segoe UI", Font.BOLD, 15));
        nickField.setBackground(BG_DARK);
        nickField.setForeground(TEXT_MAIN);
        nickField.setCaretColor(Color.WHITE);
        nickField.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(60, 66, 85)), new EmptyBorder(5, 10, 5, 10)));
        card1.add(nickField);

        JPanel card2 = createCard("Версия игры (от 1.0 до новейших + Fabric 1.21.11)");
        versionBox.setMaximumSize(new Dimension(560, 40));
        versionBox.setFont(new Font("Segoe UI", Font.BOLD, 14));
        versionBox.setBackground(BG_DARK);
        versionBox.setForeground(TEXT_MAIN);
        card2.add(versionBox);

        p.add(h1);
        p.add(Box.createVerticalStrut(18));
        p.add(card1);
        p.add(Box.createVerticalStrut(16));
        p.add(card2);
        return p;
    }

    private JPanel buildFoldersPage() {
        JPanel p = new JPanel();
        p.setBackground(BG_DARK);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        JLabel h1 = new JLabel("Директории клиента (.minecraft архитектура)");
        h1.setFont(new Font("Segoe UI", Font.BOLD, 20));
        h1.setForeground(TEXT_MAIN);
        p.add(h1);
        p.add(Box.createVerticalStrut(16));

        String[][] dirs = {
            {"Папка модов (mods)", "run/mods"},
            {"Ресурспаки (resourcepacks)", "run/resourcepacks"},
            {"Шейдеры (shaderpacks)", "run/shaderpacks"},
            {"Сохранения миров (saves)", "run/saves"},
            {"Скриншоты (screenshots)", "run/screenshots"}
        };
        for (String[] d : dirs) {
            JButton btn = new JButton("Открыть: " + d[0]);
            btn.setMaximumSize(new Dimension(560, 42));
            btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
            btn.setBackground(BG_CARD);
            btn.setForeground(TEXT_MAIN);
            btn.setFocusPainted(false);
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btn.addActionListener(e -> {
                try { Desktop.getDesktop().open(new File(d[1])); } catch (Exception ex) { log("Ошибка: " + ex.getMessage()); }
            });
            p.add(btn);
            p.add(Box.createVerticalStrut(10));
        }
        return p;
    }

    private JPanel buildSettingsPage() {
        JPanel p = new JPanel();
        p.setBackground(BG_DARK);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        JLabel h1 = new JLabel("Настройки производительности и памяти");
        h1.setFont(new Font("Segoe UI", Font.BOLD, 20));
        h1.setForeground(TEXT_MAIN);

        JPanel card = createCard("Оперативная память (JVM Heap)");
        ramLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        ramLabel.setForeground(ACCENT);

        ramSlider.setMajorTickSpacing(1024);
        ramSlider.setMinorTickSpacing(512);
        ramSlider.setSnapToTicks(true);
        ramSlider.setBackground(BG_CARD);
        ramSlider.setMaximumSize(new Dimension(560, 40));
        ramSlider.addChangeListener(e -> {
int mb = ramSlider.getValue();
ramLabel.setText("Выделенная RAM: " + mb + " МБ (" + String.format(Locale.US, "%.1f", mb / 1024.0) + " ГБ)");
});
card.add(ramLabel);
card.add(Box.createVerticalStrut(8));
card.add(ramSlider);
p.add(h1);
p.add(Box.createVerticalStrut(18));
p.add(card);
return p;
}
private JPanel buildLogsPage() {
JPanel p = new JPanel(new BorderLayout());
p.setBackground(BG_DARK);
p.setBorder(new EmptyBorder(20, 24, 20, 24));
logArea.setEditable(false); logArea.setLineWrap(true); logArea.setWrapStyleWord(true);
logArea.setBackground(new Color(12, 14, 18));
logArea.setForeground(new Color(180, 230, 190));
logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
p.add(new JScrollPane(logArea), BorderLayout.CENTER); JButton copyBtn = new JButton("Скопировать весь лог"); copyBtn.addActionListener(e -> java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new java.awt.datatransfer.StringSelection(logArea.getText()), null)); p.add(copyBtn, BorderLayout.SOUTH);
return p;
}
private JPanel createCard(String title) {
JPanel card = new JPanel();
card.setBackground(BG_CARD);
card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
card.setBorder(new EmptyBorder(16, 18, 16, 18));
card.setMaximumSize(new Dimension(600, 120));
JLabel lbl = new JLabel(title);
lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
lbl.setForeground(TEXT_DIM);
card.add(lbl);
card.add(Box.createVerticalStrut(10));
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
if ("release".equals(type)) {
allVersions.add(List.of(id, type, url));
}
idx = json.indexOf(url, idx) + url.length();
}
SwingUtilities.invokeLater(() -> {
versionBox.removeAllItems();
versionBox.addItem("MyFreshClient 1.21.11 (Fabric + HUD)");
for (List<String> v : allVersions) {
versionBox.addItem(v.get(0));
}
versionBox.setSelectedItem(savedVersion); statusLabel.setText("Доступно версий: " + (allVersions.size() + 1) + " (от 1.0 до новейших)");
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
if (nick.isEmpty()) nick = "Player_" + (1000 + new java.util.Random().nextInt(9000));
int ramMb = ramSlider.getValue();
String sel = (String) versionBox.getSelectedItem(); saveConfig();
if (sel == null) return;
playButton.setEnabled(false);
progressBar.setIndeterminate(true);
statusLabel.setText("Запуск " + sel + " для " + nick + "...");
final String fNick = nick;
new Thread(() -> {
try {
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
if (verUrl != null) downloadAndRunVanilla(sel, verUrl, fNick, ramMb);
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
private void extractNatives(File jarFile, File nativesDir) {
try (ZipInputStream zis = new ZipInputStream(new FileInputStream(jarFile))) {
ZipEntry entry;
while ((entry = zis.getNextEntry()) != null) {
if (!entry.isDirectory() && entry.getName().endsWith(".dll")) {
String name = new File(entry.getName()).getName();
File out = new File(nativesDir, name);
if (!out.exists()) {
Files.copy(zis, out.toPath(), StandardCopyOption.REPLACE_EXISTING);
}
}
}
} catch (Exception ignored) {}
}
private void downloadAndRunVanilla(String verId, String verUrl, String nick, int ramMb) throws Exception {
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
                SwingUtilities.invokeLater(() -> statusLabel.setText("Загрузка звуков и ассетов (" + assetId + ")..."));
                String idxJson = Files.readString(idxFile.toPath());
                List<String> hashes = new ArrayList<>();
                String hKey = (char)34 + "hash" + (char)34;
                int hPos = 0;
                while ((hPos = idxJson.indexOf(hKey, hPos)) >= 0) {
                    String h = extractVal(idxJson, "hash", hPos);
                    if (h != null && h.length() >= 40) hashes.add(h);
                    hPos += 6;
                }
                log("Найдено ассетов для проверки: " + hashes.size());
                java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(24);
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
                pool.awaitTermination(10, java.util.concurrent.TimeUnit.MINUTES);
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

        String mainClass = extractVal(verJson, "mainClass", 0);
        if (mainClass == null) mainClass = "net.minecraft.client.main.Main";

        SwingUtilities.invokeLater(() -> statusLabel.setText("Запуск Minecraft " + verId + "..."));
        List<String> cmd = List.of(
            "java", "-Xmx" + ramMb + "M", "-javaagent:" + new File("game_data/authlib-injector.jar").getAbsolutePath() + "=https://authserver.ely.by/api/authlib-injector", "-Djava.library.path=" + natDir.getAbsolutePath(),
            "-cp", String.join(File.pathSeparator, cp), mainClass,
            "--username", nick, "--version", verId, "--gameDir", "run",
            "--assetsDir", "game_data/assets", "--assetIndex", assetId,
            "--accessToken", "0", "--userType", "legacy"
        );
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String l;
            while ((l = br.readLine()) != null) log(l);
        }
        p.waitFor();
    }

    private void log(String s) {
SwingUtilities.invokeLater(() -> {
logArea.append(s + "\n");
logArea.setCaretPosition(logArea.getDocument().getLength());
});
}
    private String savedVersion = "MyFreshClient 1.21.11 (Fabric + HUD)";

    private void loadConfig() {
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
        } catch (Exception ignored) {}
    }

    private void saveConfig() {
        try (FileOutputStream fos = new FileOutputStream("launcher_config.properties")) {
            Properties p = new Properties();
            p.setProperty("nick", nickField.getText().trim());
            p.setProperty("ram", String.valueOf(ramSlider.getValue()));
            if (versionBox.getSelectedItem() != null) {
                p.setProperty("version", versionBox.getSelectedItem().toString());
            }
            p.store(fos, "MyFreshLauncher Config");
        } catch (Exception ignored) {}
    }

    public static void main(String[] args) {
SwingUtilities.invokeLater(() -> new MyLauncher().setVisible(true));
}
}