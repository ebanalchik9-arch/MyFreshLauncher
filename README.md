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
* **Гибкая настройка памяти:** слайдер выделения оперативной памяти (RAM от 1 до 16 ГБ) с автоматическим сохранением настроек.
* **Быстрый доступ к директориям:** открытие папок `mods`, `resourcepacks`, `shaderpacks`, `saves` и `screenshots` в один клик, а также встроенная консоль логов.

---

### Подробная инструкция по установке и компиляции (Windows)

#### Шаг 1. Установите Java 21 (если ещё не установлена)
Для работы лаунчера и Minecraft 1.21+ требуется **JDK 21** (или новее).
1. Откройте любой терминал **PowerShell** (нажмите `Win + X` → **Терминал** или **Windows PowerShell**) и выполните:
   ```powershell
   winget install --id EclipseAdoptium.Temurin.21.JDK -e
   ```
2. После установки **обязательно закройте и откройте терминал заново**, чтобы система распознала команду `java`.

#### Шаг 2. Скачайте исходный код проекта
* **Вариант А (через архив ZIP — проще всего):**
  1. Нажмите зелёную кнопку **`<> Code`** вверху этой страницы → **`Download ZIP`**.
  2. Распакуйте архив в удобную папку (например, `C:\Games\MyFreshLauncher`).
* **Вариант Б (через Git):**
  ```powershell
  git clone https://github.com/ebanalchik9-arch/MyFreshLauncher.git
  cd MyFreshLauncher
  ```

#### Шаг 3. Откройте терминал именно внутри папки проекта
Компилировать проект нужно **в корневой папке**, где лежат файлы `build.gradle`, `gradlew.bat` и `OpenLauncher.bat`:
1. Откройте папку `MyFreshLauncher` в Проводнике Windows.
2. Кликните мышкой по пустому месту в **адресной строке сверху** (где написан путь к папке), введите `powershell` и нажмите **Enter** — откроется окно терминала сразу с правильным путём (`PS C:\...\MyFreshLauncher>`).

#### Шаг 4. Скомпилируйте проект и запустите лаунчер
1. В открывшемся окне PowerShell введите команду компиляции (при первом запуске Gradle сам скачает ядро Minecraft и библиотеки Fabric, это займёт 1–3 минуты):
   ```powershell
   .\gradlew.bat compileJava
   ```
2. Дождитесь зелёной надписи **`BUILD SUCCESSFUL`**.
3. Запустите лаунчер двойным кликом по файлу **`OpenLauncher.bat`** в папке проекта (или вынесите его ярлык на Рабочий стол). Чёрное окно консоли при запуске открываться не будет.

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

---

### Step-by-Step Build & Run Guide (Windows)

#### Step 1. Install Java 21 (if not installed)
**JDK 21** (or newer) is required to compile and run the launcher and Minecraft 1.21+.
1. Open **PowerShell** (`Win + X` → **Terminal** / **PowerShell**) and run:
   ```powershell
   winget install --id EclipseAdoptium.Temurin.21.JDK -e
   ```
2. **Restart your terminal** after installation so Windows recognizes the `java` command.

#### Step 2. Download the Source Code
* **Option A (Download ZIP):**
  1. Click the green **`<> Code`** button at the top of this page → **`Download ZIP`**.
  2. Extract the archive to a folder (for example, `C:\Games\MyFreshLauncher`).
* **Option B (Git Clone):**
  ```powershell
  git clone https://github.com/ebanalchik9-arch/MyFreshLauncher.git
  cd MyFreshLauncher
  ```

#### Step 3. Open PowerShell Inside the Project Folder
You must run the build command **inside the root project folder** (where `build.gradle`, `gradlew.bat`, and `OpenLauncher.bat` are located):
1. Open the extracted `MyFreshLauncher` folder in Windows File Explorer.
2. Click the **address bar at the top**, type `powershell`, and press **Enter**. This opens PowerShell directly inside the project directory (`PS C:\...\MyFreshLauncher>`).

#### Step 4. Compile and Launch
1. In the PowerShell window, run the build command (on the first run, Gradle will automatically download Minecraft and Fabric dependencies — this takes 1–3 minutes):
   ```powershell
   .\gradlew.bat compileJava
   ```
2. Wait until you see **`BUILD SUCCESSFUL`**.
3. Double-click **`OpenLauncher.bat`** in the project folder (or create a desktop shortcut for it) to start the launcher without a console window.