# Spot Corrector

**Spot Corrector** is a utility app for **Google TV** and **Android TV** designed to even out backlight bleed, clouding, or bright spots on a TV panel. It draws one or more soft-edged dark (and color-tinted) overlay zones on top of everything displayed on screen—including streaming apps, YouTube, Netflix, live TV/DTT, and HDMI inputs—to counterbalance brighter areas of the display.

### Key Features
* **System-Wide Overlay:** Renders feather-edged compensation zones over any TV source or app.
* **Multi-Spot Support:** Add, switch between, or remove multiple overlay zones when a panel has more than one bright spot.
* **Fine-Tuned Calibration:** Adjust spot position, width/height, darkening intensity, edge feathering, and color tint shift (to counteract bluish or yellowish spots) over test backgrounds of varying brightness and solid colors.
* **Persistent Background Operation:** Automatically restarts on boot, wake from standby, task removal, or periodic checks, with optional ADB commands to prevent aggressive background killing.

---

### Setup & Usage Guide

#### 1. Install on Your TV
1. On the TV, go to **Settings > System > About > Android TV OS build** and press **OK** 7 times to unlock **Developer options**.
2. Transfer `app-release.apk` to a USB drive and open it with a TV file manager (such as *File Commander* or *X-plore* from the Play Store), granting unknown-app install permission if prompted—or send it over the network using an app like *Send Files to TV*. Alternatively, install directly via ADB from your computer:

    adb install app-release.apk

#### 2. Grant "Display Over Other Apps" Permission
On launch, the app attempts to open the overlay permission screen. Because many Google TV interfaces omit that menu, grant the permission once over Wi-Fi using **ADB** from a PC on the same network:
1. On the TV, open **Developer options**, enable **USB debugging** (and **Wireless debugging** / network debugging if available), and note the TV's IP address under **Settings > Network & Internet**.
2. Download Google's **SDK Platform Tools**, open a terminal in that folder, and run:

    adb connect TV_IP_ADDRESS
    adb shell appops set it.correttore.macchie SYSTEM_ALERT_WINDOW allow

3. Accept the debugging authorization prompt on the TV screen if shown.

#### 3. Calibrate the Overlay
Open **Correttore Macchie** to bring up a uniform gray test screen. Press **OK** to cycle between modes and **Back** to save and exit.

| Mode | Controls |
| :--- | :--- |
| **Position** | Directional arrows move the spot over the bright area (hold down for faster movement) |
| **Size** | **Left / Right** adjusts width; **Up / Down** adjusts height |
| **Intensity & Feather** | **Up / Down** adjusts darkening strength; **Left / Right** adjusts edge softness |
| **Color** | **Left / Right** shifts tint toward `+` (yellow) for bluish spots or `−` for yellowish spots |
| **Spots** | **Left / Right** selects a spot; **Up** adds a spot; **Down** removes a spot (for multiple bright areas) |
| **Test Background** | **Up / Down** brightens or darkens the background; **Left / Right** toggles before/after comparison |
| **Background Color** | **Left / Right** cycles gray, light blue, blue, cyan, green, yellow, red, and magenta |
| **Enable / Disable** | Any directional arrow toggles the overlay |

**Calibration Tips:**
* Center the spot using the red crosshair first, then fine-tune intensity with the outline hidden.
* Test across multiple gray levels (such as 20, 40, 80, and 128) and prioritize dark tones, where bright spots are usually most noticeable.
* Calibrate using your regular picture mode and backlight level; re-check intensity if you change backlight settings.
* **Local dimming** dynamically changes brightness per scene and can shift spot visibility—keep it **Off** or **Low** for consistent compensation.
* **HDR content** boosts backlight output, so you may need slightly higher intensity for HDR viewing.

Correction automatically reapplies when turning the TV on; reopen the app if a firmware update resets it.

#### 4. Prevent Background Kills (Recommended)
To reduce the chance of the OS stopping the service, run these ADB commands once from your PC:

    adb shell dumpsys deviceidle whitelist +it.correttore.macchie
    adb shell cmd appops set it.correttore.macchie RUN_ANY_IN_BACKGROUND allow
    adb shell cmd appops set it.correttore.macchie RUN_IN_BACKGROUND allow

The app also includes automatic restarts on boot, screen wake, recent-app dismissal, and a background check every 15 minutes.
