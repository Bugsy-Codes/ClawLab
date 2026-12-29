# ClawLab by magisk_vivek

**ClawLab** is a native Android control layout builder, touch-accuracy analyzer, and muscle-memory reflex trainer designed for BGMI players. It helps you replicate your exact HUD, analyze where your fingers actually land, reduce misstouches and panic taps, and automatically generate improved control layouts from real drill data.

## Download APK



- [**⬇️ Download Latest APK (GitHub Releases)**](https://github.com/Bugsy-Codes/ClawLab/releases/tag/v1.0))

**How to Install (Android):**
1. Tap the download link above and download the `.apk` file.
2. Open the downloaded file on your phone.
3. If prompted, allow **Install unknown apps** for your browser.
4. Tap **Install** and open **ClawLab**.
5. **Fix: "App was denied access" (Display over other apps — Android 13–16):**
Android blocks restricted permissions for manually installed APKs by default. To allow the Floating Control Panel:
    1. Try enabling **Display over other apps** once (or tap **APP INFO** in ClawLab).
    2. Open **Settings → Apps → ClawLab**.
    3. Tap the **⋮ (3 dots)** menu in the top-right corner → **Allow restricted settings** (confirm with PIN/fingerprint).
    4. Go back to **Display over other apps** and toggle **ClawLab** ON.

---

## Features

### 1. Custom BGMI Control Layout Builder (Landscape)
- Supports **22 common BGMI controls** across Combat, Movement, Utility, and World/Custom categories:
  - **Combat:** Fire, Scope, Aim, Reload, Peek Left, Peek Right, Weapon Slot 1, Weapon Slot 2, Weapon Switch
  - **Movement:** Left Joystick, Right Joystick, Jump, Crouch, Prone, Free Look
  - **Utility:** Grenade, Backpack, Heal, Map
  - **World & Custom:** Vehicle Controls, Interaction, Custom Button
- **Drag-and-drop placement** anywhere on a landscape canvas.
- **Center-preserving resize (`+` / `-`)** so resizing never shifts a button's center.
- **Per-control transparency** slider and clear editing boundaries.
- **Separate circular joystick component** with independent move, resize, and transparency controls.
- **Custom Background Screenshot** via the zero-permission Android Photo Picker (`PickVisualMedia`) — overlay your actual BGMI controls screenshot to trace positions accurately, with **Stretch Full Screen** or **Original Ratio (Fit)** modes and background dim adjustment.
- **Movable & collapsible toolbars** so you can drag editing controls out of the way and place claw buttons at the very top of the screen.
- Save, manage, reopen, edit, and delete **multiple layouts** locally using Room.

### 2. Touch Recording & Floating Control Panel
- **In-App Practice & Record Mode:** Full-screen landscape canvas that records multi-touch `ACTION_DOWN` tap coordinates (ignoring continuous drags) with optional live tap dots.
- **Floating Control Panel:** Draggable overlay bar with 5 core controls: **START**, **STOP**, **SAVE ANALYSIS**, **MINIMIZE**, and **CLOSE**.
- **Optional Read-Only Shizuku Live Mode:** Uses Shizuku with read-only `getevent -l` parsing (auto-detecting touch device and handling `DisplayManager` rotation) to capture real taps while playing BGMI normally — **no Accessibility API, no touch injection, no root hooks, and no game file/memory access.**

### 3. Locked View Analysis & Drift Diagnostics
- Opens saved sessions in a **read-only landscape view** with the exact layout snapshot used during recording (no accidental dragging/resizing).
- **Floating, draggable, and minimizable top bar** so top claw buttons remain completely unobstructed.
- Displays individual **click dots** color-coded as **Inside**, **Near Boundary**, or **Outside**, plus soft cluster halos.
- Shows **Original Button Center** vs. **Actual Click Center** crosshairs and directional **shift vector arrows**.
- Tap any control to inspect exact hit/miss counts, percentages, ΔX/ΔY shift offset, and placement suggestions.
- Toggle click dots and center vectors on/off, and jump directly to **Edit Layout** when ready to fine-tune.
- **Compare Sessions:** Compare two saved analysis sessions recorded on the same layout.

### 4. Master Control (Muscle-Memory Reflex Drill)
- Launch directly from any saved layout card via the **Master Control** button.
- Starts with a **3-second countdown (`3 → 2 → 1 → GO!`)** before targets activate.
- Active buttons highlight with shrinking countdown rings directly on your exact saved HUD positions.
- Tracks **Hits**, **Misses**, **Timeouts**, **Average Reaction Speed (ms)**, **Fastest Tap (ms)**, **Accuracy %**, and **Best Streak**.
- **Movable & minimizable HUD bar** collapses into a compact draggable pill displaying live hits and streak.
- **Save Analysis** stores real drill taps as an analysis session in your history.
- **Master Control Settings:**
  - **Button Spawn Speed (ms)** — presets + custom value input (`100–5000 ms`) with add/remove support
  - **Button Active Time (ms)** — presets + custom value input (`100–5000 ms`) with add/remove support
  - **Slow Start toggle** — starts slower (`1.8×` spawn interval / `1.6×` active time) and ramps smoothly to full speed over the first 10 spawns

### 5. Smart Adjust Control Creator (Automatic Layout Tuning)
- Launch directly from any saved layout card via **Smart Adjust Control Creator**.
- Runs a Master Control drill and combines real tap data from **previous Master Drill sessions** for that layout plus the **current drill**.
- **Automatically** adjusts button **positions** (smoothed toward actual mean tap center, safely clamped within screen edges) and **sizes** (adjusted using the 85th-percentile radial spread) while keeping joysticks and the **original layout untouched**.
- **Automatically creates and saves a brand-new layout** (auto-numbering duplicates like `Smart 2`, `Smart 3`) right when the drill finishes, with a summary card showing changes and a one-tap **Open New Layout** button to inspect it in the Editor.

### 6. Orientation & Adaptive Design
- Custom layout canvas screens (**Layout Editor**, **Practice & Record**, **Master Control**, **View Analysis**) stay in **sensor landscape** (supporting both left and right landscape).
- All other screens (**Home**, **Sessions**, **Compare Sessions**, **Settings**) follow the **device's orientation** freely (`fullUser`) and never get stuck in landscape after exiting a canvas screen.

### 7. Safety & Privacy
- **100% local storage** using Room and DataStore — layouts, screenshots, and tap coordinates stay on your device.
- **No broad storage permissions** — custom screenshots use the zero-permission Android Photo Picker.
- **No Accessibility APIs, no touch injection, no root hooks, and no game file/memory reading.**

---

## How to Use

1. **Create Your Layout:**
   - Tap **Create Layout** on the Home screen.
   - *(Optional)* Set your BGMI controls screenshot as the background for accurate tracing.
   - Add buttons and joysticks, drag them into position, resize with `+`/`-`, adjust transparency, and move/minimize the toolbar if you need top-edge space.
   - Tap **Save Layout** and give it a name.
2. **Practice & Record Taps:**
   - Tap **Practice** on a saved layout card to record taps directly in ClawLab, **OR** launch the **Floating Control Panel** (optional Shizuku setup in Settings for live read-only capture while playing BGMI).
   - Tap **Start**, practice/play, tap **Stop**, then tap **Save Analysis**.
3. **Analyze Finger Accuracy:**
   - Open **View Analysis** (or tap a recent session on Home) to inspect your locked landscape heatmap, click centers, and shift arrows.
   - Minimize or drag the top bar to inspect top claw buttons clearly.
4. **Build Muscle Memory with Master Control:**
   - Open **Settings → Master Control** to customize **Button Spawn Speed (ms)**, **Button Active Time (ms)**, custom presets, and **Slow Start**.
   - On any saved layout card, tap **Master Control**, wait for the 3-second countdown, and tap active buttons accurately.
   - Review your speed/accuracy summary and tap **Save Analysis** to keep the drill data.
5. **Auto-Tune with Smart Adjust Control Creator:**
   - On any saved layout card, tap **Smart Adjust Control Creator**.
   - Complete a quick drill and tap active buttons naturally.
   - When you finish, ClawLab automatically creates and saves a new adjusted layout without modifying your original — tap **Open New Layout** to preview or fine-tune it.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3 (Dynamic Obsidian Black / Crimson Red theme)
- **Architecture:** MVVM with `ViewModel`, `StateFlow`, and manual `AppContainer` DI
- **Navigation:** Jetpack Navigation Compose
- **Local Persistence:** Room (Layouts & Analysis Sessions) + DataStore Preferences (App & Master Control Settings)
- **Image Loading:** Coil Compose
- **Serialization:** Moshi
- **Optional Live Touch Reader:** Shizuku API & Provider (`13.1.5`, read-only `getevent -l` via AIDL UserService)
- **SDK:** `minSdk 24` • `targetSdk 37` • Java 11
- **Application ID:** `com.aistudio.clawlab.krtvxm`

---

## Building from Source

```bash
git clone <your-repo-url>
cd ClawLab
./gradlew assembleDebug
```

To run local unit and Robolectric tests:

```bash
./gradlew :app:testDebugUnitTest
```

---

## About & Contact

**ClawLab is built with AI and created by `magisk_vivek`.**

- **Email:** [vroy0531@gmail.com](mailto:vroy0531@gmail.com)
- **Instagram:** [@magisk_vivek](https://instagram.com/magisk_vivek)
