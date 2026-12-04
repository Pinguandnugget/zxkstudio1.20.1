# Menu de cubos + Momento Revil (zxkstudio, Forge 1.20.1)

Copia `src/` dentro del repo (mod id `zxkstudio`, paquete `com.zxkstudio.ruleta`; si tu paquete es otro, mueve las clases y cambia los `package`/imports).

- Tecla **J** abre el menu: 8 cubos de cristal giratorios (uno por color). "Tirar" -> gira rapido, frena, el nucleo se rellena del color, y salta el Momento Revil.
- `RuletaResultEvent` (Forge bus, cliente) se publica al terminar la tirada: ahi conectas el premio / paquete al servidor.
- Momento Revil: craneo zombie con cerebro al aire, boca que abre/cierra y lengua ondulante (`textures/gui/revil/revil_skull.png`, 16 frames de 64x92 en tira vertical). Paleta verde oscuro + rojo.
- `tools/gen_revil_skull.py` regenera el spritesheet (`python3 gen_revil_skull.py salida.png [preview.png]`, requiere Pillow y numpy).
- Sin compilar: no hay red en este entorno para bajar Forge, revisa imports al primer build.
