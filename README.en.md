# Nano imagen

[Español](README.md) · **English**

[![CI](https://github.com/PabloLeonor/NanoImagen/actions/workflows/ci.yml/badge.svg)](https://github.com/PabloLeonor/NanoImagen/actions/workflows/ci.yml)
![Java 11+](https://img.shields.io/badge/Java-11%2B-orange)
![License Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-blue)

**A free, open-source sprite and pixel-art editor with animation.**
Draw on canvases made of 16x16 blocks, animate with layers and frames on a timeline, and export to PNG, GIF, sprite sheets or code.
It runs on Windows, Linux and Mac with any Java 11 or newer.

![Timeline with layers and frames](docs/img/linea-de-tiempo.png)

## Features

* **Timeline** with layers and frames in a single view, linked cels and **motion interpolation** that creates real frames.
* **Unlimited space** outside the frame (editable) and **per-frame layer merging**.
* **Move, scale and rotate a selection** with no smoothing: no new colours or alpha values ever appear.
* **Indexed colours** with a fixed palette; open and save indexed PNGs without losing indices.
* Pixel-art tools: symmetry, dithering, colour ramps, tile mode, reference image, onion skin.
* **Export** to PNG, JPG, animated GIF, sprite sheets (with JSON) and code (C, C++, Python, Java, Kotlin, JavaScript).
* **Lua plugins** to add buttons and tools.
* **10 languages** and light or dark theme.

| Outside the frame | Merge only some frames |
|---|---|
| ![](docs/img/fuera-del-marco.png) | ![](docs/img/fusionar-fotogramas.png) |
| **Scale the selection** | **Rotate the selection** |
| ![](docs/img/escalar.png) | ![](docs/img/girar.png) |

## Download and run

1. Install **Java 11 or newer** if you don't have it (free at <https://adoptium.net>).
2. Download the `.zip` with the `.jar` from the [Releases](https://github.com/PabloLeonor/NanoImagen/releases) page and unzip it.
3. Double-click `NanoImagen.jar`, or from a terminal: `java -jar NanoImagen.jar`.

Keep the `plugins/` folder next to the `.jar`. The window is resizable and the interface grows to fill it; **F11** toggles full screen and **F10** switches between filling the window and integer scales only (1x, 2x…, always sharp). To force a size: `java -Dnano.zoom=2 -jar NanoImagen.jar`.

## Getting started

On start, the program asks for the canvas size in blocks and the background colour. Draw with the brush (**P**), select with **M** and move with **V**;
with a selection, one more click enters modify mode (left drag = scale, right drag = rotate).
Hover over any button to see what it does and its shortcut.

## Documentation

Detailed documentation is in Spanish for now:

* [User guide](docs/GUIA.md): tools, animation, indexed colours, files and keyboard shortcuts.
* [Writing plugins](docs/PLUGINS.md): Lua API with examples.
* [Development](docs/DESARROLLO.md): building, tests, code structure and translations.
* [Changelog](CHANGELOG.md).

## How it is made

Plain Java with no dependencies for the interface: everything (buttons, dialogs, colour picker, text, icons) is drawn with `setPixel` and `update` from the library
[EasyScreenEngine](https://github.com/PabloLeonor/easyScreenEngine), by the same author. Mouse and keyboard are read from the library's window, and `JOptionPane`, `JFileChooser` and `javax.imageio` are used for alerts, the file picker and PNG/JPG/GIF.
Plugins run on [LuaJ](https://github.com/luaj/luaj).

## Credits and license

© 2026 Pablo Leonor. Developed with the help of Claude (Anthropic).

Nano imagen is free and distributed under the **Apache License 2.0** (see [`LICENSE`](LICENSE) and [`NOTICE`](NOTICE)).
Third-party licences (LuaJ - MIT; Inter and Noto Sans CJK - SIL OFL 1.1) are in [`THIRD-PARTY-NOTICES.txt`](THIRD-PARTY-NOTICES.txt) and in the program's "i" (About) button.
An independent project, not affiliated with or endorsed by any other company or product; third-party trademarks that may appear belong to their owners.
