# Vidas — Forge 1.20.1

Sistema de 4 vidas con corazones sobre la hotbar.

- Al morir pierdes una vida (si un totem te salva, no cuenta).
- Animacion: el corazon crece, tiembla, se vuelve verde, se parte en dos y queda la silueta vacia.
- Con 1 vida los corazones y la placa laten en rojo.
- Al perder la ultima: titulo "SIN VIDAS" y a los 3 segundos baneo (queda en banned-players.json con origen "Vidas").

## Comandos

| Comando | Quien | Que hace |
|---|---|---|
| `/vidas estado` | todos | tus vidas |
| `/vidas estado <jugadores>` | OP | vidas de otros (tambien offline) |
| `/vidas dar <jugadores> [cantidad]` | OP | da vidas (max 4, por defecto 1) |
| `/vidas quitar <jugadores> [cantidad]` | OP | quita vidas (por defecto 1); a 0 empieza la cuenta atras del baneo |

Para revivir a alguien baneado: `/vidas dar <jugador> 4` lo desbanea solo si el baneo lo puso este mod.
Si lo baneas tu a mano, usa `/pardon`.

## Rangos

Prefijo y color en el chat, la lista de jugadores (tab) y los mensajes de muerte. Todos entran como `[MIEMBRO]`.

| Comando (OP nivel 3+, como `/op`) | Rango | Color | Permisos |
|---|---|---|---|
| `/admin <jugadores>` | `[ADMIN]` | rojo | **OP real** (se pone y se quita solo) |
| `/mod <jugadores>` | `[MOD]` | cian | comandos de moderacion (abajo), sin OP |
| `/rol <jugadores>` | `[ROL]` | rosa | solo `/tp` a si mismo, sin OP |
| `/miembro <jugadores>` | `[MIEMBRO]` | verde claro (`#A8E063`) | nada especial (predeterminado) |

**Mod** (sin OP real, solo esto):
- `/tp <jugador>`, `/tp x y z`, `/tp <jugador> <jugador>` (traer gente; no a admins)
- `/gamemode spectator|survival` solo en si mismo (nada de creativo)
- `/kick <jugador> [motivo]` (no a otro staff)
- `/say`, `/vidas estado`, `/vidas dar` (no `/vidas quitar`)
- No pueden: ban, op, give, fill, kill, stop, dar rangos, etc.

Un OP real no se puede limitar por comando, por eso mod y rol no lo son: el mod filtra y ejecuta ese comando con permisos
elevados. Para cambiar quien puede que, edita `ranks/Perms.java`.
Los comandos de mod/rol no salen en el autocompletado, pero funcionan al escribirlos completos.
Si usas equipos de vanilla (datapack `equipos`) con prefijo, se vera doble: quitale el prefijo a esos equipos.
Para el primer admin usa la consola: `admin <nombre>`.

## Compilar

**GitHub Actions:** sube el proyecto a un repo, el workflow `Build` genera el .jar (pestana Actions -> artifact `vidas-jar`).

**Local:** Java 17 y `./gradlew build` -> `build/libs/vidas-forge-1.20.1-1.0.0.jar`.

## Instalar

El .jar va en `mods/` del servidor **y** de cada jugador (el HUD es del cliente).

## Ajustes rapidos

- `Vidas.java`: `MAX_LIVES`, `BAN_DELAY_TICKS`.
- `LivesHud.java`: `BOTTOM_OFFSET` (altura de la placa), `S` (tamano), colores y tiempos de animacion.
