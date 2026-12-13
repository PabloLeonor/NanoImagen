# Nano imagen

**Español** · [English](README.en.md)

[![CI](https://github.com/PabloLeonor/NanoImagen/actions/workflows/ci.yml/badge.svg)](https://github.com/PabloLeonor/NanoImagen/actions/workflows/ci.yml)
![Java 11+](https://img.shields.io/badge/Java-11%2B-orange)
![Licencia Apache 2.0](https://img.shields.io/badge/licencia-Apache%202.0-blue)

**Un editor de sprites y pixel art con animación, gratuito y de código abierto.**
Dibuja en lienzos hechos de bloques de 16x16, anima con capas y fotogramas en una línea de tiempo, y exporta a PNG, GIF, hojas de sprites o código.
Funciona en Windows, Linux y Mac con cualquier Java 11 o superior.

![Línea de tiempo con capas y fotogramas](docs/img/linea-de-tiempo.png)

## Características

* **Línea de tiempo** con capas y fotogramas en una sola vista, celdas enlazadas e **interpolación de movimiento** que crea fotogramas reales.
* **Espacio ilimitado** fuera del marco, editable, y **fusión de capas por fotograma**.
* **Mover, escalar y girar la selección** sin suavizar: nunca aparecen colores ni alfas nuevos.
* **Colores indexados** con paleta fija; abre y guarda PNG indexados sin perder índices.
* Herramientas para pixel art: simetría, tramado, rampas de color, modo mosaico, imagen de referencia, onion skin.
* **Exportación** a PNG, JPG, GIF animado, hojas de sprites (con JSON) y código (C, C++, Python, Java, Kotlin, JavaScript).
* **Plugins en Lua** para añadir botones y herramientas.
* **10 idiomas** y tema claro u oscuro.

| Fuera del marco | Fusionar solo en algunos fotogramas |
|---|---|
| ![](docs/img/fuera-del-marco.png) | ![](docs/img/fusionar-fotogramas.png) |
| **Escalar la selección** | **Girar la selección** |
| ![](docs/img/escalar.png) | ![](docs/img/girar.png) |

## Descargar y ejecutar

1. Instala **Java 11 o superior** si no lo tienes (gratis en <https://adoptium.net>).
2. Descarga el `.zip` con el `.jar` de la página de [Releases](https://github.com/PabloLeonor/NanoImagen/releases) y descomprímelo.
3. Ábrelo con doble clic en `NanoImagen.jar`, o desde una terminal: `java -jar NanoImagen.jar`.

Deja la carpeta `plugins/` junto al `.jar`. La ventana se puede redimensionar y la interfaz crece para llenarla; **F11** activa la pantalla completa y **F10** alterna entre llenar la ventana y usar solo escalas enteras (1x, 2x…, siempre nítidas). Para forzar un tamaño: `java -Dnano.zoom=2 -jar NanoImagen.jar`.

## Primeros pasos

Al abrir, el programa pregunta el tamaño del lienzo en bloques y el color de fondo. Dibuja con el pincel (**P**), selecciona con **M** y mueve con **V**;
con la selección, un clic más pasa al modo modificar (clic izquierdo = escalar, clic derecho = girar).
Deja el ratón quieto sobre cualquier botón para ver qué hace y su atajo.

## Documentación

* [Guía de uso](docs/GUIA.md): herramientas, animación, colores indexados, archivos y atajos de teclado.
* [Escribir plugins](docs/PLUGINS.md): API de Lua con ejemplos.
* [Desarrollo](docs/DESARROLLO.md): compilar, pruebas, estructura del código y traducciones.
* [Historial de cambios](CHANGELOG.md).

## Cómo está hecho

Java puro, sin dependencias para la interfaz: todo (botones, diálogos, selector de color, texto, iconos) se dibuja con `setPixel` y `update` de la librería
[EasyScreenEngine](https://github.com/PabloLeonor/easyScreenEngine), del mismo autor. El ratón y el teclado se leen de la ventana de la librería, y se usan `JOptionPane`, `JFileChooser` y `javax.imageio` para avisos, selector de archivos y PNG/JPG/GIF.
Los plugins usan [LuaJ](https://github.com/luaj/luaj).

## Créditos y licencia

© 2026 Pablo Leonor. Desarrollado con la ayuda de Claude (Anthropic).

Nano imagen es gratuito y se distribuye bajo la **Apache License 2.0** (ver [`LICENSE`](LICENSE) y [`NOTICE`](NOTICE)).
Licencias de terceros (LuaJ - MIT; Inter y Noto Sans CJK - SIL OFL 1.1) en [`THIRD-PARTY-NOTICES.txt`](THIRD-PARTY-NOTICES.txt) y en el botón "i" (Acerca de) del programa.
Proyecto independiente, no afiliado ni respaldado por ninguna otra empresa o producto; las marcas de terceros que puedan aparecer pertenecen a sus dueños.
