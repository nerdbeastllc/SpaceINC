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
| `startTour <id>` | cheat | Starts a tour from its first step: `induction`, `combat_training`, `fabrication` or `two_miners`. Any tour already running is skipped |
| `tip <id>` | cheat | LEDGER says a tip now, whatever the game is doing: `recycler`, `second_miner`, `ore_scanner`, `salvaging`, `dropoff`, `cargo_expander` or `jump_gates` (the ids in `config/tips.yaml`) |
| `resetTips` | cheat | Forgets which tips have been said, so each can come again when it is due |
| `clear` | | Empties the console |

## Examples

Testing the fabrication tour:

```
cheatMode
grantCredits 200000
startTour fabrication
```

Testing the recycler tip as it comes in play (the induction must be over, and no tour on offer):

```
cheatMode
resetTips
grantCredits 50000
```

Finding and granting an item:

```
findItem copper
grantItem EL_CU 50
```

## Test keys outside the console

- **F9** brings a raid into the current system at once, with the system's current encounter budget (`ui.CombatKeys`, calling `ThreatDirector.raid`). It is meant for testing, but today it works in every build **without** `cheatMode`, and it skips the director's own checks, so it brings a raid even on PEACEFUL. `docs/game-review-roadmap.md` phase 2 moves it into this console as a cheat command.

## Code

The console lives in `spaceinc.ui.console`: `DevConsole` (state and keys), `ConsoleCommands` (the commands) and `ConsoleOverlay` (drawing). To add a command, add a `Command` entry to `ConsoleCommands.COMMANDS` and update this page.
