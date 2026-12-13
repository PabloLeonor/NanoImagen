-- Invertir colores: da la vuelta a los colores de la capa (o de la selección). Va en la barra superior.
plugin {
  name  = "Invertir colores",
  icon  = "◐",
  tip   = "Invierte los colores de la capa o de la selección",
  place = "top",

  run = function()
    for y = 0, nano.height() - 1 do
      for x = 0, nano.width() - 1 do
        local r, g, b, a = nano.get(x, y)
        if a > 0 then nano.set(x, y, 255 - r, 255 - g, 255 - b, a) end
      end
    end
  end
}
