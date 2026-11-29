# `/pgamemode`

Changes your own game mode, with one permission node per game mode.

## Usage

| Command                   | Description                          |
|---------------------------|--------------------------------------|
| `/pgamemode survival`     | Changes your game mode to survival.  |
| `/pgamemode creative`     | Changes your game mode to creative.  |
| `/pgamemode adventure`    | Changes your game mode to adventure. |
| `/pgamemode spectator`    | Changes your game mode to spectator. |

There is no target argument; the command only changes the game mode of the player who sent it. It can only be used by
in-game players. Vanilla `/gamemode` is not overridden and keeps working as before.

## Permissions

| Permission                             | Description                                 |
|----------------------------------------|---------------------------------------------|
| `yaminabe.command.pgamemode.survival`  | Allows changing your game mode to survival. |
| `yaminabe.command.pgamemode.creative`  | Allows changing your game mode to creative. |
| `yaminabe.command.pgamemode.adventure` | Allows changing your game mode to adventure.|
| `yaminabe.command.pgamemode.spectator` | Allows changing your game mode to spectator.|

There is no base permission node. `/pgamemode` is available when the sender has at least one of the permissions above,
and only the game modes the sender has permission for appear in the command tree (and in tab completion).

`/execute as <player> run pgamemode ...` does not change another player's game mode: permissions are checked against the
command sender, and the sender is always the player who is changed.

## Differences from vanilla `/gamemode`

- The change is made with `Player#setGameMode()`. It reaches the same server code as `/gamemode`, but the
  `PlayerGameModeChangeEvent` cause is `PLUGIN` instead of `COMMAND`.
- The success message uses vanilla's `commands.gamemode.success.self` translation. Vanilla's broadcast of the feedback to
  operators (`sendCommandFeedback`) and the cancel message of a cancelled `PlayerGameModeChangeEvent` are not reproduced.
- As in vanilla, selecting the game mode you are already in, or having the change cancelled, is a failure: no message is
  shown and the command result is `0` (relevant to `/execute store success` and `/execute if`). The result reflects
  the actual change only when the change runs on the calling thread. If it has to be scheduled on the player's own
  thread (Folia, when run from another region), the result only tells that the change was accepted.
- Yaminabe does not manage game modes itself: it does not remember the position before entering spectator mode or
  teleport the player back when leaving it.

## Differences from EssentialsX

This is not a full port of EssentialsX `/gamemode`, which therefore remains planned (see [EssentialsX Port Status](../../essentialsx-port-status.md)). Targeting other players, the `gm`, `gmc`, `gms`, `gma`, `gmsp`
aliases, numeric game mode arguments and mode-switch handling are not provided.
