-- Sombra paralela: pone una sombra semitransparente abajo a la derecha de lo dibujado. Va en el panel de capas.
plugin {
  name  = "Sombra",
  label = "Som",
  tip   = "Sombra semitransparente abajo a la derecha",
  place = "layers",

  run = function()
    local sombra = {}
    for y = 0, nano.height() - 1 do
      for x = 0, nano.width() - 1 do
        local _, _, _, a = nano.get(x, y)
        local _, _, _, ar = nano.get(x - 1, y - 1)  -- el píxel de arriba a la izquierda
        if a == 0 and ar > 0 then sombra[#sombra + 1] = { x, y } end
      end
    end
    for _, p in ipairs(sombra) do nano.set(p[1], p[2], "#00000080") end
  end
}
