# MyFreshLauncher Pro & MyFreshClient (1.21.11)

**[Русский](#русский) | [English](#english)**

---

## Русский

Лёгкий кастомный лаунчер для **Minecraft Java Edition** на Java (Swing) со встроенным клиентским модом на базе **Fabric 1.21.11**.

### Основные возможности

* **Полностью автономный запуск (Zero-Setup):** лаунчер сам проверяет наличие **Java 21** (и **Java 8** для старых версий `1.0` – `1.16.5`) и при необходимости автоматически скачивает портативные версии без установки в систему.
* **Двуязычный интерфейс (RU / EN) и темы:** стартовое окно выбора языка, мгновенное переключение на русский/английский в боковой панели и плавная 60 FPS анимация смены тёмной и светлой темы.
* **Поддержка всех версий Minecraft:** автоматическая загрузка официального манифеста версий Mojang (от `1.0` до новейших релизов) и многопоточная докачка ассетов.
* **Выбор ядра и оптимизация FPS:**
  * `Fabric + FPS Boost (Sodium)` — автоматическая установка Fabric Loader и совместимой версии мода Sodium для максимального FPS.
  * `Fabric (Для модов)` — чистый Fabric с поддержкой папки `run/mods`.
  * `Vanilla (Чистая)` — запуск оригинального клиента любой версии.
  * `Forge / OptiFine` — поддержка ручных профилей в `game_data/versions`.
* **Встроенный клиентский модуль (`MyFreshClient 1.21.11`):** кастомный HUD поверх игры с отображением FPS и текущих координат XYZ.
* **Offline-режим и автосохранение:** ввод любого никнейма (или генерация случайного гостевого ника), настройка RAM и автоматическое сохранение всех параметров.

### Установка и запуск (Windows)

1. Нажмите зелёную кнопку **`<> Code`** вверху страницы → **`Download ZIP`** и распакуйте архив в любую папку (например, `C:\Games\MyFreshLauncher`).
2. Запустите файл **`OpenLauncher.bat`** двойным кликом:
   * При первом запуске он автоматически скачает портативную Java 21 (если её нет на ПК) и скомпилирует лаунчер (займёт 1–2 минуты).
   * Все последующие запуски будут происходить мгновенно без окна консоли.

---

## English

A lightweight custom **Minecraft Java Edition** launcher built with Java (Swing) featuring an integrated **Fabric 1.21.11** client-side mod.

### Key Features

* **Zero-Setup Automatic Java:** automatically detects or downloads portable **Java 21** (and **Java 8** for legacy versions `1.0` – `1.16.5`) locally without requiring manual installation.
* **Bilingual UI (EN / RU) & Animated Themes:** startup language selection dialog, instant sidebar language toggle, and smooth 60 FPS dark/light theme transitions.
* **All Minecraft Versions Supported:** automatically fetches the official Mojang version manifest (from `1.0` up to the latest releases) with multi-threaded asset downloading.
* **Mod Loader & FPS Optimization Selector:**
  * `Fabric + FPS Boost (Sodium)` — automatically installs Fabric Loader and a matching Sodium build for maximum FPS.
  * `Fabric (Modded)` — clean Fabric setup with full `run/mods` folder support.
  * `Vanilla (Unmodified)` — launches the unmodified client for any selected version.
  * `Forge / OptiFine` — supports manual profiles placed in `game_data/versions`.
* **Built-in Client Mod (`MyFreshClient 1.21.11`):** renders a clean custom in-game HUD displaying real-time FPS and XYZ coordinates.
* **Offline Mode & Auto-Save:** play with any custom username (or auto-generated guest name), adjust RAM allocation, and keep all settings saved automatically.

### Installation & Run (Windows)

1. Click the green **`<> Code`** button at the top of this page → **`Download ZIP`** and extract it to any folder (e.g., `C:\Games\MyFreshLauncher`).
2. Double-click **`OpenLauncher.bat`**:
   * On the first run, it will automatically fetch portable Java 21 (if not installed) and compile the launcher (takes 1–2 minutes).
   * Every subsequent launch opens the GUI immediately without a console window.