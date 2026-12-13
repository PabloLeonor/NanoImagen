-- Reflejar todos los fotogramas: da la vuelta horizontal a la capa actual de cada fotograma de la animación.
-- Ejemplo de cómo recorrer fotogramas. Va junto a los botones de fotogramas.
plugin {
  name  = "Reflejar fotogramas",
  icon  = "⇄",
  tip   = "Voltea horizontalmente la capa actual de todos los fotogramas",
  place = "frames",

  run = function()
    local original = nano.frame()
    local w, h = nano.width(), nano.height()
    for f = 1, nano.frames() do
      nano.select_frame(f)
      for y = 0, h - 1 do
        for x = 0, math.floor(w / 2) - 1 do
          local r1, g1, b1, a1 = nano.get(x, y)
          local r2, g2, b2, a2 = nano.get(w - 1 - x, y)
          nano.set(x, y, r2, g2, b2, a2)
          nano.set(w - 1 - x, y, r1, g1, b1, a1)
        end
      end
    end
    nano.select_frame(original)
  end
}
