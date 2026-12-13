-- Contorno: dibuja un borde de 1 píxel con el color 1 alrededor de lo que hay dibujado en la capa.
-- Acción de un clic, en el panel de herramientas.
plugin {
  name  = "Contorno",
  icon  = "▣",
  label = "Ctn",
  tip   = "Contorno de 1 px con el color 1 alrededor del dibujo",
  place = "tools",

  run = function()
    local w, h = nano.width(), nano.height()
    local vecinos = { {1, 0}, {-1, 0}, {0, 1}, {0, -1} }
    local pendientes = {}
    -- primero se recogen los píxeles y luego se pintan, para no contornear el propio contorno
    for y = 0, h - 1 do
      for x = 0, w - 1 do
        local _, _, _, a = nano.get(x, y)
        if a == 0 then
          for _, d in ipairs(vecinos) do
            local _, _, _, na = nano.get(x + d[1], y + d[2])
            if na > 0 then
              pendientes[#pendientes + 1] = { x, y }
              break
            end
          end
        end
      end
    end
    for _, p in ipairs(pendientes) do nano.set(p[1], p[2]) end
    nano.toast("Contorno: " .. #pendientes .. " píxeles")
  end
}
