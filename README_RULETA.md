# Menu de cubos + Momento Revil

- Tecla **J** (o `/ruleta`) abre el menu: un cubo por color, con la textura de la ruleta (marco dorado, gema, sectores brillantes).
- El menu solo elige el cubo. Al pulsar "Tirar" el menu se retira y el cubo hace su animacion en el centro de la pantalla (`CubeRollScreen`), sincronizada con el audio del video (13,8 s, `sounds/ruleta_cubo.ogg`): aparece con destello -> gira con desenfoque -> frena -> flash -> sus sectores se rellenan del color -> se encoge -> estallido blanco.
- Solo el cubo **rojo** lanza el Momento Revil al terminar; los demas colores cierran la pantalla.
- Momento Revil: craneo zombie (cerebro al aire, boca y lengua animadas) con entrada/salida a glitch de franjas, borrones VHS, aberracion cromatica y rayos pixelados rojos/blancos. Rueda de la frente en verde oscuro con rojo (el morado paso a rojo).
- `RuletaResultEvent` se publica al terminar la tirada: ahi se conecta el premio.
- Texturas generadas con `tools/gen_cube_textures.py` y `tools/gen_revil_skull.py` (Pillow + numpy); previews en `tools/preview_*.png`.
