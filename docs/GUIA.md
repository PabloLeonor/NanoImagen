# Guía de uso de Nano imagen

[← Volver al README](../README.md) · Escribir plugins: [PLUGINS.md](PLUGINS.md)

## Uso

Al abrir pregunta el tamaño en bloques (1 bloque = 16x16 px) y el **color de fondo** (transparente por defecto).
Cambiar el tamaño después: arrastra los cuadraditos del borde derecho, inferior o de la esquina (de 16 en 16).

Todos los botones llevan un icono Unicode; al dejar el ratón encima, la barra de estado dice qué hace y su atajo.

### Herramientas

Pincel, goma, cubo, spray, cuentagotas, línea, cuadrado, óvalo, triángulo (contorno / relleno / ambos; `Shift` = recta,
cuadrado o círculo perfecto), selección cuadrada, selección libre, varita mágica (con tolerancia), mover y **lupa**.

* **Lupa (Z)**: clic izquierdo acerca, clic derecho aleja, clic izquierdo y arrastrar acerca a la zona marcada.
* `Shift` añade a la selección y `Ctrl` resta. Con selección solo se pinta dentro.
* La goma pinta el color de fondo en la capa inferior y transparente en las demás.
* Clic izquierdo = color 1, clic derecho = color 2. Doble clic en un hueco de la paleta (o 🎨) abre el selector con alfa y hex.
  🔒 fija la paleta; 💾 / 📂 guardan y cargan paletas `.npal`.

### Para pixel art

* **Simetría** horizontal y vertical mientras dibujas (⇔ ⇕).
* **Tramado** (▒): 50 %, 25 % o 75 %, también en el relleno.
* **Transformar** la selección (o la capa entera): voltear, girar 90°, escalar x2 y a la mitad.
* **Reemplazar color** (⇌): cambia el color 1 por el color 2 con la tolerancia de la varita.
* **Rampa de color** (🌈): rellena la paleta con un degradado del color 1 al 2 (RGB o por tono).
* **Capas**: opacidad y modo de mezcla (normal, multiplicar, pantalla, aclarar, oscurecer) con ⚙ o doble clic en la capa.
* **Imagen de referencia** (🖼): semitransparente bajo el dibujo, para calcar. No se guarda en el archivo.
* **Modo mosaico** (▥): ves el dibujo repetido y al pintar por un borde sale por el opuesto.

* **Etiquetas flotantes**: deja el ratón quieto un momento sobre cualquier botón y aparece su nombre (con la tecla de atajo) junto al cursor, en tu idioma.

### Mover, escalar y girar la selección

* Con **Mover selección** (✥), arrastrar dentro de la selección la mueve.
* Un **clic** sobre la selección (sin arrastrar) pasa al **modo modificar**; otro clic sobre ella vuelve a mover.
* En modo modificar aparece la caja de la selección con **8 cuadritos** y un **punto de giro** (por defecto, el centro):
  * **Clic izquierdo y arrastrar un cuadrito = escalar.** El lado o esquina opuestos quedan fijos; los de los lados cambian un solo eje; los de las esquinas cambian los dos (con **Mayús**, proporcional). Si pasas del lado opuesto, se voltea. Se ve el tamaño nuevo mientras arrastras.
  * **Clic derecho y arrastrar = girar** alrededor del punto de giro; con **Mayús** va de 15° en 15°. Se ve el ángulo.
  * **Arrastrar el punto de giro** lo coloca (en pasos de medio píxel) en cualquier sitio de la imagen.
  * Arrastrar dentro de la selección la mueve (y el punto va con ella).
* Escalar y girar **no suavizan**: cada píxel copia un píxel que ya existía, así que no salen colores ni alfas nuevos. Escalar en enteros (x2, x3…) y girar en múltiplos de 90° es exacto. Cada operación es un paso del historial (Ctrl+Z).
* Si lo transformado se sale del marco, el espacio crece y nada se pierde.

### Animación y línea de tiempo

* **Línea de tiempo** bajo el lienzo: filas = capas (la de arriba, primero), columnas = fotogramas. Cada celda muestra una miniatura de esa capa en ese fotograma; ▼ marca el fotograma actual.
* **Todos los fotogramas comparten las mismas capas** (nombre, visibilidad, opacidad y mezcla); cada celda tiene su propia imagen.
* **Celdas mantenidas** (⛓ enlazar, ⇥ extender, ✂ separar): una misma imagen puede durar varios fotogramas y se ve como una barra; editarla cambia todos los fotogramas enlazados. Al exportar, cada imagen sale completa y correcta.
* **Interpolación de movimiento** (⤳): mueve todo el contenido de la capa entre dos fotogramas. Crea fotogramas **reales** (puedes retocarlos a mano). Mueve píxeles enteros, sin inventar colores ni alfas.
* **Espacio ilimitado** (hasta 4096 px): lo que sale del marco sigue existiendo, se ve atenuado y se puede tocar y editar. Solo lo de dentro del marco se exporta.
* **Selección de varios fotogramas**: clic en el número = uno; Mayús+clic = rango; Ctrl+clic = añadir o quitar.
* **Fusionar solo en algunos fotogramas**: ⇩ une la capa actual con la de abajo y ▦ aplana (junta todas las capas visibles en la actual), solo en los fotogramas elegidos. Las capas siguen existiendo en todos; en esos fotogramas las celdas de origen quedan vacías y el dibujo se ve igual. Se deshace de una vez, y las celdas enlazadas se separan para no tocar los demás fotogramas.
* **Onion skin** (⧈): fotogramas fantasma, anteriores en rojo y siguientes en azul.
* **Vista previa** animada en el panel izquierdo, con los retardos reales (− + junto al reloj).
* **Etiquetas** (🏷): nombra rangos de fotogramas ("andar 1-4"). Clic en una = ver solo esa animación; clic derecho = editar o borrar.
* Cambiar el tamaño del lienzo solo mueve el marco: el contenido de fuera se conserva. El espacio no se encoge.
* Al fusionar una capa hacia abajo, sus celdas se separan (dejan de estar enlazadas).

### Atajos

| Tecla | Acción | Tecla | Acción |
|---|---|---|---|
| P E F A I | pincel, goma, cubo, spray, cuentagotas | L R O T | línea, cuadrado, óvalo, triángulo |
| M Q W V Z | sel. cuadrada, sel. libre, varita, mover, lupa | `[` `]` | grosor |
| Ctrl+Z / Ctrl+Y | deshacer / rehacer | Ctrl+C / X / V | copiar / cortar / pegar |
| Ctrl+A / Ctrl+D | seleccionar todo / quitar selección | Supr | vaciar selección |
| Ctrl+N / O / S / E | nuevo, abrir, guardar, exportar | Espacio | reproducir / parar |
| `+` `-` / rueda | zoom | rueda pulsada, flechas | mover el lienzo |
| F11 | pantalla completa | F10 | llenar la ventana / solo escala entera |

## Colores indexados

Indexar no es un modo del proyecto: se puede hacer al abrir, dentro del programa o al guardar.

* **Abrir** un PNG/BMP indexado: sale un aviso que pregunta si quieres **desindexarlo** (colores libres) o **editarlo con su
  paleta**. En ese caso solo se pueden usar los colores de la paleta (lo que se pinta se ajusta al más cercano), la paleta
  puede tener más de 16 colores (se ve por páginas con ◀ ▶) y **cambiar un hueco cambia todos los píxeles que lo usan**.
  El hueco 0 es simplemente el color 0 (no tiene por qué ser transparente), y se respetan los colores repetidos y los
  huecos sin usar: abrir y guardar devuelve los mismos índices y la misma paleta.
* **Dentro del programa**: el botón ∴ de la paleta indexa el dibujo (pregunta cuántos colores: 2, 4, 8, 16, 32, 64, 128,
  256) o, si ya está indexado, lo desindexa. Todo se puede deshacer.
* **Guardar / Exportar**: "PNG indexado" y el código "Indexado" piden a cuántos colores reducir (o "tal cual") y escriben
  PNG de 1, 2, 4 u 8 bits y paleta + índices en el código. Un dibujo ya indexado se guarda con su paleta.
* El formato `.nano` guarda la paleta indexada.

## Plugins (Lua)

Se pueden añadir botones y herramientas nuevas escribiendo un archivo `.lua` en `plugins/` o en `~/.nanoimagen/plugins/`.
Cada plugin define su **icono o etiqueta**, **en qué parte del programa va** (herramientas, barra superior, capas,
fotogramas o paleta) y **qué hace** (una acción de un clic, o una herramienta para el lienzo). El botón 🧩 de la barra
superior lista los plugins y los recarga sin cerrar el programa. Guía completa y lista de funciones: [PLUGINS.md](PLUGINS.md).

    plugin {
      name = "Invertir colores", icon = "◐", place = "top",
      run = function()
        for y = 0, nano.height() - 1 do for x = 0, nano.width() - 1 do
          local r, g, b, a = nano.get(x, y)
          if a > 0 then nano.set(x, y, 255 - r, 255 - g, 255 - b, a) end
        end end
      end
    }

Los plugins corren en un entorno cerrado (sin archivos ni sistema) y con límite de 2 segundos por llamada.
El intérprete es [LuaJ](https://github.com/luaj/luaj) (MIT), incluido como código fuente en `src/org/luaj`.

## Archivos

* **Guardar**: `.nano` v4 (capas comunes, celdas enlazadas, espacio fuera del marco, fotogramas, etiquetas, paleta y fondo). Abre también los `.nano` antiguos.
* **Abrir**: `.nano`, PNG, JPG, GIF (animados incluidos) y BMP. Si la imagen no encaja en los bloques se abre igual y avisa.
* **Exportar**: PNG, PNG indexado, JPG, GIF animado, **hoja de sprites** y código.
  * Con varios fotogramas, PNG/JPG guardan `nombre (fotograma 1).png`, `nombre (fotograma 2).png`…
  * **Hoja de sprites**: todos los fotogramas en un PNG (columnas y separación a elegir) más un `.json` con
    coordenadas, retardos y etiquetas.
* **Importar hoja** (🎞): corta una imagen en celdas del tamaño que digas; cada celda es un fotograma.
* **Código**: texto (string), C (struct), C++, Python, Java, Kotlin y JavaScript (objeto), con píxeles `0xAARRGGBB` o,
  si marcas *indexado*, paleta + índices. (En Java y Kotlin los datos van en cadenas hexadecimales: un `int[]`
  literal grande no cabe en un método de la JVM.)
* **Tema**: ◐ abre el editor de tema (oscuro, claro o colores propios). Se guarda en `~/.nanoimagen/theme.txt`.

## Idiomas

Inglés (por defecto), español, tagalo, francés, ruso, chino, japonés, italiano, alemán y danés.
El idioma se elige así: `-Dnano.lang=xx` > `~/.nanoimagen/lang.txt` (lo guarda el botón de idioma de la barra superior) > idioma del sistema > inglés.
Los diálogos de Swing (selector de archivos, avisos) cambian de idioma tras reiniciar. Los plugins muestran sus textos tal cual los escribió su autor (pueden añadir traducciones; ver [PLUGINS.md](PLUGINS.md)).
