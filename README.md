# VR ArtSpace – Immersive 3D Virtual Art Museum

**VR ArtSpace** is a Java desktop 3D virtual art museum built with **jMonkeyEngine**, **JavaFX**, and **SQLite**. Visitors can walk through four curated exhibition galleries in first-person 3D, inspect famous paintings, listen to peaceful instrumental background music, and hear an offline-capable Voice Assistant explain artworks when approached—with a **Smart Audio Priority System** that automatically ducks background music during narration and smoothly restores it afterward.

---

## Key Features

- **Welcome Screen & Museum UI (JavaFX + CSS)**: Museum-inspired cream, charcoal, and muted-gold aesthetic.
- **Full 3D Navigable Museum (jMonkeyEngine)**: First-person WASD + mouse-look exploration, wall/bench collision detection with smooth wall sliding, warm gallery lighting, and room signage.
- **Four Exhibition Galleries**:
  1. **Renaissance Gallery** (*Mona Lisa*, *The Last Supper*, *The Birth of Venus*, *Girl with a Pearl Earring*)
  2. **Impressionist & Post-Impressionist Gallery** (*The Starry Night*, *Water Lilies*, *Impression, Sunrise*)
  3. **Expressionist & Modern Art Gallery** (*The Scream*, *The Persistence of Memory*, *The Great Wave off Kanagawa*)
  4. **Custom Exhibition Gallery** (dynamically displays artworks uploaded by the administrator)
- **Database-Backed Artwork System (SQLite)**: Persistent storage for paintings, gallery rooms, music tracks, and hashed admin accounts.
- **Administrator System**:
  - Secure first-run admin setup & login using **PBKDF2WithHmacSHA256** salted password hashing.
  - Dashboard with live collection statistics, search, and room filtering.
  - Add, edit, and delete artworks with image upload validation, safe managed storage (`artworks/custom/`), and live 3D gallery refresh without restarting.
- **Peaceful Background Music**: Out-of-the-box synthesized instrumental WAV tracks in `music/` plus support for custom `.wav` and `.mp3` files, with Play, Pause, Stop, Next, Previous, Volume, Mute, and Loop controls.
- **Voice Assistant & Smart Audio Priority (Audio Ducking)**:
  - Offline Windows SAPI Text-to-Speech narration with automatic proximity detection, cooldowns, and duplicate-narration prevention.
  - **Strict Audio Priority**: Background music automatically fades down (default 5% of configured level) whenever the Voice Assistant speaks or is paused, and smoothly restores to the visitor's preferred volume when narration ends.

---

## Technology Stack

- **Java 21**
- **jMonkeyEngine 3.6.1** (`jme3-core`, `jme3-desktop`, `jme3-lwjgl3`, `jme3-effects`)
- **JavaFX 21** (`javafx-controls`, `javafx-fxml`, `javafx-media`, `javafx-swing`)
- **SQLite** (`sqlite-jdbc 3.46.1.3`)
- **Gradle** build system
- **JUnit 5** for unit testing

---

## Controls (Inside 3D Museum)

| Control | Action |
| :--- | :--- |
| `W` / `A` / `S` / `D` | Move Forward / Left / Backward / Right |
| `Mouse` | Look around |
| `Left Click` or `E` | Inspect painting details |
| `M` | Open Music & Voice Assistant Studio |
| `H` | Show / Hide Navigation Guide |
| `X` | Dismiss nearby painting notification |
| `ESC` | Pause / Open Museum Menu |

---

## Getting Started

### Prerequisites
- **Java Development Kit (JDK) 21**
- **Gradle** (or use the included Gradle wrapper `./gradlew` / `gradlew.bat`)

### Running from Command Line
```bash
./gradlew run
```

### Running Tests
```bash
./gradlew test
```

### Running from IntelliJ IDEA
1. Open IntelliJ IDEA and select **Open** -> choose the `VRArtSpace` folder.
2. Wait for IntelliJ to import the Gradle project and download dependencies.
3. Ensure Project SDK is set to **Java 21**.
4. Run the Gradle task `application -> run` or run `vrartspace.Main`.

---

## Asset & Audio Management

- **Preloaded Paintings**: See `artworks/preloaded/ASSET_MANIFEST.md` for the 10 filenames. Missing images are handled gracefully with a museum-styled fallback canvas.
- **Custom Artworks**: Uploaded via the Admin Dashboard and stored safely in `artworks/custom/`.
- **Music**: Default peaceful instrumental `.wav` tracks are generated automatically in `music/piano/`, `music/ambient/`, and `music/classical/` on first launch. You can also place your own royalty-free `.wav` or `.mp3` files there.
- **Voice Narration**: Uses built-in Windows SAPI (`System.Speech`) offline. On non-Windows systems or if SAPI is unavailable, the Voice Assistant falls back gracefully without crashing while still demonstrating audio ducking.

---

## Troubleshooting

- **3D Window does not capture mouse**: Click inside the 3D window or press `ESC` to toggle Pause/Resume.
- **No sound from Voice Assistant**: Verify Windows Speech/TTS is enabled in system settings and check the Voice Volume slider in the Audio & Voice Studio (`M`).
- **Database reset**: Delete `database/vrartspace.db` while the app is closed; it will be recreated automatically on next launch.
