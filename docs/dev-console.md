# Developer Console

A console for play testing. Press **~** (the key above Tab; § on some Mac keyboards) during play to drop it down from the top of the screen. Press **~** or **Esc** to close it.

While the console is open it takes every key, so typing does not fly the ship or trigger shortcuts. **Up** and **Down** step through earlier commands, and holding **Backspace** keeps deleting.

## Cheats

Cheat commands do nothing until you type `cheatMode`. Type it again to turn cheats off. Cheats last only until the game closes; they are never saved. The top right of the console shows whether cheats are on.

## Commands

Command names are not case sensitive. Commands marked **cheat** need `cheatMode` first.

| Command | Cheat | What it does |
|---|---|---|
| `help` | | Lists the commands |
| `cheatMode` | | Turns cheats on or off |
| `grantCredits <amount>` | cheat | Adds credits. Commas and underscores are allowed (`1,000,000`). A negative amount takes credits away, never below zero |
| `grantItem <item id> [count]` | cheat | Puts items in the cargo hold, one if no count is given. Reports an unknown id or a full hold |
| `findItem <text>` | | Lists item ids whose id or name contains the text, up to 8 |
| `startTour <id>` | cheat | Starts a tour from its first step: `induction`, `combat_training` or `fabrication`. Any tour already running is skipped |
| `clear` | | Empties the console |

## Examples

Testing the fabrication tour:

```
cheatMode
grantCredits 200000
startTour fabrication
```

Finding and granting an item:

```
findItem copper
grantItem EL_CU 50
```

## Code

The console lives in `spaceinc.ui.console`: `DevConsole` (state and keys), `ConsoleCommands` (the commands) and `ConsoleOverlay` (drawing). To add a command, add a `Command` entry to `ConsoleCommands.COMMANDS` and update this page.
