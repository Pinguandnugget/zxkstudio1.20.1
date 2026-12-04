# Menu de cubos + Momento Revil

- Tecla **J** (o `/ruleta`) abre el menu: un cubo por color, con la textura de la ruleta (marco dorado, gema, sectores brillantes).
- Coreografia de cada cubo (igual que la ruleta del video): aparece con destello blanco -> gira con desenfoque -> frena -> los 8 sectores de cada cara se rellenan del color elegido -> se encoge -> estallido blanco -> Momento Revil.
- Momento Revil: craneo zombie (cerebro al aire, boca y lengua animadas) con entrada/salida a glitch de franjas, borrones VHS, aberracion cromatica y rayos pixelados rojos/blancos. Rueda de la frente en verde oscuro con rojo (el morado paso a rojo).
- `RuletaResultEvent` se publica al terminar la tirada: ahi se conecta el premio.
- Texturas generadas con `tools/gen_cube_textures.py` y `tools/gen_revil_skull.py` (Pillow + numpy); previews en `tools/preview_*.png`.
