# Menu de cubos + Momento Revil

- Tecla **J** (o `/ruleta`) abre el menu: un cubo por color, con la textura de la ruleta (marco dorado, gema, sectores brillantes).
- El menu solo elige el cubo. Al pulsar "Tirar" el menu se retira y el cubo hace su animacion en el centro de la pantalla (`CubeRollScreen` + `CubeRollRenderer`), sincronizada con el audio del video "cubo ruleta zombie" (16,35 s, `sounds/ruleta_cubo.ogg`): destello y aparece -> gira en los 3 ejes con las 6 caras de colores -> frena con la cara elegida al frente (un pin dorado con gema marca el color) -> aro y chispas del color -> rayos de luz. Solo el rojo sigue: se agrieta con venas verdes, se cubre de pixeles y queda como cubo zombie con aro verde -> se encoge -> flash lima.
- Solo el cubo **rojo** lanza el Momento Revil al terminar; los demas colores cierran la pantalla.
- Momento Revil: craneo zombie (cerebro al aire, boca y lengua animadas) con entrada/salida a glitch de franjas, borrones VHS, aberracion cromatica y rayos pixelados rojos/blancos. Rueda de la frente en verde oscuro con rojo (el morado paso a rojo).
- `RuletaResultEvent` se publica al terminar la tirada: ahi se conecta el premio.
- Texturas del cubo de la tirada (`textures/gui/roll`) generadas con `tools/gen_roll_textures.py`; las del menu con `tools/gen_cube_textures.py` y `tools/gen_revil_skull.py` (Pillow + numpy); previews en `tools/preview_*.png`.
