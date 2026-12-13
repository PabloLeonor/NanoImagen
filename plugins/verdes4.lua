-- Paleta de 4 verdes: pone los 4 primeros colores de la paleta en verdes (estilo consola portátil clásica). Va junto a la paleta.
plugin {
  name  = "Paleta de 4 verdes",
  label = "4V",
  tip   = "4 tonos de verde (paleta clásica de consola portátil) en los primeros huecos de la paleta",
  place = "palette",

  run = function()
    local verdes = { "#0F380F", "#306230", "#8BAC0F", "#9BBC0F" }
    for i, c in ipairs(verdes) do nano.set_palette(i, c) end
    nano.set_color(1, nano.palette(1))
    nano.set_color(2, nano.palette(4))
  end
}
