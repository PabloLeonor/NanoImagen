LuaJ 3.0.2 (https://github.com/luaj/luaj), licencia MIT (ver LICENSE.txt).
Incluido como código fuente para que el proyecto se compile con un solo javac, sin dependencias.
Cambios respecto al original, solo en la parte "core":
  - Se ha quitado CoroutineLib.java (un método llamado "yield" no compila en Java 14+ y los plugins no usan corrutinas).
  - Se ha quitado la referencia a CoroutineLib en un comentario de LuaThread.java.
No se incluye la parte "jse" (io, os, luajava...): no se usa y así los plugins no tocan archivos ni el sistema.
