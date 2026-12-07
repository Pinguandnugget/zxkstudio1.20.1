# Panel de administracion de la ruleta + Momento Revil

- Tecla **J** (o `/ruleta`) abre el **panel de administracion** (solo OP; el servidor vuelve a comprobarlo en cada accion). Estilo Minecraft en grises y blancos:
  - **Cubos**: muestra los 8 cubos girando. Al elegir uno se abre su pantalla de edicion: **Titulo** y **Texto** (`\n` = salto de linea), vista previa del chat y los botones *Guardar*, *Probar (yo)* y *Lanzar a todos* (pide un segundo clic para confirmar).
  - **Detener ruleta**: fuerza el stop de la tirada a todos los jugadores.
- En el chat el titulo sale SIEMPRE en MAYUSCULAS, en negrita y en un tono mas oscuro y profundo del color del cubo (para diferenciarlo del texto); el texto en letra normal con el color del cubo.
- El titulo y el texto se guardan en el mundo (`RuletaConfig`) y, **cuando termina la animacion**, se mandan al chat de cada jugador que vio la tirada, en el mismo tick que suena `sounds/ruleta_timbre.ogg` (el timbre arranca con su golpe en el primer instante, asi que mensaje y timbre salen juntos). Si un admin fuerza el stop no hay mensaje ni timbre.
- La tirada corre como **overlay** (`RollOverlay`): se dibuja encima del juego, sin pantalla ni cursor, asi que el jugador se sigue moviendo y haciendo lo que estaba haciendo.
- **No se puede detener**: ESC, F1, inventarios o abrir otra tecla no la cierran (el overlay se dibuja tambien sobre cualquier pantalla). Solo termina sola o la fuerza un admin (OP):
  - `/ruletaadmin parar [jugadores]` corta la tirada (sin argumento, a todos los conectados).
  - `/ruletaadmin tirar <color> [jugadores]` la lanza en la pantalla de los jugadores (sin argumento, a todos) con el titulo/texto guardado del cubo.
- Animacion (`CubeRollRenderer` + `RollOverlay`, audio `sounds/ruleta_cubo.ogg`, 16,35 s): destello y aparece -> gira en los 3 ejes con las 6 caras de colores -> frena con la cara elegida al frente (un pin dorado con gema marca el color) -> aro y chispas del color -> rayos de luz. Solo el rojo sigue: se agrieta con venas verdes, se cubre de pixeles y queda como cubo zombie con aro verde -> se encoge -> flash lima.
- **Momento Revil** (solo cubo rojo, `RevilRenderer`, audio `sounds/ruleta_revil.ogg`, 14,6 s): la cabeza de zombie verde (voxel, cerebro al aire, ojos rojos) sale del video "ruleta invoca zombi" (spritesheet de 24 frames, `tools/gen_revil_head.py`) con entrada a glitch de franjas, aberracion cromatica, rayos pixelados verdes/rosas/blancos, se apaga dejando solo los ojos y se lanza dos veces a la camara.
- `RuletaResultEvent` se publica al terminar la tirada: ahi se conecta el premio.
- Texturas del cubo de la tirada (`textures/gui/roll`) generadas con `tools/gen_roll_textures.py`; las del menu con `tools/gen_cube_textures.py` (Pillow + numpy); previews en `tools/preview_*.png`.

## Misiones (panel de admin → MISIONES)

- **Día actual**: contador manual del admin (`/misiondia <n>` también). Cada día tiene 1 misión; puedes editar cualquier día (pasado o futuro).
- **Tipos**: matar mobs, craftear, consumir, encantar, acción (romper/colocar bloques, pescar, criar), ir a un lugar (x,y,z + radio), hablar con un NPC (por nombre o tipo de mob).
- **Vigencia**: "solo ese día" (después ya no se completa ni se canjea) o "sigue vigente los días siguientes".
- **Recompensa**: lista de items con cantidad.
- Al completar la misión el jugador recibe el **Informe de misión** (ligado a su dueño); se canjea con clic derecho en el **Máquina de informes** (ambos en la pestaña creativa "Misiones").
- `/mision` muestra al jugador sus misiones activas y su progreso.
- Texturas/modelos de `informe_mision` y `buzon_misiones` son provisionales (`assets/vidas`); se reemplazan con los `.bbmodel`.
