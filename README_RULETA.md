# Menu de cubos + Momento Revil

- Tecla **J** (o `/ruleta`) abre el menu: un cubo por color, con la textura de la ruleta (marco dorado, gema, sectores brillantes).
- El menu solo elige el cubo. Al pulsar "Tirar" el menu se cierra y la tirada corre como **overlay** (`RollOverlay`): se dibuja encima del juego, sin pantalla ni cursor, asi que el jugador se sigue moviendo y haciendo lo que estaba haciendo.
- **No se puede detener**: ESC, F1, inventarios o abrir otra tecla no la cierran (el overlay se dibuja tambien sobre cualquier pantalla). Solo termina sola o la fuerza un admin (OP):
  - `/ruletaadmin parar [jugadores]` corta la tirada (sin argumento, a todos los conectados).
  - `/ruletaadmin tirar <color> [jugadores]` la lanza en la pantalla de los jugadores (sin argumento, a todos).
- Animacion (`CubeRollRenderer` + `RollOverlay`, audio `sounds/ruleta_cubo.ogg`, 16,35 s): destello y aparece -> gira en los 3 ejes con las 6 caras de colores -> frena con la cara elegida al frente (un pin dorado con gema marca el color) -> aro y chispas del color -> rayos de luz. Solo el rojo sigue: se agrieta con venas verdes, se cubre de pixeles y queda como cubo zombie con aro verde -> se encoge -> flash lima.
- **Momento Revil** (solo cubo rojo, `RevilRenderer`, audio `sounds/ruleta_revil.ogg`, 14,6 s): la cabeza de zombie verde (voxel, cerebro al aire, ojos rojos) sale del video "ruleta invoca zombi" (spritesheet de 24 frames, `tools/gen_revil_head.py`) con entrada a glitch de franjas, aberracion cromatica, rayos pixelados verdes/rosas/blancos, se apaga dejando solo los ojos y se lanza dos veces a la camara.
- `RuletaResultEvent` se publica al terminar la tirada: ahi se conecta el premio.
- Texturas del cubo de la tirada (`textures/gui/roll`) generadas con `tools/gen_roll_textures.py`; las del menu con `tools/gen_cube_textures.py` y `tools/gen_revil_skull.py` (Pillow + numpy); previews en `tools/preview_*.png`.
