# Plugins en Lua

Un plugin es un archivo `.lua` que añade un **botón** a Nano imagen. El botón puede ser:

* una **acción**: se ejecuta de una vez al pulsarlo (invertir colores, poner un contorno…), o
* una **herramienta**: se elige y se usa sobre el lienzo con pulsar, arrastrar y soltar (como el pincel).

Cada plugin dice tres cosas: **cómo se ve el botón** (icono o etiqueta), **en qué parte del programa va** y **qué hace**.

## Dónde se guardan

Se cargan al arrancar los `.lua` de estas dos carpetas:

* `plugins/` junto al programa (traen ejemplos), y
* `~/.nanoimagen/plugins/` (la tuya; se crea sola).

El botón 🧩 de la barra superior lista los plugins cargados, enseña el error de los que fallaron y tiene **Recargar**
para releerlos sin cerrar el programa.

## Esqueleto

```lua
plugin {
  name  = "Contorno",                  -- obligatorio
  icon  = "▣",                         -- icono Unicode (ver la lista de abajo)...
  label = "Ctn",                       -- ...o etiqueta de texto (se usa si el icono no se puede dibujar)
  tip   = "Contorno de 1 px",          -- ayuda que sale en la barra de estado
  place = "tools",                     -- dónde va (por defecto "tools")

  run = function()                     -- ACCIÓN: lo que hace al pulsar el botón
    nano.set(0, 0, 255, 0, 0)
  end
}
```

Una **herramienta** en vez de `run` lleva `press`, y opcionalmente `drag` y `release`:

```lua
plugin {
  name = "Rayita", label = "Ry", place = "tools",
  press   = function(x, y, boton) end,   -- boton: 1 = izquierdo, 3 = derecho
  drag    = function(x, y) end,
  release = function(x, y) end
}
```

`x`, `y` son coordenadas de píxel de la imagen. Un archivo puede declarar varios `plugin { ... }`.
Si no pones `type`, es herramienta cuando hay `press` y acción cuando hay `run` (o `type = "tool"` / `"action"`).

### `place`: dónde va el botón

| place | Dónde |
|---|---|
| `"tools"` | en la cuadrícula de herramientas (panel izquierdo) |
| `"top"` | barra superior, a la derecha de los botones de siempre |
| `"layers"` | bajo los botones de capas |
| `"frames"` | junto a los botones de fotogramas |
| `"palette"` | bajo los botones de la paleta |

## Todo lo que se hace con `nano`

Las coordenadas empiezan en **0** (esquina superior izquierda del marco) y pueden ser negativas o salirse del marco: `nano.set` fuera del dibujo hace crecer el espacio de trabajo (hasta 4096 px). Las capas y los fotogramas empiezan en **1**.
Un **color** se escribe como `r, g, b` o `r, g, b, a` (0 a 255), o como texto `"#RRGGBB"` / `"#RRGGBBAA"`.

| Función | Qué hace |
|---|---|
| `nano.width()`, `nano.height()` | tamaño del dibujo en píxeles |
| `nano.get(x, y)` | devuelve `r, g, b, a` del píxel de la capa actual (`0,0,0,0` fuera del dibujo) |
| `nano.set(x, y, color)` | pone un píxel (sin color: usa el color 1). Respeta la selección |
| `nano.stamp(x, y [, color])` | pinta con el **pincel del editor**: grosor, simetría, tramado y mosaico incluidos |
| `nano.line(x0, y0, x1, y1 [, color])` | línea con el pincel del editor |
| `nano.fill(x, y [, color])` | cubo de pintura |
| `nano.brush_size()` | grosor del pincel |
| `nano.color([n])` | `r, g, b, a` del color 1 (o del 2 si `n = 2`) |
| `nano.set_color(n, color)` | cambia el color 1 o 2 |
| `nano.palette(i)` | `r, g, b, a` del hueco `i` de la paleta (1 a `palette_size()`) |
| `nano.set_palette(i, color)` | cambia un hueco de la paleta (falla si está fijada 🔒). En un dibujo indexado cambia todos los píxeles que lo usan |
| `nano.indexed()`, `nano.palette_size()` | si el dibujo está indexado y cuántos huecos tiene la paleta (16, o los de la paleta indexada) |
| `nano.selected(x, y)` | `true` si el píxel está seleccionado (o si no hay selección) |
| `nano.layer()`, `nano.layers()` | capa actual y número de capas |
| `nano.frame()`, `nano.frames()` | fotograma actual y número de fotogramas |
| `nano.select_layer(i)`, `nano.select_frame(i)` | cambia de capa o de fotograma |
| `nano.add_layer([nombre])`, `nano.add_frame()` | añade una capa o un fotograma en blanco |
| `nano.toast(texto)` | muestra un aviso (`print(...)` hace lo mismo) |

Todo lo que pinta un plugin en una pulsación (o en un trazo, si es herramienta) se deshace con **un solo Ctrl+Z**,
aunque toque varias capas o fotogramas. Con una capa oculta, los plugins no pintan y avisan.

Los plugins usan Lua 5.2 (LuaJ): `math`, `string`, `table` y `bit32` están disponibles.

## Traducciones (opcional)

Los textos de un plugin (`name`, `label`, `tip`, `nano.toast`) se muestran **tal cual los escribas**, en el idioma que quieras.
Si quieres que cambien según el idioma del programa, dalos traducidos. Las traducciones se indican por el texto original:

```lua
plugin {
  name = "Hello", tip = "Say hi", place = "top",
  run = function() nano.toast(nano.t("Done")) end,   -- nano.t traduce un texto en tiempo de ejecución
  tr = {
    es = { ["Say hi"] = "Saluda", ["Done"] = "Hecho" },
    fr = { ["Say hi"] = "Dis bonjour", ["Done"] = "Fini" },
  },
}
```

O bien en un archivo junto al plugin con el mismo nombre y extensión `.lang` (`hello.lua` -> `hello.lang`),
una línea por texto: `idioma<TAB>original<TAB>traducción` (`#` = comentario, `\n` = salto de línea).
Puedes usar las dos formas a la vez. Códigos de idioma: en, es, tl, fr, ru, zh, ja, it, de, da.
Si falta la traducción para el idioma actual se usa el texto original. `nano.lang()` devuelve el código del idioma actual.

## Límites (para que un fallo no rompa el editor)

* **Sin acceso a archivos ni al sistema**: no existen `io`, `os`, `require`, `dofile` ni `debug`.
* **Tiempo máximo: 2 segundos por llamada.** Un bucle infinito se corta con un aviso y el editor sigue vivo.
* Un error en un plugin sale como aviso con el nombre del archivo y la línea; no afecta a los demás.
* Cada archivo tiene su propio intérprete: las variables globales de uno no se ven en otro.
* Esto protege de accidentes, no de un plugin hecho con mala intención: **solo instala plugins de quien te fíes**.

## Iconos disponibles

El botón dibuja con la fuente propia del editor, que no tiene todos los emojis. Si el `icon` no se puede dibujar, se
usa `label`, y si tampoco hay, las dos primeras letras del nombre. Iconos que sí se dibujan:

    ↶ ↷ ↺ ↻ ⇄ ⇅ ⇆ ⇊ ⇌ ⇔ ⇕ ∴ ⊕ ⊖ ⊘ ⊞ ⌫ ⏹ ╱ ▒ ■ ▣ ▥ ▦ ▭ ▲ △ ▶ ▼ ◀ ◐ ◯ ⚙ ⛶ ✏ ✓ ✗ ✥ ➰ ⤡ ⤢ ⧈ ⧉ ⬚
    🌈 🎞 🎨 🏠 🏷 👁 💧 💾 📁 📂 📄 📤 🔍 🔒 🔓 🖼 🗑 🧩 🪄 🪣

En la cuadrícula de herramientas el botón es pequeño: mejor un icono o una etiqueta de 2-3 letras.

## Ejemplos

En la carpeta `plugins/`: `contorno.lua` (acción, recorre píxeles), `arcoiris.lua` (herramienta con pulsar/arrastrar),
`invertir.lua` (barra superior), `sombra.lua` (capas), `reflejar_todo.lua` (recorre fotogramas) y
`verdes4.lua` (paleta).
