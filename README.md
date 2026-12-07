<p align="center">
  <img src="docs/logo.png" alt="OpenCheatBreaker Forge" width="160">
</p>

<h1 align="center">OpenCheatBreaker-Forge (1.8.9)</h1>

<p align="center">
  <a href="#中文说明">简体中文</a> · <a href="#english">English</a> · <a href="https://github.com/Finch0714/OpenCheatbreaker-Forge/releases">Releases</a>
</p>

<p align="center">
  Minecraft Forge 1.8.9 port of <a href="https://github.com/GzSakura1338/OpenCheatBreaker">OpenCheatBreaker</a> — preserving the original Right-Shift UI, HUD editor, themes, and profiles, expanded with 48 built-in PvP/HUD/utility modules and clean custom-mod extensibility.
</p>

---

<a id="中文说明"></a>

## 简体中文

**OpenCheatBreaker-Forge** 是 [OpenCheatBreaker](https://github.com/GzSakura1338/OpenCheatBreaker)（Minecraft 1.8.9）的 **Forge 移植与增强版**。它在标准 Forge 1.8.9 环境下完整保留了原版右 Shift 模组界面（`ModsScreen`）、拖拽式 HUD 编辑器、主题与配置档系统，同时补齐了大量 PvP 手感、视觉与实用模块，可与 OptiFine、Patcher 等其他 Forge 模组共存。

### ✨ 核心特性

- **原汁原味的右 Shift 界面**：按 **Right Shift** 打开原版 CheatBreaker 模组菜单、HUD 拖拽定位、主题切换与配置档管理（按键可在 `CheatBreaker Settings → Open Mods Screen Keybind` 修改，配置保存于 `config/cheatbreaker-client-1.8.9-forge/`）。
- **48 个内置模组**（另含试玩模式专用 `Demo Timer`）：
  - **战斗与手感**：`Animations`（1.7 旧版防砍/吃喝/潜行/受击/附魔光效）、`Perspective (FreeLook)`（自由视角）、`Hit Color`（自定义受击颜色）、`Hurt Cam`（受击抖动调节/关闭）、`Particles`（暴击与锋利粒子倍率）、`Hitboxes`（自定义 F3+B 碰撞箱/视线/眼高）、`Cooldowns`（技能与末影珍珠冷却）。
  - **视觉与舒适度**：`Environment Changer`（本地锁时间与天气）、`Enchantment Glint`（自定义附魔光效与 Shiny Pots）、`Nametag`（F5 自显名牌与样式定制）、`Item Physics`（掉落物贴地物理）、`Fullbright`（一键全亮且自动恢复原伽马）、`Zoom`（默认 `C` 键，平滑缩放 + 滚轮调焦 + 平滑镜头）、`FOV Changer`、`View Bobbing`、`Pack Tweaks`、`Block Overlay`、`GUI Blur`（菜单背景动态模糊）。
  - **增强版 HUD**：
    - `Potion Effects`：支持**铺满整行文字与图标背后的半透明长方形倒计时背景条**（按药水效果自动配色，随剩余时间平滑缩短，可调透明度）。
    - `Direction HUD`：罗盘方向显示，已打通 **Zans Minimap** 激活路标联动。
    - `Zans Minimap`：完整地形小地图、设置界面、路标管理与 3D 世界光柱路标。
    - 以及 `Armor Status`、`Boss Bar`、`Chat`、`Clock`、`Coordinates`、`CPS`、`Crosshair`、`Date`、`FPS`（含最低帧）、`Keystrokes`、`Memory Usage`、`Pack Display`、`Ping`、`Player List`、`Playtime`、`Potion Counter`、`Reach Display`、`Saturation`、`Scoreboard`、`Server Address`、`SPS`、`Titles`、`TNT Timer`、`Toggle Sprint`、`Window Size`。
  - **实用工具**：
    - `Nick Hider`（高级版）：支持**全局替换**与**匹配规则替换**他人名字，以及输入**正版玩家名自动从 Mojang API 拉取并替换皮肤**（支持全局与匹配规则，同步覆盖 3D 模型与 Tab 头像）。
    - `Hypixel Collection`：AutoTip、AutoGG / AutoGL / AutoWB、AutoFriend、Bed Wars 极限血条、聊天过滤、Levelhead。
    - `Auto Text`：快捷键/鼠标键聊天与指令宏。

### 📦 安装使用

1. 安装 **Minecraft 1.8.9** 与 **Forge 11.15.1.2318**（或兼容的 1.8.9 Forge 版本）。
2. 前往 [Releases](https://github.com/Finch0714/OpenCheatbreaker-Forge/releases) 下载最新的 `OpenCheatBreaker-Forge-1.8.9.jar`。
3. 将 JAR 放入 `.minecraft/mods/` 目录启动游戏即可。
4. 进入世界后按 **Right Shift** 打开模组菜单。

> [!NOTE]
> 本项目为纯开源 Forge 客户端模组，不包含当年官方闭源客户端的防注入或反作弊组件；在部分服务器（如 Hypixel）使用 FreeLook 等模块时请遵守服务器规则。

### 🛠️ 从源码构建（Forge 版）

Forge 工程位于独立的 `forge/` 子目录，使用 **JDK 8** 与自带 Gradle Wrapper：

```powershell
cd forge
# 可选：指定 Gradle 缓存目录
$env:GRADLE_USER_HOME = 'I:\gradle-home'

# 首次构建（在线拉取依赖）
.\gradlew.bat --no-daemon build

# 已有本地缓存时可离线构建
.\gradlew.bat --offline --no-daemon build

# 开发环境直接启动客户端测试
.\gradlew.bat runClient
```

Linux / macOS 请将 `.\gradlew.bat` 替换为 `./gradlew`。编译与重混淆后的成品 JAR 输出在 `forge/build/libs/OpenCheatBreaker-Forge-1.8.9.jar`。

### 🧩 添加自定义模组

- **Forge 独占 HUD 模组**：在 `forge/src/main/java/` 下新建类并继承 `AbstractBackgroundHudMod`（可参考 `WindowSizeMod`），然后在 `forge/src/main/java/com/cheatbreaker/client/mod/ModManager.java` 的 `registerCustomMods()` 中加入 `this.abstractModList.add(new YourMod());`，菜单开关、拖拽定位与配置档会自动接管。
- **双端共享模组**：将源码放在根目录 `src/main/java/` 下，加入 `forge/build.gradle` 的 `sharedClientSources` 列表，并在两边 `ModManager` 中注册。

---

<a id="english"></a>

## English

**OpenCheatBreaker-Forge** is a **Minecraft 1.8.9 Forge port and feature expansion** of [OpenCheatBreaker](https://github.com/GzSakura1338/OpenCheatBreaker). It keeps the authentic Right-Shift `ModsScreen`, HUD drag editor, themes, and profiles running cleanly inside standard Forge 1.8.9 alongside other Forge mods (such as OptiFine and Patcher).

### ✨ Highlights

- **Original Right-Shift UI**: Press **Right Shift** in-game to open the original CheatBreaker mod menu, HUD editor, theme manager, and profiles (keybind configurable under `CheatBreaker Settings → Open Mods Screen Keybind`; configs saved to `config/cheatbreaker-client-1.8.9-forge/`).
- **48 Built-in Modules** (plus `Demo Timer` in demo mode):
  - **Combat & Feel**: `Animations` (1.7 legacy item use, sneaking, glint, hit tint, health bar), `Perspective (FreeLook)`, `Hit Color`, `Hurt Cam`, `Particles`, `Hitboxes`, and `Cooldowns`.
  - **Visuals & QoL**: `Environment Changer` (client-side time & weather), `Enchantment Glint` (with Shiny Pots), `Nametag` (including F5 self-nametag), `Item Physics`, `Fullbright` (restores original gamma on disable/exit), `Zoom` (default `C`, smooth FOV + scroll zoom + smooth camera), `FOV Changer`, `View Bobbing`, `Pack Tweaks`, `Block Overlay`, and `GUI Blur`.
  - **Enhanced HUDs**:
    - `Potion Effects`: translucent shrinking rectangular background duration bars behind each effect's icon and text with per-effect colors and adjustable opacity.
    - `Direction HUD`: compass & yaw display linked to active **Zans Minimap** waypoints.
    - `Zans Minimap`: terrain minimap, settings, waypoint manager, and 3D world waypoint beacons.
    - Plus `Armor Status`, `Boss Bar`, `Chat`, `Clock`, `Coordinates`, `CPS`, `Crosshair`, `Date`, `FPS` (with minimum FPS), `Keystrokes`, `Memory Usage`, `Pack Display`, `Ping`, `Player List`, `Playtime`, `Potion Counter`, `Reach Display`, `Saturation`, `Scoreboard`, `Server Address`, `SPS`, `Titles`, `TNT Timer`, `Toggle Sprint`, and `Window Size`.
  - **Utilities**:
    - `Nick Hider` (Enhanced): global & rule-based name replacement for other players, plus automatic official Minecraft skin fetching by username (global & per-player match rules, applied to both 3D player models and Tab list heads).
    - `Hypixel Collection`: AutoTip, AutoGG / AutoGL / AutoWB, AutoFriend, Bed Wars Hardcore Hearts, chat filters, and Levelhead.
    - `Auto Text`: keyboard/mouse chat & command macros.

### 📦 Installation

1. Install **Minecraft 1.8.9** with **Forge 11.15.1.2318**.
2. Download `OpenCheatBreaker-Forge-1.8.9.jar` from [Releases](https://github.com/Finch0714/OpenCheatbreaker-Forge/releases).
3. Drop the JAR into your `.minecraft/mods/` folder and launch the game.
4. Press **Right Shift** in a world to open the mod menu.

### 🛠️ Building from Source

#### Forge 1.8.9 Mod (`forge/`, JDK 8)

```powershell
cd forge
.\gradlew.bat --no-daemon build        # outputs forge/build/libs/OpenCheatBreaker-Forge-1.8.9.jar
.\gradlew.bat runClient                # launches dev client with game data in forge/run/
```

On Linux or macOS, use `./gradlew` instead of `.\gradlew.bat`. Add `--offline` once dependencies are cached.

#### Standalone Client (Root project, JDK 25)

```bash
./gradlew jar          # output in build/libs/
./gradlew releaseZip   # standalone package in build/distributions/
./gradlew runGame      # starts standalone client in run/
```

### 🧩 Adding Custom Mods

Place a new class under `forge/src/main/java/` extending `AbstractBackgroundHudMod` (see `WindowSizeMod`), then register it inside `registerCustomMods()` in `forge/src/main/java/com/cheatbreaker/client/mod/ModManager.java`. Toggling, drag placement, and profile persistence are handled automatically.

---

## Credits

- Upstream project: [GzSakura1338/OpenCheatBreaker](https://github.com/GzSakura1338/OpenCheatBreaker)
