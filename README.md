<div align="center">

<img src="docs/logo.svg" width="112" alt="Makeit logo">

# Makeit

**Design interfaces on your phone. Finish them on your desktop.**

A Figma-style design editor for Android and desktop, built with Material 3.

[![Latest release](https://img.shields.io/github/v/release/qwukato/makeit?label=download&color=6750A4&style=flat-square)](https://github.com/qwukato/makeit/releases/latest)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-B69DF8?style=flat-square&logo=android&logoColor=white)
![Windows](https://img.shields.io/badge/Windows-10%2B-9A82DB?style=flat-square&logo=windows&logoColor=white)
![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin-Compose%20Multiplatform-4F378B?style=flat-square&logo=kotlin&logoColor=white)

[Download](https://github.com/qwukato/makeit/releases/latest) · [What's new](CHANGELOG.md) · [Build from source](#build-from-source)

<br>

<img src="docs/images/desktop-light.png" width="860" alt="Makeit on desktop">

</div>

<br>

## What it is

Makeit is a vector design tool for screens, mockups and graphics. It is made for touch first, so it feels at
home on a phone: pinch to zoom, long-press for actions, slide a finger through menus. It is just as fast with
a mouse and keyboard and uses the shortcuts you already know from Figma.

It runs fully offline. Your files stay on your device, and nobody needs an account.

<div align="center">
<img src="docs/images/phone-editor.png" width="200" alt="Editor on a phone">&nbsp;
<img src="docs/images/phone-properties.png" width="200" alt="Properties panel">&nbsp;
<img src="docs/images/phone-layers.png" width="200" alt="Layers panel">&nbsp;
<img src="docs/images/phone-home.png" width="200" alt="Your files">
</div>

## Highlights

**Draw and edit**
- Frames, shapes, text, pen and pencil, images, plus a library of ready-made shapes and icons
- Point editing with handles, smart snapping and soft magnets, plus booleans, flatten and outline stroke
- Skew and perspective, text on a path, text to vector, gradients on text and strokes

**Lay out**
- Auto layout, constraints and Figma-style resizing of components
- Smart guides with equal spacing, tidy up, align and distribute
- Pages, a layer tree with drag and drop, multi-select, groups and masks

**Style**
- Solid, linear, radial and angular fills, stacked effects and blend modes
- Saved styles, copy and paste style, recolouring of every colour in a selection
- An eyedropper that picks real pixels

**Hand off**
- Export to PNG (1×–4×) and SVG; SVG import and paste
- **Dev mode:** CSS for any layer, and any frame turned into a responsive HTML page you can edit in a
  built-in code editor with a live preview

## Download

| Platform | File | |
|---|---|---|
| Android 8.0 and newer | `Makeit.apk` | [Latest release](https://github.com/qwukato/makeit/releases/latest) |
| Windows 10 and newer | `Makeit-windows.msi` | [Latest release](https://github.com/qwukato/makeit/releases/latest) |

Every push to `main` produces a new build. The release notes keep a short list of what changed.

## Keyboard

Shortcuts follow Figma, so most of them will already be in your hands:

| | | | |
|---|---|---|---|
| `V` Move | `F` Frame | `R` Rectangle | `O` Ellipse |
| `T` Text | `P` Pen | `Shift P` Pencil | `L` Line |
| `Ctrl G` Group | `Ctrl D` Duplicate | `Ctrl E` Flatten | `Shift A` Auto layout |
| `Shift 1` Zoom to fit | `Shift 2` Zoom to selection | `Shift X` Swap fill and stroke | `1`…`0` Opacity |

The full list is under **⋮ → Keyboard shortcuts** in the app.

## Build from source

Makeit is a single Kotlin codebase built with [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/).
Almost everything lives in `composeApp/src/commonMain`. The Android and desktop folders hold only a thin
platform layer.

```bash
./gradlew :composeApp:run                    # run on desktop
./gradlew :composeApp:assembleRelease        # build the Android APK
./gradlew :composeApp:packageDistributionForCurrentOS
./gradlew :composeApp:desktopTest            # logic tests and screenshots
```

You need JDK 17 and the Android SDK (API 35).

<br>

<div align="center">
<img src="docs/images/desktop-dark.png" width="860" alt="Makeit in dark theme">
<br><br>
<sub>Made with care in Kotlin · Material 3 · Lavender</sub>
</div>
