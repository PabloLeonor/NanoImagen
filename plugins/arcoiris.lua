-- Arcoíris: herramienta para el lienzo. Pinta cambiando de color por la paleta mientras arrastras.
-- Una herramienta tiene press (al pulsar), drag (al mover con el botón pulsado) y release (al soltar).
local ultimo_x, ultimo_y, paso = 0, 0, 0

plugin {
  name  = "Arcoíris",
  icon  = "🌈",
  tip   = "Pinta recorriendo los colores de la paleta",
  place = "tools",

  press = function(x, y, boton)
    ultimo_x, ultimo_y, paso = x, y, 0
    nano.stamp(x, y, nano.palette(1))
  end,

  drag = function(x, y)
    paso = paso + 1
    nano.line(ultimo_x, ultimo_y, x, y, nano.palette(paso % 16 + 1))
    ultimo_x, ultimo_y = x, y
  end
}
