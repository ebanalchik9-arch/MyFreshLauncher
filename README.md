# MyFreshLauncher Pro & MyFreshClient (1.21.11)

**[Русский](#русский) | [English](#english)**

---

## Русский

Лёгкий кастомный лаунчер для **Minecraft Java Edition** на Java (Swing) со встроенным клиентским модом на базе **Fabric 1.21.11**.

### Основные возможности

* **Поддержка всех версий Minecraft:** автоматическая загрузка официального манифеста версий Mojang (от `1.0` до новейших релизов) и многопоточная докачка ассетов.
* **Выбор ядра и оптимизация FPS:**
  * `Fabric + FPS Boost (Sodium)` — автоматическая установка Fabric Loader и мода Sodium для максимального FPS.
  * `Fabric (Для модов)` — чистый Fabric с поддержкой папки `run/mods`.
  * `Vanilla` — запуск оригинального клиента любой версии.
  * `Forge / OptiFine` — поддержка ручных профилей в `game_data/versions`.
* **Встроенный клиентский модуль (`MyFreshClient 1.21.11`):** кастомный HUD поверх игры с отображением FPS и текущих координат XYZ.
* **Offline-режим без аккаунта Microsoft:** ввод любого никнейма (или автоматическая генерация гостевого ника при пустом поле).
* **Гибкая настройка памяти:** удобный слайдер выделения оперативной памяти (RAM от 1 до 16 ГБ) с автоматическим сохранением настроек между запусками.
* **Быстрый доступ к директориям:** открытие папок `mods`, `resourcepacks`, `shaderpacks`, `saves` и `screenshots` в один клик, а также встроенная консоль логов.

### Требования

* **Windows 10 / 11**
* **Java Development Kit (JDK) 21** или новее

### Сборка и запуск

1. Склонируйте репозиторий или скачайте архив с кодом:
   ```bash
   git clone https://github.com/ebanalchik9-arch/MyFreshLauncher.git
   cd MyFreshLauncher
   ```
2. Скомпилируйте проект (при первом запуске Gradle автоматически скачает зависимости Fabric и Minecraft):
   ```powershell
   .\gradlew.bat compileJava
   ```
3. Запустите лаунчер без окна консоли двойным кликом по **OpenLauncher.bat** (или через терминал `.\OpenLauncher.bat`).

---

## English

A lightweight custom **Minecraft Java Edition** launcher built with Java (Swing) featuring an integrated **Fabric 1.21.11** client-side mod.

### Key Features

* **All Minecraft Versions Supported:** automatically fetches the official Mojang version manifest (from `1.0` up to the latest releases) with multi-threaded asset downloading.
* **Mod Loader & FPS Optimization Selector:**
  * `Fabric + FPS Boost (Sodium)` — automatically installs Fabric Loader and the Sodium mod for maximum FPS.
  * `Fabric (Для модов)` — clean Fabric setup with full `run/mods` folder support.
  * `Vanilla` — launches the unmodified client for any selected version.
  * `Forge / OptiFine` — supports manual profiles placed in `game_data/versions`.
* **Built-in Client Mod (`MyFreshClient 1.21.11`):** renders a clean custom in-game HUD displaying real-time FPS and XYZ coordinates.
* **Offline Mode (No Microsoft Account Required):** play with any custom nickname (or auto-generate a random guest username when left blank).
* **Memory Management:** intuitive RAM allocation slider (1 GB to 16 GB) with automatic local config persistence between sessions.
* **Quick Directory Access & Console:** one-click access to `mods`, `resourcepacks`, `shaderpacks`, `saves`, and `screenshots`, plus a built-in live log console.

### Requirements

* **Windows 10 / 11**
* **Java Development Kit (JDK) 21** or higher

### Build & Run

1. Clone the repository or download the source archive:
   ```bash
   git clone https://github.com/ebanalchik9-arch/MyFreshLauncher.git
   cd MyFreshLauncher
   ```
2. Compile the project (Gradle will automatically fetch Fabric and Minecraft dependencies on the first run):
   ```powershell
   .\gradlew.bat compileJava
   ```
3. Launch the GUI without a console window by double-clicking **OpenLauncher.bat** (or running `.\OpenLauncher.bat` in PowerShell).