# Desarrollo de Nano imagen

[← Volver al README](../README.md)

## Compilar y ejecutar

Necesita **Java 11 o superior** (JDK para compilar; con el JRE basta para ejecutar el `.jar`). Si el Java es más viejo, el `.jar` lo avisa con un mensaje claro. Descarga gratuita: <https://adoptium.net>.

    ./build.sh          (Linux / Mac)
    build.bat           (Windows)

o a mano (Linux / Mac):

    javac -encoding UTF-8 -d out $(find src -name '*.java')
    java -cp out nanoimagen.App

Para generar el `.jar` ejecutable (se queda en `dist/`): `tools/make-jar.sh` (Linux / Mac) o `tools\make-jar.bat` (Windows).

Con Maven: `mvn package` genera `target/nanoimagen-7.10.jar` y `mvn test` pasa las pruebas con JUnit 5 (las que abren la ventana se saltan si no hay pantalla).

## Pruebas

`./test.sh` compila y ejecuta todas las pruebas de la carpeta `test/`. La prueba con ratón y teclado reales necesita pantalla; en Linux sin escritorio: `xvfb-run ./test.sh`. En GitHub se ejecutan solas con cada cambio (ver `.github/workflows/ci.yml`).

## Pantalla y escalado

La interfaz mide 1280x800 y se dibuja en un framebuffer de ese tamaño; `app/ScreenFit` lo muestra centrado y recalcula al redimensionar o con F11. Dos modos (F10, se guarda en `~/.nanoimagen/scale.txt`): llenar la ventana con cualquier escala (por defecto) o solo escalas enteras (1x, 2x...). Para forzar la escala al arrancar: `-Dnano.zoom=2`.

## Estructura del código

Cada carpeta es un paquete; cada clase hace una sola cosa. Las dependencias van siempre hacia abajo
(`ui` → `editor` → `model`); `editor` y `model` no saben nada de la interfaz ni de los archivos.

| Paquete | Clases | Qué hace |
|---|---|---|
| `nanoimagen` | `App`, `EasyScreenEngine` | arranque (solo conecta piezas) y copia de la librería EasyScreenEngine (solo cambia la línea `package`) |
| `nanoimagen.model` | `Project`, `FrameData`, `Layer`, `Pix` | datos del dibujo (fotogramas, capas, etiquetas, paleta) y operaciones de color |
| `nanoimagen.gfx` | `Gfx`, `PixelFont`, `FontData`, `Icons` | framebuffer propio sobre `setPixel`, fuente de bitmap e iconos Unicode de 11x11 |
| `nanoimagen.editor` | `Editor` + una clase por tarea | estado del documento y sus piezas (ver abajo) |
| `nanoimagen.io` | `NanoFile`, `ImageImport`, `ImageExport`, `GifExport`, `SpriteSheet`, `PaletteFile` | formato `.nano`, abrir/exportar imágenes, GIF, hojas de sprites, paletas |
| `nanoimagen.io.code` | `CodeExport`, `CodeLang`, `CodeData` + un `*Emitter` por lenguaje | exportar a código (string, C, C++, Python, Java, Kotlin, JS) |
| `model.Indexing`, `editor.IndexOps`, `io.IndexedData` | colores indexados: reducir colores, paleta indexada con remapeo, y paleta + índices para exportar |
| `nanoimagen.plugin` | `PluginManager`, `LuaSandbox`, `NanoApi`, `LuaExtension`, `PixelEdit` | plugins en Lua: carga de archivos, entorno cerrado con límite de tiempo, la tabla `nano` y el deshacer de lo que pinta un plugin |
| `org.luaj` | LuaJ | intérprete de Lua (MIT, código fuente incluido) |
| `nanoimagen.ui` | `UI`, `Layout`, `Widgets`, `Theme`, `Kit`, `Dlg`, `ModalStack` + paneles | interfaz en modo inmediato: reparto de ratón/teclado, tema, widgets y diálogos |
| `nanoimagen.ui` (paneles) | `CanvasPanel`, `TopBar`, `ToolPanel`, `RightPanel` (`PalettePanel`, `LayersPanel`), `TimelinePanel` (capas + fotogramas), `StatusBar` | cada zona de la ventana |
| `nanoimagen.ui.dialogs` | `NewDlg`, `ColorDlg`, `ExportDlg`, `ThemeDlg`, `RampDlg`, `LayerDlg`, `RefDlg`, `TagDlg`, `SheetDlg`, `PluginDlg` | un diálogo por archivo |
| `nanoimagen.app` | `AppContext`, `AppActions`, `FileActions`, `ExportActions`, `ColorActions`, `InputHook`, `RenderLoop`, `Dialogs`, `FileFilters` | hilos, ratón/teclado de la ventana, abrir/guardar/exportar y avisos |

Piezas del editor (`nanoimagen.editor`), todas colgando de `Editor`:

| Clase | Qué hace |
|---|---|
| `Editor` | estado (dibujo, fotograma y capa actuales, herramienta, colores, ajustes) y bucle `tick()` |
| `Tool` | las herramientas y sus atajos |
| `History` | deshacer y rehacer (pintado y cambios de estructura) |
| `Pointer` | ratón sobre el lienzo: pintar, formas, selección, cuentagotas, lupa, tiradores |
| `Keys` | atajos de teclado (las acciones de la app llegan por `AppCommands`) |
| `ViewPort` | zoom, desplazamiento y conversión pantalla ↔ imagen |
| `Painter`, `Raster` | pincel: línea, formas, cubo, varita, spray, simetría, tramado |
| `LayerOps`, `FrameOps`, `TagOps` | capas, fotogramas y reproducción, etiquetas de animación |
| `Selection`, `Clipboard`, `Transforms` | selección y mover, copiar/pegar, voltear/girar/escalar/reemplazar color |
| `PaletteOps`, `CanvasSize`, `Reference` | colores y rampas, tamaño del lienzo, imagen de referencia |
| `Extension`, `Place` | lo que un plugin añade al editor (botón o herramienta) y dónde va; el editor no sabe de Lua |

Herramienta de desarrollo: `tools/FontGen.java` generó `gfx/FontData.java`. Pruebas: carpeta `test/`.

Hilos: `nano-render` dibuja, el hilo de eventos recibe ratón y teclado, y `nano-io` lee y escribe archivos para que
la ventana no se congele.

La fuente de los bitmaps de texto sale de **Inter** (licencia SIL OFL), rasterizada una sola vez a `FontData.java`.

## Traducciones

Añadir o corregir una traducción: edita `tools/i18n/xx.tsv` (clave<TAB>traducción) y ejecuta
`python3 tools/i18n/gen.py` (valida y regenera `Tr_xx.java`). Si usas glifos nuevos: `./tools/i18n/genfont.sh`.

## Distribuir

Los archivos `LICENSE`, `NOTICE` y `THIRD-PARTY-NOTICES.txt` deben ir en cada paquete que se reparta (`tools/make-jar.sh` ya los incluye).
