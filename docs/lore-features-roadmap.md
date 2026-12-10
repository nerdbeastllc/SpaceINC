# Roadmap: Features That Enable the Universe Bible

The universe bible (`docs/universe-bible.md`) describes a game with characters, factions you can win
over, contracts, discoveries, planets, allies, campaigns and creatures. Most of that needs systems the
game does not have yet. This roadmap builds those systems first, **story-neutral but named after the
bible**, and only writes the story into them once enough exist to carry it: **critical mass**.

> **Cut, not deferred** (game review, phase 3, decisions A5 and A7): the Orbis loan, treaties, fleet
> command as a rank 5 perk, a Syndicate "enforcers" outcome, Kessler-Vance "acquired at the end",
> Driftborn scouts in campaigns, the AEGIR Free Port station and the Proxima black market. The bible
> no longer promises them. Mentions of them below as "a later pass" are history.

## Principles

1. **Engines before story.** Each feature is a general system driven by YAML (like `items.yaml` and the
   combat config). It ships with a little placeholder content so it can be played and tested.
2. **Use the bible's names from day one.** Faction ids, character ids and item ids match the bible, so
   the story pass fills in content and does not rename code.
3. **Every feature is useful on its own.** Reputation, contracts and discoveries must make the sandbox
   better even before a single story mission exists.
4. **Reuse what exists.** Contracts use the market, structures, logistics and combat. Allies use the
   hostile AI and the Federation patrol. Planet outposts use player structures.
5. **Saves keep working.** Every new state is optional in `save_game.proto`. Old saves load with
   neutral defaults (neutral standing, rank from current net worth, no messages).
6. **Usual gates:** CodeScene 9.0+ on every touched class; the user runs the unit tests; work stays on
   `dev` until the user's QA; commits only when asked.

## Critical mass: when each act can be written

The story is tied in act by act, as soon as the features each act needs are in.

| Story pass | Needs | Becomes possible after |
|---|---|---|
| **Prologue and Act 1** (core) | Comms, reputation, the induction, contracts, company rank | Phase 3 |
| **Act 2** (near frontier) | Act 1 plus discoveries and the Archive, planet surveys, station identities | Phase 5 |
| **Act 3** (becoming a power) | Act 2 plus allies, settlements, campaigns, player gates, the Choir | Phase 8 |
| **Act 4 and endings** | Everything, plus FOREMAN's comms and the ending switches | Phase 9 |

So the first story pass (Prologue and Act 1) can start after three phases. The induction (phase 2) is
the playable half of the prologue: the story pass adds the auction and LEDGER waking up around it.

---

## Phase 1: Comms and reputation

The two systems every later feature talks to.

### 1.1 Comms: characters who speak

Today everything goes through the single status line (`GameState.setStatus`, about 180 calls). That is
fine for system messages, but characters need a voice of their own.

- **`comms.yaml`** defines speakers: id, display name, faction, colour, short title. Ships with the
  bible's cast: LEDGER, Officer Okafor, Margit Vance, Mother Sorensen, Rattle, The Comptroller,
  FOREMAN. Only LEDGER and the Federation speak in phase 1.
- **A comms message** has a speaker, text, priority and time. Messages show as a **comms card** in a
  corner of the HUD for a few seconds: name in the speaker's colour, then the text in sentence case.
- **The comms log** is a window (with its own key) listing the last 100 messages, newest first.
- **Event lines.** YAML maps game events to pools of lines, one picked at random and with a cooldown so
  they never spam. Phase 1 events, all of which already exist in code:
  drone destroyed, first structure finished, tribute demanded, raid incoming, outpost destroyed,
  distress call, ship disabled, warp to a new system for the first time, a big sale.
  For example, on `DRONE_DESTROYED` LEDGER says "Drone lost. I've filed it under unplanned
  depreciation."
- The status line stays for short system facts. Comms is for voices.
- **Saved:** the log, and which one-off lines have already been said.

### 1.2 Faction reputation

- **Factions in config:** the four existing combat factions plus the bible's non-combat ones
  (Kessler-Vance, Orbis Mutual, the Holdouts). The non-combat factions have standing but no ships yet.
- **Standing** from −100 to +100 per faction, shown as five bands: HOSTILE, UNFRIENDLY, NEUTRAL,
  FRIENDLY, ALLIED.
- **What moves it** (amounts in YAML), using events the game already has:

| Event | Effect |
|---|---|
| Kill a scavenger or Syndicate ship | Federation +, that faction − |
| Kill Void ships | Federation +, Holdouts + |
| Answer a distress call | Federation + |
| Pay tribute | Syndicate +, Federation slightly − |
| Refuse tribute and survive the raid | Syndicate −, Holdouts + |
| Destroy an outpost | Its faction −−, Federation + |
| Sell large volumes at core stations | Federation + (small) |

- **What standing does in phase 1** (kept small and visible):
  - Federation: core station prices ±5% at the extremes; patrols answer faster when FRIENDLY or better
    (on top of the existing patrol contract).
  - Syndicate: tribute is cheaper when FRIENDLY; raids are less frequent when ALLIED.
  - Scavengers: at FRIENDLY they stop harassing drones, and they "sell" salvage at the Drift later.
  - Standing drifts slowly back toward neutral, so mistakes are not permanent.
- **Faction panel:** a window listing each known faction with its band, a bar and a one-line bible
  description. Factions you have not met show as "UNKNOWN" until first contact.
- **Saved:** standing per faction, and which factions have been met.

---

## Phase 2: The induction (a guided tutorial) and the objective engine

**Status:** built on `feature/lore`, the one branch for every lore phase (2026-12-03), awaiting QA. The steps and
lines live in `config/tours/induction.yaml`: 34 steps in 10 modules, 109 recorded lines (39 steps and 124 lines until the game review's phase 8, 2026-12-09, cut RESELECT, ASSIGN, HANGAR_STORE, STATION_AGAIN and AIR_ABOARD: DEPLOY now assigns the drone, the world target stays selected, and the market trades from and into the hold; four lines await re-recording, `voice-script.md` 4.27). After the first QA
pass the tour was re-scripted to assume the player knows nothing: every line names the exact key or
button, says where it is on screen, and gives every other way to do the same thing, and 109 lines were
re-recorded. The second QA pass added a step that sets the drone's drop-off to the Trade Exchange, moved
LEDGER's comms card right of the tank gauges and the warp button so it never covers them, and made the
end of the tour say INDUCTION COMPLETE with a green CLOSE button (it had looked like a skip). The engine is `story.Induction` with the goal checks in `story.GoalKind`; a slow step (the
autopilot trip, the first ore, the refinery wiring) can set its own `nudgeSeconds`. The HUD panel is
`ui.story.ObjectivePanel` (under the system panel, top left; two lines at most, so the cargo window
opens clear of it), and the pause menu has REPLAY INDUCTION. Skipping a running tour takes a second
click. Progress is saved in `StoryState.induction`; older saves never start the tour. Three story
events were added for steps that cannot be read off the game: `ITEM_SOLD`, `ITEM_BOUGHT` and
`HANGAR_STORED` (no step waits for `HANGAR_STORED` since phase 8 of the game review).

**Two more tours (2026-12-04).** The induction now lives in `config/tours/induction.yaml`, next to
two later tours that `story.Tours` offers in order, one at a time; skipping a tour counts as finishing
it, so nobody is locked out of the next.

- **Combat training** (`config/tours/combat_training.yaml`, 11 steps, 39 recorded lines) is offered
  once the induction is over, at the first scavenger sighting or ten minutes later. It buys and fits an
  autocannon, puts the weapons on hold (G), locks the training hulk, closes in, fires, orbits (O),
  destroys it and salvages the wreck. Homework: fit a shield generator.
- **The fabrication course** (`config/tours/fabrication.yaml`, 15 steps, 51 recorded lines) is offered
  once combat training is over, and then when the player has 250,000 CR and has found the Sol
  fabrication yard, or has placed a proto structure. It covers buying a blueprint, setting up the
  factory, the first job, the build menu, placing a proto structure and builder drones. A player who
  cannot yet afford a builder drone (64,000 CR since game review phase 11) finishes at that step (`onlyIf`), and the homework
  (finish the structure) covers the rest.

A tour's YAML sets its panel titles, its offer conditions (`offerWhen`: the tour it follows, then any
one of several sets of goals) and its homework goal. Saves keep each tour under its id
(`StoryState.tours`) and the fabrication yards found (`StoryState.found`).

LEDGER walks a new player through the game, one skill at a time, and moves on only when the player
has actually done each thing. The tutorial is built as the first user of a general **objective
engine**, which contracts (phase 3) and story missions reuse.

**In the story:** LEDGER still runs Halcyon's *New Contractor Induction* (revision 9, FC 251), written
for the seed fleet's crews. Halcyon has not existed for a century and a half; LEDGER runs it anyway,
because policy is policy.

### 2.1 The objective engine

- **A chain** is an ordered list of **steps** in YAML (`config/objectives.yaml`). The induction is one
  chain; a contract later is a short chain made from a template; a story mission is a hand-written
  chain.
- **A step** has:
  - a **goal**: one named check from a fixed library, with parameters (below);
  - an **objective line** for the HUD with the exact keys and buttons, such as
    `I FOR CARGO · CLICK THE MINING DRONE · DEPLOY`, and progress where it counts (`ORE 3 / 5`);
  - optional **comms lines**: *start* (when the step begins), *nudge* (once, if the goal is not met
    after `nudgeSeconds`) and *done* (when the goal is met);
  - an optional **pause** before the next step, so lines don't run into each other.
- **Spoken lines stay general; the objective line carries the specifics.** LEDGER says "open fleet
  command and assign the drone"; the HUD says `C · SELECT THE DRONE · ASSIGN DRONES ON THE ASTEROID'S
  CARD`. If a key or a button changes, only YAML text changes and nothing is re-recorded.
- **An objective panel** on the HUD shows the current step: the chain's name, the objective line and
  progress. It sits under the threat line, top-left, and gives way to combat warnings.
- **Saved:** for each active chain, the current step, and which chains are finished or skipped.

### 2.2 Watching what the player does

The engine checks the current step's goal **every half second** (cheap), from `StoryEvents.update`
like `StoryWatch` does. There are two kinds of goal:

1. **State goals** read what is already in `GameState`, compared with a small snapshot taken when the
   step began (so "ore in the hold" means *more* ore than at the start, not the starter cargo). Most
   steps use these and need **no new hooks**:

   | Goal | Reads |
   |---|---|
   | `SHIP_MOVED {km}` | the ship's distance from where the step began |
   | `CAMERA_USED` | the camera's yaw and zoom changed |
   | `TARGET_SELECTED {kind}` | `selectedTarget` (asteroid, station, gate, hostile) |
   | `WINDOW_OPEN {window}` | `inventoryOpen`, `fleet.open`, `fittingOpen`, `buildMenuOpen`, `galaxyMapOpen`, `refineryOpen`, `stationHangarOpen`, `marketMode` |
   | `DRONE_DEPLOYED {type}` | `deployedDrones` |
   | `DRONES_ASSIGNED` | a deployed miner with an asteroid target |
   | `CARGO_GAINED {item or group, n}` | `ship.inventory` against the snapshot |
   | `IN_TRADE_RANGE` | `activeStation` set |
   | `WARP_ENGAGED` | the warp drive is on |
   | `STRUCTURE_PLACED` | `playerStructures` grew |

2. **Event goals** for things that happen in a moment and leave nothing to read afterwards: an item
   sold, an item bought, a transfer to the hangar, a jump. These are new `StoryEvent`s raised where
   the action already succeeds, one line per site, exactly like phase 1's hooks: `ITEM_SOLD`,
   `ITEM_BOUGHT`, `HANGAR_TRANSFER`, `SYSTEM_JUMPED`. The engine remembers which events fired since the
   step began, so `EVENT {ITEM_SOLD}` is a goal like any other.

**Why not read the status banner.** `setStatus` has about 180 callers and a good number fire for
failures ("NOT ENOUGH CREDITS") as well as successes; its wording changes freely, and some actions
don't set it at all. Matching its text would break silently. The banner's call sites are still the
best map of **where** to put the event hooks, so the build starts from them.

### 2.3 The induction steps

The induction starts after LEDGER's new-game line. A two-button card asks **TAKE THE INDUCTION** or
**SKIP**. Each step is skipped automatically if its goal is already met when it starts ("Already done.
Moving on."), so an experienced player who races ahead is never held back.

| # | Step | Goal | Objective line (HUD) |
|---|---|---|---|
| 1 | Flight | `SHIP_MOVED {km: 2}` | `W A S D TO FLY · SHIFT FOR AFTERBURNER` |
| 2 | Camera | `CAMERA_USED` | `Q / E TO TURN THE VIEW · SCROLL TO ZOOM · TAB TO CHANGE FOCUS` |
| 3 | Targets | `TARGET_SELECTED {asteroid}` | `CLICK AN ASTEROID TO TARGET IT` |
| 4 | Life support | `WINDOW_OPEN {inventory}` | `I FOR CARGO · OXYGEN IS AIR · HYDROGEN IS FUEL` |
| 5 | Deploy a drone | `DRONE_DEPLOYED {mining}` | `IN CARGO, CLICK THE MINING DRONE · DEPLOY` |
| 6 | Fleet command | `DRONES_ASSIGNED` | `C FOR FLEET · SELECT THE DRONE · ON THE ASTEROID'S CARD PRESS ASSIGN DRONES` |
| 7 | First ore | `CARGO_GAINED {ore, 5}` | `WAIT FOR THE DRONE TO DELIVER · ORE 0 / 5` |
| 8 | Stations | `IN_TRADE_RANGE` | `TARGET A STATION · FLY WITHIN TRADING RANGE` |
| 9 | Hangar | `EVENT {HANGAR_TRANSFER}` | `ON THE STATION'S CARD PRESS INVENTORY · MOVE AN ITEM TO THE HANGAR` |
| 10 | Selling | `EVENT {ITEM_SOLD}` | `PRESS SELL ON THE STATION'S CARD · SELL SOME ORE` |
| 11 | Buying air | `EVENT {ITEM_BOUGHT: EL_O}` | `PRESS BUY · BUY OXYGEN` |
| 12 | Refinery | `WINDOW_OPEN {refinery}` | `PRESS REFINERY · ICE GIVES OXYGEN AND HYDROGEN · GAS GIVES XENON` |
| 13 | Warp | `WARP_ENGAGED` | `X FOR THE WARP DRIVE · IT BURNS XENON` |
| 14 | Galaxy map | `WINDOW_OPEN {galaxyMap}` | `M FOR THE MAP · GATES (J) ARE FREE · JUMPS COST XENON` |
| 15 | Building | `WINDOW_OPEN {buildMenu}` | `B TO BUILD · PLACE A STRUCTURE · ASSIGN BUILDERS ON ITS CARD` |
| 16 | Fitting and combat | `WINDOW_OPEN {fitting}` | `F TO FIT WEAPONS · T TARGETS THE NEAREST HOSTILE` |

After step 16 LEDGER signs the player off as a "certified contractor", and one objective stays on the
panel as homework: **BUILD YOUR FIRST STRUCTURE**, finished by phase 1's existing
`FIRST_STRUCTURE` event (and its line).

**Air during the induction.** The starter cargo holds about 20 minutes of oxygen, and the induction
reaches "buy oxygen" at step 11. If oxygen falls to the low-oxygen warning while the induction is
running, LEDGER releases a one-time **induction reserve** of 10 units with its own line. No pause, no
change to the survival rules, and the safety net is in the story.

### 2.4 Lines

**55 new LEDGER lines** (`vo_ledger_induction_<step>_<nn>`): a start, a nudge and a done line
per step, plus the offer, skip, resume-after-load, "already done", air-reserve and sign-off lines. The
full script is in `docs/voice-script.md` section 4.5. No other speaker is needed.

### 2.5 Replay and skipping

- **Skip** at the offer card, or at any time from the objective panel (hold-to-confirm, so it is not
  hit by accident). Skipping is saved.
- **Replay** from the controls screen ("REPLAY THE INDUCTION"). A replay starts at step 1 and
  auto-skips everything already met.
- **Loading a save mid-induction** resumes at the saved step with the resume line.
- **Old saves** never start the induction: it is only offered on a new game.

### 2.6 Build notes

- Classes in `spaceinc.story.objectives`: `Chain`, `Step`, `Goal` (the library, one small class per
  goal kind behind one interface), `StepSnapshot`, `Objectives` (runs the active chains),
  `ObjectivesConfigLoader`; `ui.story.ObjectivePanel` and the offer card; `save.StorySaves` grows an
  objectives block (`ObjectiveState` in the proto, optional).
- The induction is pure YAML on top of the engine, so steps can be reordered, re-worded or dropped
  without code changes.
- **Tests:** each goal against a hand-built `GameState`; a chain advancing, auto-skipping and
  nudging; the air reserve firing once; save round-trips mid-chain; skip and replay.
- **Out of scope:** contracts, rank and story missions (phase 3 and the story passes).

---

## Phase 3: Contracts and company rank

### 2.1 Objectives and contracts

- **Contracts use phase 2's objective engine.** A contract is a chain of one or two objectives built
  from a template, so it adds only the goals that need a place, an amount or a deadline: DELIVER
  (items to a place), BUILD (a structure type in a system), DESTROY (hostiles, or an outpost), DEFEND
  (a structure for N minutes), REACH (a system or body), SCAN (a body or a point of interest, from
  phase 4).
- **Contract boards** at stations. Each faction that owns stations posts contracts in its own voice,
  built from templates in YAML. A board offers 3 to 5 contracts and refreshes over time.
- Contracts pay credits and standing, and have a time limit. Failing or abandoning costs a little
  standing.
- **Tracked contracts** show on the HUD with progress ("HULL PLATES 120 / 400").
- The existing Federation patrol contract becomes one contract type on the same board.

### 2.2 Company rank

- Six ranks from the bible (Sole Trader to Sovereign Charter), earned by **net worth, contracts
  completed and milestones**, all in YAML.
- Each rank unlocks something visible. In phase 3 only ranks 1 to 3 have real unlocks, chosen so
  **nothing a current save already has is taken away** (rank is computed on load, and anything already
  built stays usable).
- A rank-up is a moment: a comms message from LEDGER or Okafor and a banner.
- **Company name and livery** are picked at rank 2: a colour pair used on structures and drones.

**After phase 3: Story pass 1 (Prologue and Act 1).** Designed in detail below ("Story pass 1 in
detail"), for STORY mode, after the two game modes ("Game modes in detail"). A first-launch prologue, LEDGER waking up, the
Okafor contract chain, the Kessler-Vance underbid, the scripted first contact with Rattle, and the
charter at the end of Act 1.

---

## Phase 4: Discoveries and the Archive

- **Points of interest** placed per system in YAML: wrecks (Halcyon, colony ship, Federation), dead
  stations, data caches, anomalies. They show on the system list once found.
- **Finding them:** some are visible, some need the ore scanner range or a new **survey scan** (hold
  on a body or a point of interest for a few seconds).
- **Salvaging** a point of interest gives loot (blueprints, Halcyon salvage, credits) and may unlock an
  **Archive entry**.
- **The Archive:** a codex window. Entries belong to chains ("The Severance Inquiry, 2 of 6"). A
  finished chain gives a reward. This is the main way to add lore to the game without missions.
- Wrecks from combat (`WreckField`) stay as they are: points of interest are hand-placed and lasting.

## Phase 5: Planets, stations and trade goods

- **Planet surveys:** scan a planet or moon from orbit to reveal its resources, habitability and
  anything hidden there. Each body gets a short description from YAML.
- **Planet outposts:** a new structure type placed **on** a body instead of in space: surface mining,
  gas giant harvesting (gas giants only), and later a settlement site. Built from the existing
  structure and materials flow.
- **Station identities:** every station gets a name, an owner faction and a market leaning from YAML.
  "NPC MARKET STATION" becomes, for example, "OKAFOR'S BUREAU, ALPHA CENTAURI (FEDERATION)".
- **New trade goods with a story:** Halcyon salvage, Holdout goods, and (from phase 8) Void cores, choir
  resin and well-glass. Each has a source, a lore line and markets that want it.

**After phase 5: Story pass 2 (Act 2).** The Holdouts at Tau Ceti, the Drift, the Sirius-B wrecks, the
Vega listening post, the Syndicate invoices and the Rigel reveal.

## Phase 6: Allies

- **Allied NPC ships** built on the hostile AI with the sides swapped: escorts you hire, Holdout militia
  defending their systems, convoys that trade between stations.
- **Hiring:** at FRIENDLY standing, a faction offers escorts for a fee and a time.
- **Convoys:** NPC freighters that travel between stations. They can be raided by hostiles and escorted
  by you (a contract), which makes the frontier feel inhabited.
- The Federation patrol becomes one kind of ally.

## Phase 7: Settlements and colonies

- Planet outposts grow into **settlements** once a system is secured and the Holdouts are FRIENDLY:
  colonists arrive, the settlement produces goods and asks for supplies and defence.
- **Colonies** under your charter at rank 4: they pay income, raise militia and have simple needs
  (supplies, safety). An unhappy colony produces less and complains on comms.

## Phase 8: Campaigns, player gates and the Choir

- **Campaigns:** chains of objectives against a faction across several systems, with allies joining.
  Each campaign changes the map when it ends: outposts gone for good, a faction pushed back or a deal
  signed.
- **Wells and player-built jump gates:** wells appear on the galaxy map near some stars. A gate is a
  megastructure built on a well with well-glass, and it links two systems permanently.
- **The Choir:** drifters in belts and leviathans in gas giants, with simple herd behaviour. They can
  be followed and harvested gently, or hunted. Hunting has standing costs.

**After phase 8: Story pass 3 (Act 3).**

## Phase 9: The endgame

- FOREMAN's comms, the Crab Pulsar relay, the Foundry campaign and the three ending switches. Each
  ending changes faction behaviour in the post-game.

Designed in detail below ("Phase 9 in detail"). 9a, 9b and 9c built on `feature/lore` (2026-12-04),
awaiting QA.

**After phase 9: Story pass 4 (Act 4, endings and the post-game).** Designed in detail below ("Story
pass 4 in detail"). 4a (the mission engine and the voices), 4b (before the choice) and 4c (after the choice) are built.

---

## Phase 1 in detail

**Status:** built on `feature/lore`, the one branch for every lore phase (2026-12-03), awaiting QA. What was
built differs from the plan below in these ways:

- **Voiced from the start.** Every comms line plays its recording from `audio/voice/` at the
  effects volume, and the card stays up until the line finishes. All 80 phase 1 lines are wired.
- **One config file**, `config/story.yaml`, holds both comms (speakers and line pools) and
  reputation (factions, bands, changes, effects). The classes live in `spaceinc.story`
  (`Story`, `StoryEvents`, `StoryWatch`, `Comms`, `CommsLog`, `Reputation`, `StoryEffects`), with
  the loaders in `spaceinc.config`, `ui.story` for the card and windows, and `save.StorySaves`.
- **Decisions on the open questions:** the comms card sits bottom-left above the flight readout;
  **L** opens the comms log and **N** the factions window; standing never locks you out of
  stations (prices, patrols, tribute and raids only).
- **Syndicate at ALLIED** skips half of the raids, sightings and harassment it would send, rather
  than "less frequent" by a timer. Friendly scavengers send none.
- **Federation prices** apply to sales at core stations (up to ±5%). Buying prices are unchanged.
- **A new game is quiet until it begins:** the story is muted at the title screen and while a
  save is applied, so loading never replays old events.

### New classes (proposed packages)

| Package | Classes |
|---|---|
| `spaceinc.story.comms` | `Speaker`, `CommsMessage`, `CommsLog`, `CommsEvents` (event → line pools, cooldowns), `CommsConfigLoader` |
| `spaceinc.story.factions` | `Standing`, `StandingBand`, `Reputation` (all standings, apply events, drift), `ReputationEvents` |
| `spaceinc.ui.hud` | `CommsCard` (the corner popup) |
| `spaceinc.ui.story` | `CommsLogWindow`, `FactionsWindow` |
| `spaceinc.save` | `StorySaves` (comms log, said-once lines, standings, met factions) |

### Config

- `config/comms.yaml`: speakers, and event line pools with cooldowns.
- Factions: extend the existing faction config with non-combat factions, a description line, starting
  standing and the standing changes per event.

### Hooks into existing code

Events are raised where they already happen (drone destroyed, tribute, raid, outpost destroyed,
distress, ship disabled, first visit, large sale), through one small `StoryEvents.raise(s, EVENT, ...)`
call each. Comms and reputation both listen. This keeps the hooks to one line per site.

### Effects of standing in phase 1

Federation price ±5% and patrol speed; Syndicate tribute price and raid frequency; scavengers stop
harassing at FRIENDLY. Everything else waits for later phases.

### Tests

Unit tests for standing maths and bands, drift, event-to-standing mapping, line cooldowns and
said-once lines, comms log capping, save round-trips, and each of the standing effects.

### Out of scope for phase 1

Contracts, rank, portraits and any story missions.

## Phase 3 in detail

**Status:** built on `feature/lore` (2026-12-04), awaiting QA. Section 3.8 lists where the build differs
from the design below. Decisions taken with the user: Delivery, Construction and
Bounty contracts (Defence waits; Survey needs phase 4, Escort needs allies in phase 6); frontier boards
post as **Independent brokers**; ranks 2 and 3 unlock **bigger contracts**, never take anything away;
the **company name and livery** are chosen at rank 2.

### 3.1 Contract boards

- **Where:** every Trade Exchange gets a **CONTRACTS** button on its station card, beside REPAIR. It
  opens the board window, which works from trading range like the market.
- **Who posts:** core Trade Exchanges post as the **Federation**; frontier exchanges post as
  **Independent** brokers. Independent contracts pay 30% more and move no standing. (The Act 2 story
  pass can hand frontier boards to the Holdouts or Proxima without code changes: the poster is YAML.)
- **What a board shows:** 3 to 5 contracts, refreshed one at a time every 20 minutes of play (a fresh
  board is never all new at once). Each row: the poster, a one-line brief in the poster's voice, the
  goal with amounts, the place, the pay, the standing, the time limit, and ACCEPT.
- **Tracked contracts:** up to 3 accepted at once. They show on the objective panel, under any running
  tour, one line each with progress: `DELIVER HULL PLATES TO PROCYON · 120 / 400 · 41 MIN`. A
  **CONTRACTS** tab in the comms log window lists them in full, with ABANDON.
- **The patrol contract** stays what it is, a paid service, not a job. It moves from the station card
  onto the top of every Federation board as a **SERVICES** row (HIRE PATROLS), same price and effect.

### 3.2 Contract types

Contracts are made from **templates** in `config/contracts.yaml`. A template names its poster, type,
size, the brief lines (several, picked at random), and the ranges the board draws from. Each type adds
one goal to the phase 2 goal library, so a contract is a one-step chain and the story missions can use
the same goals later.

| Type | Goal | Done when | Example brief |
|---|---|---|---|
| **Delivery** | `DELIVERED {item, n, station}` | the player presses DELIVER on the contract at the named station; partial deliveries count | "Bureau requisition 7-B: 400 hull plates to Alpha Centauri. Forms attached. Many forms." |
| **Construction** | `BUILT {structure, system}` | a structure of that type is completed in that system after the contract was accepted | "We need a storage depot at Procyon. Ours was repossessed. Long story." |
| **Bounty** | `KILLED {faction, n, system}` or `OUTPOST_DOWN {faction, system}` | phase 1's `HOSTILE_KILLED` and `OUTPOST_DESTROYED` events, counted from acceptance | "Six scavenger skiffs keep stripping our relay. Make it five. Then none." |

- **Pay:** Delivery pays the goods' market value times 1.4 plus a flat fee; Construction pays the
  structure's parts value times 1.3; Bounty pays a flat amount by size and tier. All in YAML.
- **Time limits:** 30 to 90 minutes of play by size. A contract that runs out **fails**: it costs a
  little standing with its poster (Federation -2) and LEDGER notes it. **Abandoning** costs the same.
  Delivered goods are not returned (the poster keeps what arrived and pays nothing).
- **Completion:** pays the credits at once, moves standing (Federation +3 small, +6 large), counts
  toward rank, and LEDGER (or Okafor, for large Federation jobs) says a line.
- **Tiers:** a board only posts what its system can support: Construction asks only for structure
  types the player could build; Bounty only appears where that faction raids (Scavengers in the core;
  Syndicate and outposts in the frontier).

### 3.3 Company rank

Ranks and their rules live in `config/ranks.yaml`. Rank is **earned once and never lost**, and is
computed on load for older saves from what they already have, so nobody starts a save below where
they were.

| Rank | Earned by (phase 3 placeholder rules) | Unlocks in phase 3 |
|---|---|---|
| **1. Sole Trader** | Start | Small contracts on every board |
| **2. Licensed Contractor** | 1 contract completed and 1 structure built, **or** a net worth of 500,000 CR | Large contracts (about 3x the size and pay); the company name and livery |
| **3. Charter Company** | 10 contracts completed and a net worth of 2,000,000 CR | Bounty contracts against outposts; frontier boards post large contracts; the jump drive needs only three quarters of a xenon tank |

- **Net worth** is the measure the threat director already uses (`combat.threat.NetWorth`: credits plus
  half the sale value of goods, drones, mods and structures). It moves to a shared package so rank and
  threat read the same number.
- **Older saves** have no contracts, so they reach rank 2 by net worth at most; rank 3 needs contracts.
- The story pass replaces rank 3's rule with the Act 1 finale (Okafor's frontier charter), as the
  bible says; ranks 4 to 6 are in `ranks.yaml` with no rule yet, shown as locked.
- **A rank-up is a moment:** a banner across the top of the HUD (`RANK 2 · LICENSED CONTRACTOR`), a
  line from Okafor (the Bureau issues the licence) and one from LEDGER, and a new card in the factions
  window showing the rank, the next rank's requirements and progress toward them.

### 3.4 Company name and livery

At rank 2, after the rank-up lines, a card asks for a **company name** (up to 24 characters, default
`HALCYON SALVAGE`) and a **livery**: one of 8 colour pairs (primary and trim). Both can be changed
later from the factions window. The primary colour tints drone hulls and structure panels; the trim
colours their lights and the HUD's company line. The name appears on the HUD, in contract briefs
("Contractor: HALCYON SALVAGE") and in the factions window. Saved with the story state.

### 3.5 Lines

Board briefs are **text only** (there will be dozens, and they change freely). Spoken lines, about 26:

- **LEDGER** (about 18): contract accepted (3), completed (3), failed or abandoned (3), ten minutes
  left (3), board refreshed with a large contract (2), rank 2 and rank 3 (1 each), livery prompt (1),
  livery chosen (1).
- **Okafor** (about 8): large Federation contract completed (3), rank 2 licence (1), rank 3 charter
  (1), a failed Federation contract (3).

### 3.6 Build notes

- `story.contracts`: `Contract` (an accepted contract and its progress), `ContractBoard` (one per
  station, its offers and refresh clock), `Contracts` (all boards, the tracked list, completion and
  failure), `ContractTemplates` and `ContractsConfigLoader`; `story.Rank` and `RanksConfigLoader`.
- UI: `ui.story.ContractBoardWindow`, a CONTRACTS tab in `CommsLogWindow`, contract lines in
  `ObjectivePanel`, the rank banner and the name-and-livery card; the patrol row on the board.
- Saves: `StoryState` gains `contracts` (boards, tracked contracts, completed count), `rank`,
  `company_name` and `livery`, all optional; older saves get neutral defaults and a computed rank.
- New story events: `CONTRACT_ACCEPTED`, `CONTRACT_COMPLETED`, `CONTRACT_FAILED`, `RANK_UP`, so
  reputation changes and lines stay in YAML like phase 1's.
- **Tests:** each goal against a hand-built game; a board offering, refreshing and respecting rank;
  delivery in parts; failing on time; abandoning; pay and standing; rank from net worth on load; rank
  never dropping; save round trips; the livery colour reaching drones and structures.
- **Build order:** (1) templates, boards and Delivery with the board window; (2) tracking, failure and
  pay; (3) Construction and Bounty; (4) rank and the rank-up moment; (5) name and livery; (6) lines.

### 3.7 Out of scope for phase 3

Defence, Escort and Survey contracts; ranks 4 to 6 rules and unlocks; story missions; Holdout or
Proxima boards; contract chains longer than one step.

### 3.8 As built (2026-12-04)

Where the build differs from 3.1 to 3.6:

- **One config file:** templates, posters, ranks and liveries are all in `config/company.yaml`, read by
  `config.CompanyConfigLoader` into `CompanyRules`. There is no `contracts.yaml` or `ranks.yaml`.
- **Code lives in `spaceinc.company`:** `Company`, `CompanyRank`, `Contracts`, `ContractBoard`,
  `ContractMaker`, `ContractPlaces`, `ContractStations`, `Contract` and `ContractTerms`, not in `story`.
  Contracts check their own progress from story events (`Contracts.heard`) and from finished
  structures (`Contracts.built`); they are not goals in the phase 2 goal library.
- **One contracts window** (`ui.company.ContractsWindow`), opened with **H** or the **CONTRACTS** button
  that replaced the patrol button on a Trade Exchange's card. It shows the company line and rank
  progress, the board of the station it was opened at, and the contracts held with DELIVER and a
  two-click ABANDON. There is no CONTRACTS tab in the comms log, and no rank card in the factions window.
- **The patrol service** sits at the top of every Federation board, as designed; `PatrolContractButton`
  is gone and its logic is `ui.company.PatrolHire`.
- **Deliveries come from the ship's hold** only, and DELIVER shows only within trading range of the
  contract's station.
- **Boards are not saved.** A loaded game posts fresh boards; held contracts, the completed count, rank,
  name and livery are saved in a new `CompanyState` (field 17 of `SaveGame`), not in `StoryState`.
- **Default name `SPACEINC`**, not HALCYON SALVAGE. Names are upper case, with single spaces.
- **Livery:** the primary colour tints finished structures and drones; the trim colour shows only on the
  company card. The name and livery are changed from the COMPANY button in the contracts window.
- **Rank 3's jump bonus** leaves a quarter of the xenon tank after a drive jump (the drive uses 75%).
- **Net worth** stays in `combat.threat.NetWorth`, now public, rather than moving package.
- **Lines:** 23 recorded, not 26. The "board refreshed with a large contract" and "livery prompt" lines
  were dropped (the card opens by itself after the rank-up lines). Events added: `CONTRACT_ACCEPTED`,
  `CONTRACT_COMPLETED`, `CONTRACT_FAILED`, `CONTRACT_EXPIRING`, `RANK_UP` and `LIVERY_CHOSEN`. The
  lines are in `docs/voice-script.md` section 4.9.
- **Tests:** `CompanyConfigLoaderTest`, `ContractMakerTest`, `ContractsTest`, `CompanyTest` and
  `CompanySavesTest`, and the full-save round trip now carries a company. The livery reaching drones
  and structures is not tested (it is in the renderer); check it in QA.

## Phase 4 in detail

**Status:** built on `feature/lore` (2026-12-04), awaiting QA. Section 4.10 lists where the build
differs from the design below. Decisions taken with the user: hidden sites show as
**signals** and are identified with a **survey scan**; the **ship salvages** a site's data and loot while
**mining drones strip** big wrecks for Halcyon salvage; **one site per system** with **3 Archive chains**;
**Survey and Salvage contracts** join the phase 3 boards.

### 4.1 Points of interest

- **What they are:** hand-placed, lasting sites in `config/discoveries.yaml`, one or more per system.
  Kinds: **WRECK** (Halcyon, colony ship, Federation), **DEAD_STATION**, **DATA_CACHE** and **ANOMALY**.
  Each has an id, system, kind, a position (an orbit around a named body, or a fixed point), a name, a
  one-line description, whether it starts **visible** or **hidden**, its loot, and the Archive entry it
  unlocks, if any.
- **On the map:** found sites get a new **SITES** tab in the object list (beside PLANETS, STATIONS,
  SHIPS, DRONES), can be targeted, and draw as a marker in space with their own small model per kind.
  Combat wrecks (`WreckField`) are untouched: those drift away, sites do not.
- **States:** HIDDEN → SIGNAL → FOUND → SALVAGED. A salvaged site stays on the map, marked done.

### 4.2 Finding: signals and the survey scan

- **Visible sites** are FOUND from the start, like stations.
- **Hidden sites** become a **SIGNAL** the first time the ship enters their system: the SITES tab shows
  `UNIDENTIFIED SIGNAL`, with a rough location (a sphere drawn in space, about 60 km across, centred off
  the true spot) and the distance to it. LEDGER mentions it.
- **Survey scan:** within scan range of a signal (40 km base), **hold V** for 4 seconds. A ring fills on
  the HUD; moving out of range or releasing V cancels it. When it completes the site is FOUND, named, and
  its marker drawn at the true spot.
- **Survey scanner mod** (UTILITY slot, sold at Trade Exchanges): Mk I doubles scan range and halves
  scan time. A Mk II drops in the frontier like the other Mk II blueprints.
- **Anomalies** can only be scanned, not salvaged: the scan itself is the discovery (a reading, an
  Archive entry, sometimes credits from the Bureau for the data).

### 4.3 Salvaging

- **The ship salvages:** within trading range (22 km) of a FOUND site, its card shows **SALVAGE**. It is a
  timed action (8 to 20 seconds by kind) that cancels if the ship leaves range. When done it gives the
  site's loot straight to the hold (or a hangar's overflow rule, as kill drops do): blueprints, credits,
  mods, data cores, and unlocks the Archive entry.
- **Drones strip big wrecks:** WRECK and DEAD_STATION sites also hold **Halcyon salvage**, a new item
  (`HALCYON_SALVAGE`, sold at any market, more in the core). Mining drones strip it exactly as they strip
  combat wrecks today, at the site's own amount; a stripped site stays on the map.
- **Data cores:** `DATA_CORE` is a new item. It is loot from some sites and counts as the delivered item
  for Salvage contracts. It sells for a modest price if the player does not need it.

### 4.4 The Archive

- **A codex window** (**U**), styled like the comms log: chains on the left with progress (`THE
  SEVERANCE INQUIRY · 2 / 6`), entries on the right. Locked entries show as `[ENCRYPTED]` with a hint
  of where to look ("Something in VEGA still remembers.").
- **Entries** are text only, in `config/archive.yaml`: a title, a date (`FC 263`), a source ("Federation
  inquiry, file 7, page 3") and two or three short paragraphs, sentence case. Redactions are written
  into the text (`████`).
- **Chains** finish with a **reward** given at once: a blueprint, credits or standing, all in YAML.
- **Unlocked by** salvaging or scanning a site. The engine also lets a contract or (later) a story
  mission unlock an entry, so the story pass can use the same Archive.
- **Placeholder chains** (from the bible, about 15 entries in all; the story pass rewrites them):
  1. **The Severance Inquiry** (6): Vega, Centauri's gate research archive, Federation wrecks. Reward: a
     blueprint.
  2. **Seed Fleet Logs** (5): Halcyon wrecks in Sirius-B, Teide, Rigel and the deep frontier; FOREMAN's
     first flat corporate entries. Reward: credits and a Mk II blueprint.
  3. **The Gate Century** (4): the Federation's own history, from core sites. Reward: Federation standing.

### 4.5 Content: one site per system

About 16 sites, each tied to the system's line in the bible (section 5.2): for example a Bureau data
cache at Centauri, the dead listening post at Vega, the seed depot graveyard at Sirius-B, a colony ship
wreck at Tau Ceti, a Halcyon half-structure at Rigel, a Choir anomaly at Betelgeuse. Core sites are
mostly visible; frontier sites are mostly hidden. Loot scales by tier.

### 4.6 Survey and Salvage contracts

Two new types on the phase 3 boards, from templates in `config/company.yaml`:

| Type | Done when | Example brief |
|---|---|---|
| **Survey** | the named number of signals in a system are scanned (any FOUND by scan after acceptance counts) | "Bureau cartography wants {amount} signals in {system} identified. Bring readings, not stories." |
| **Salvage** | a `DATA_CORE` is delivered to the posting exchange, from any salvaged site | "Recover a data core from the {system} wrecks. Halcyon made them to last. We'd like to know why." |

Survey contracts appear only where unscanned signals remain; Salvage only where an unsalvaged site
with a data core exists. Rank 1, small sizes; large ones at rank 2.

### 4.7 Lines

The Archive itself is text. Spoken lines, about 18, all LEDGER: a signal detected (3), a site
identified (3), salvage complete (3), an Archive entry unlocked (3), a chain finished (one per chain, 3),
the survey scanner first fitted (1), and a first visit to a dead site (2). Survey and Salvage contracts
use the phase 3 contract lines.

### 4.8 Build notes

- **Package `spaceinc.discovery`:** `Site` (a placed point of interest and its state), `Sites` (all
  sites, signals, scanning and salvaging), `SurveyScan` (the hold-to-scan action), `Archive` (unlocked
  entries and chains); `config.DiscoveryRules` and `ArchiveRules` with their loaders.
- **UI:** a SITES tab in the object list, a site card with SALVAGE, the scan ring on the HUD, signal
  spheres and site markers in the scene, and `ui.discovery.ArchiveWindow`.
- **Saves:** a new `DiscoveryState` (site states, amounts stripped, unlocked entries, chains rewarded),
  optional; older saves start with every site in its starting state.
- **Story events:** `SIGNAL_DETECTED`, `SITE_FOUND`, `SITE_SALVAGED`, `ARCHIVE_UNLOCKED`, `CHAIN_COMPLETE`.
- **Contracts:** `Contracts.heard` counts `SITE_FOUND` for Survey; Salvage is a Delivery of `DATA_CORE`.
- **Tests:** config validation (every site's system, body, loot and entry exist; every chain's entries
  exist); signal on arrival; scan range, time and cancel; salvage timing, loot and cancel; drones
  stripping a site; Archive unlocks and chain rewards given once; Survey and Salvage contracts; save
  round trips and old saves.
- **Build order:** (1) sites, config and the SITES tab; (2) signals and the survey scan; (3) salvaging
  and drone stripping; (4) the Archive and chains; (5) contracts; (6) content and lines.

### 4.9 Out of scope for phase 4

Planet surveys (phase 5), Choir creatures (phase 8), story missions, randomly generated sites, and
sites that change over time.

### 4.10 As built (2026-12-04)

- **Scan feedback** is a centred progress bar on the HUD (also used while salvaging), not a ring
  around the signal.
- **No Mk II survey scanner.** One `SURVEY_SCANNER` utility mod doubles scan range and halves scan
  time.
- **Halcyon salvage** is an ore (`HALCYON_SALVAGE`, yields Ti, Cu, Y and Pt), so drones mine it like
  any deposit. **DATA CORE** is the first trade good.
- **Sites sit on a planet's orbit path** at a fixed angle; they do not orbit with the planet.
- **Survey contracts** count signals in the board's own system and its gate-linked systems.
- **The object list has five tabs**: SITES joins PLANETS, STATIONS, SHIPS and DRONES.
- **A chain's blueprint** goes into the hold; if there is no room it is kept as owed and delivered
  once there is.
- **Salvage is refused** when the loot will not fit in the hold ("NO ROOM IN THE HOLD").
- **Keys:** V holds the survey scan; U opens the Archive.
- **Lines:** 18 LEDGER lines, recorded (voice script section 4.10).

## Phase 5 in detail

**Status:** built on `feature/lore` (2026-12-04), awaiting QA. Section 5.9 lists where the build
differs from the design below. Decisions taken with the user: planets and moons are
surveyed with the phase 4 **V scan**, and the ores already shown stay shown (a survey adds hidden
extras); **surface mines and gas harvesters** are the outposts; **existing stations** get identities,
with no new stations; **Holdout goods and outpost goods** are the new trade goods (phase 8 goods wait).

### 5.1 Planet surveys

- **How:** with no signal in scan range, holding **V** with a planet or moon targeted surveys it,
  if the ship is within its radius plus the scan range. A survey takes twice a signal scan's time;
  the Survey Scanner shortens it the same way. The same centred HUD bar shows progress.
- **What it reveals** (from a new `config/bodies.yaml`, keyed by system and body name; bodies not
  listed get a default by category):
  - a **description** of a line or two, shown on the target card;
  - **habitability**: UNINHABITABLE, MARGINAL or HABITABLE (unused until phase 7, but shown);
  - on some bodies, a **hidden deposit** (an extra ore at a set purity), added to the body's ores;
  - on a few bodies, a **surface site**: a phase 4 site placed on the body, which becomes a signal
    when the body is surveyed instead of when the system is entered.
- **Pay:** the Bureau buys survey data: a small fee per body (`surveyPay`), more for a HABITABLE one.
- **Before a survey** the card shows "UNSURVEYED · HOLD V TO SURVEY"; the PLANETS tab marks bodies
  surveyed. Survey contracts (phase 4) count surveyed bodies as well as identified signals.

### 5.2 Planet outposts

- Two new structure types, built **on** a body rather than in orbit: a **SURFACE MINE** (any solid
  planet or moon) and a **GAS HARVESTER** (gas giants and ice giants). The body must be surveyed first,
  and each body takes one of each.
- **Placing:** the Build menu (B) offers them only while a suitable body is targeted and the ship is
  near it. An outpost sits on the surface at the angle facing the ship and moves with the body.
- **Building** works as for other structures: builder drones deliver the parts.
- **Working:** a finished outpost extracts a few units a minute from the body's ores, weighted by
  purity, into its own store (a cap set in YAML). A surface mine yields the body's ores; a gas
  harvester yields the new outpost goods (5.4). A full store stops it, and LEDGER says so once.
- **Collecting:** the ship takes the store from the outpost's card when in range, or hauler drones
  move it on their existing routes.
- **Danger:** hostiles may attack outposts as they attack other structures.

### 5.3 Station identities

- A new `config/stations.yaml` gives each existing station a **name**, an **owner faction**, a short
  **description**, and optionally its **keeper** (a character from `story.yaml`).
- **Display:** "OKAFOR'S BUREAU, ALPHA CENTAURI (FEDERATION)" on the target card, object list, map and
  market window. The target category becomes "TRADE EXCHANGE · <OWNER>".
- **Market leaning:** a station lists item categories or items it **wants** (it pays more, e.g. +25%)
  and ones it **has** (it sells them cheaper, e.g. -15%). This scales the prices that already exist
  per station, on top of the existing falling demand.
- **Standing matters:** a station whose owner is HOSTILE to the company refuses to trade, and LEDGER
  says why. The Federation owns the core exchanges; frontier exchanges are split between Independent
  brokers, the Holdouts, the Syndicate, Kessler-Vance and Orbis.

### 5.4 Trade goods with a story

- **Holdout goods**, sold cheaply at Holdout stations and wanted in the core: e.g. preserved food,
  hand-built tools and frontier textiles.
- **Outpost goods**, from gas harvesters only: e.g. helium-3 from gas giants and volatile ices from
  ice giants, wanted by factories and Federation exchanges.
- Every good gets a **source** and a **lore line** in `items.yaml`, shown on its item card and in the
  market. Stations' leanings (5.3) decide who wants it.
- Void cores, choir resin and well-glass wait for phase 8.

### 5.5 LEDGER lines

About 15 new lines: the first body surveyed, a habitable world, a hidden deposit, a surface site
found by survey, an outpost coming online, an outpost's store full, a station refusing to trade, and
the first Holdout goods bought. Recorded with LEDGER's voice, as for phase 4.

### 5.6 Saves

New optional state: surveyed bodies; outposts as structures with the body they sit on and their
angle; nothing for stations (their identities come from YAML). Old saves load with nothing surveyed.

### 5.7 Build order

(1) bodies.yaml and planet surveys; (2) station identities and market leanings; (3) the new goods;
(4) outposts; (5) survey contracts counting bodies; (6) lines and docs.

### 5.8 Out of scope for phase 5

Settlements and colonies (phase 7), new stations, phase 8 goods, landing on bodies, and outposts that
need power or crews.

### 5.9 As built (2026-12-04)

- **One new station after all:** THE LONG TABLE, a Holdout market at Tau Ceti (asked of the user while
  building, as nothing sold Holdout goods). It sells only the three Holdout goods. Every other station
  is an existing one with a name and an owner; Sirius is owned by Orbis and Procyon by Kessler-Vance.
- **No station descriptions or keepers.** The target category reads "TRADE EXCHANGE · SOLAR
  FEDERATION, SOL SYSTEM" and the faction line names the owner.
- **A good's source is the start of its description** in `items.yaml`, not a separate field. The new
  goods are their own `GOODS` category.
- **Helium-3 is METALLIC_HYDROGEN**, as helium-3 already exists as an element.
- **Survey pay** is in `bodies.yaml` (`survey: pay, habitablePay`), with the survey time as a factor
  of the signal scan's.
- **Outposts produce in any system**, not only the one the ship is in, and a mine's output is weighted
  by each ore's share. *(Since game-review phase 6, purity sets an outpost's rate: `perMinute` times
  its body's purity yield, fixed when it is placed and saved as `yield_factor`. Older outposts keep ×1.)* The Build menu lists both outposts ("ON TARGET") and places one
  at once on the targeted body; it then needs builder drones like any proto structure.
- **Three surface sites:** Ares Shaft One on Mars, a landing beacon on Tau Ceti e and a foundation
  pylon on Rigel II. A surface site is not counted as a signal until its body is surveyed.
- **Survey contracts** count bodies surveyed as well as signals identified, so a board always has
  something to survey.
- **Lines:** 17 LEDGER lines, recorded (voice script section 4.11).

## Phase 6 in detail

**Status:** built on `feature/lore` (2026-12-04), awaiting QA. Section 6.9 lists where the build
differs from the design below. Decisions taken with the user: **any FRIENDLY faction**
hires out escorts, which follow the ship for a few hours; **in-system convoys** with a new ESCORT
contract; **Holdout militia at Tau Ceti** at FRIENDLY standing; and **allies can be lost**: hostiles
fight them as they fight the player's drones.

### 6.1 One kind of allied ship

- The Federation patrol's `PatrolShip` becomes a general **`AlliedShip`**: a hull and shield, one or two
  guns, a faction, a role (PATROL, ESCORT, MILITIA, FREIGHTER) and what it is doing, shown on its card.
- **Config:** a new `config/allies.yaml` lists allied hulls by faction (name, hull, shield, speed, guns),
  and the rules for each role (response times, escort fees and hours, convoy sizes).
- **Targeting:** allies show on the SHIPS tab, can be targeted for their card, and are drawn like
  hostiles in their faction's colour. The player's weapons never lock on to them.
- **Being shot:** an `AllyPrey` joins the ship, drones and structures as something hostiles hunt. A
  hostile goes for the nearest thing it may attack, so allies draw fire away from the drones. A
  destroyed ally leaves a wreck like a hostile does, with no loot.
- **Fighting:** allies pick the nearest raider, as patrol cutters do now, and fire through
  `AlliedGunnery`. The Federation patrol keeps its rules and becomes the PATROL role.

### 6.2 Hired escorts

- **Where:** a station's contract board offers **ESCORTS** as a service (like PATROLS on Federation
  boards) when the company is FRIENDLY or better with the station's owner. Federation, Orbis,
  Kessler-Vance and the Holdouts each hire out their own hull: cheap cutters, insured frigates, heavy
  yard ships, or militia boats.
- **Terms:** a fee for a few hours of play time (set in YAML, cheaper at ALLIED). Two ships per hire,
  one hire at a time.
- **Behaviour:** escorts fly in formation with the ship, follow it through gates and jumps (they arrive
  just after it), and fight raiders that come within range of the ship or its drones. When the time
  runs out they say goodbye and leave. If every escort is destroyed, the hire ends with no refund.
- **Standing:** finishing a hire with ships alive is a small standing gain with that faction; losing
  them all is a small loss.

### 6.3 Convoys

- **What:** now and then in a system with two or more stations, or a station and a gate, a convoy of
  two or three freighters (owned by the stations' factions) flies between them at freighter speed.
  Convoys exist only in the system the ship is in; leaving the system ends any convoy there.
- **Raids:** while a convoy is under way, the threat director may send a raid at the convoy instead of
  at the player's assets. Freighters cannot fight; they flee towards their destination.
- **ESCORT contracts:** a new contract type. "ESCORT A CONVOY FROM X TO Y IN Z": the contract starts
  the convoy when the player is near its start, and is met if at least one freighter arrives. Losing
  all of them fails it. Pay scales with the number that arrive.
- **Without a contract:** saving a convoy under attack still earns a little standing with its owner.

### 6.4 Holdout militia

- At **Tau Ceti**, when raiders appear and the company is FRIENDLY or better with the Holdouts,
  militia boats launch from THE LONG TABLE and fight, as the Federation patrol does in the core. They
  answer faster at ALLIED. Below FRIENDLY they stay home.

### 6.5 LEDGER lines

About 15 new lines: the first escort hired, escorts arriving and leaving, an escort lost, the
militia answering, a convoy spotted, a convoy under attack, a convoy delivered, a convoy lost.

### 6.6 Saves

New optional state: the running escort hire (faction, time left, ships alive and their hulls) and any
held ESCORT contract. Convoys, militia and patrols in flight are not saved; a convoy contract restarts
its convoy when loaded. Old saves load with no escorts.

### 6.7 Build order

(1) `AlliedShip`, `allies.yaml` and the patrol moved over to it; (2) allies as prey, cards and the
SHIPS tab; (3) escort hiring; (4) Holdout militia; (5) convoys and ESCORT contracts; (6) lines, docs
and tests.

### 6.8 Out of scope for phase 6

Convoys that travel between systems, allied fleets the player commands directly, escorts in the
player's own colours (player-built warships), and attacking allies on purpose.

### 6.9 As built (2026-12-04)

- **The patrol's gun and speed moved to `allies.yaml`.** The FEDERATION hull now arms patrols and
  Federation escorts alike. The patrol block in `items.yaml` keeps only the response and the contract.
- **Convoys run only in the core.** They need two or more stations or gates in the system, and only
  the core has gates. ESCORT contracts are Federation templates (fed_escort_small and
  fed_escort_large), so they too are posted only in the core. A gate is named "THE X GATE".
- **An ESCORT contract's amount is its freighter count.** The pay is scaled by how many freighters
  arrive, and the contract fails if none do. Its convoy sets out once the ship is within 40 km of the
  start station. If the ship leaves the system, the convoy is let go and sets out again on its return.
- **Local convoys are raided by chance** (40%, 25 to 50 s after setting out) by the system tier's
  raiders. If one is attacked and still arrives, the station's owner gains standing.
- **Escorts respawn at full hull** after a jump or a load. The save keeps only the faction, the end
  time and how many are still alive. Patrols, militia and convoys in flight are not saved.
- **The militia answers only raiders at Tau Ceti.** It launches from THE LONG TABLE.
- **Allies are picked from the SHIPS tab, not by clicking in 3D.** They have a target card showing
  faction, state and hull, plus the minutes of hire left for an escort.
- **Allied wrecks carry no salvage.**
- **15 LEDGER lines** were recorded (voice script section 4.12).

## Phase 7 in detail

**Status:** built on `feature/lore` (2026-12-04), awaiting QA. Section 7.11 lists where the build
differs from the design below. Decisions taken with the user:
- **Secured** means three things: the company has a working surface outpost on the body, the system
  has no standing hostile outpost, and the company is FRIENDLY or better with the Holdouts.
- **Needs** are supplies and safety, which set a simple 0-100 mood.
- Settlements go on **frontier MARGINAL and HABITABLE worlds**.
- **Founding the first settlement** raises the company to rank 4, FRONTIER CONCERN. Colonies need
  rank 4.

### 7.1 The ladder

Each step builds on phase 5. A body moves along the ladder **surveyed → outpost → settlement →
colony**, and a body holds only one settlement.

- **Where:** surveyed frontier bodies (outside the core) of MARGINAL or HABITABLE habitability. In
  today's `bodies.yaml` these are Tau Ceti F, Vega II, Proxima B, Rigel II and Zeta Puppis II.
  - Tau Ceti E is the Holdouts' own home and is never offered.
  - Core worlds are already settled.
- **Secured:** the three conditions above. The settlement's card lists any that are missing, for
  example "NEEDS: A WORKING OUTPOST ON THIS WORLD".
  - In tier 3 and above, this means destroying the system's raider outpost first.
  - Once a settlement stands, the faction **stops rebuilding** that outpost. The settlement keeps the
    system secured, unless the settlement itself is lost (7.5).

### 7.2 Founding a settlement

- **How:** with a secured body targeted and the ship near it, the Build menu offers **SETTLEMENT**.
  - Founding costs a fee (credits plus a few goods: hull plates and preserves, set in YAML).
  - It sends word to the Holdouts.
- **Arrival:** after a few minutes, a small Holdout colony convoy arrives at the body from the
  system's edge. It reuses phase 6's convoy freighters and can be raided.
  - If the freighters land, the settlement stands.
  - If every freighter is lost, the fee is lost and the Holdouts are unhappy.
- **On the world:** a settlement is a structure on the body, as an outpost is. It has its own
  model: a cluster of domes.
- **Rank:** the first settlement founded makes the company **FRONTIER CONCERN** (rank 4). This adds
  a `settlements` need to `company.yaml`.

### 7.3 What a settlement does

- **Produces** Holdout goods (preserves, tools, textiles) into its own store, a few units a minute,
  scaled by mood. A HABITABLE world produces more than a MARGINAL one.
  - The ship or hauler drones collect from the store, as for outposts.
- **Defends itself:** while mood is above a threshold, it launches militia boats against raiders in
  its system, as the phase 6 militia does at Tau Ceti. One militia code drives both.
- **Raises Holdout standing** a little each hour while its mood is good.

### 7.4 Colonies

- **Raising:** at rank 4, a settlement whose mood has stayed good for a while can be raised to a
  **colony under the company's charter**, from its card, for a larger fee.
- **Pays income:** credits every hour of play, scaled by mood, as a tax. LEDGER reports it.
- **Bigger:** it raises more militia, produces more, and needs more.
- **Has opinions:** a colony speaks on comms as its own speaker, an elected **colony warden**, for
  example "HOLDFAST WARDEN". It thanks the company, complains, and asks for things.

### 7.5 Needs and mood

- **Supplies:** each settlement or colony wants a short list of goods delivered every few hours.
  - The list is set in YAML per level. For example, a settlement wants hull plates and volatile ices
    (water), and a colony also wants metallic hydrogen.
  - Deliveries are made from the card, or by hauler drones on a route ending at it.
  - Each delivered need lifts mood. Each one left unmet when it falls due lowers mood.
- **Safety:** each raid on the system lowers mood, and more if the settlement takes damage. Each
  raider destroyed near it lifts mood a little.
- **Mood 0-100:**
  - Mood scales production and income.
  - Below a threshold the settlement stops its militia and **complains on comms**.
  - At 0 a colony falls back to a settlement, and a settlement **leaves**: the colonists go home and
    the body is free again.
- **Damage:** a settlement can be attacked as structures are. Destroyed, it is lost, at a large
  standing cost with the Holdouts.

### 7.6 Lines and comms

- **About 15 LEDGER lines:**
  - founding, the colony convoy landing or lost, the first settlement (rank 4), raising a colony;
  - mood falling, a settlement leaving or destroyed, a need met, income paid.
- **About 8 lines from the colony warden,** a new speaker with a designed voice:
  - thanks, a supply request, a complaint about raids, a plea when mood is low.
- **Mother Sorensen** speaks once when the first settlement is founded, if her voice exists by then.
  *Done in game review phase 10 (`vo_sorensen_settlement_founded_01`, not recorded yet: it plays a silent
  placeholder and shows on the comms card).*

### 7.7 UI

- **Settlement card:**
  - level, mood bar, store, and the next need with when it is due;
  - buttons: FOUND, DELIVER, COLLECT, RAISE TO COLONY.
- **Object list:** settlements show on the STRUCTURES tab, marked SETTLEMENT or COLONY.
- **Galaxy map:** a small marker on each system with a settlement.
- **Company window:** a SETTLEMENTS list with each one's mood and income.

### 7.8 Saves

New optional state, saved per settlement:
- body, level, mood, store and hitpoints;
- when each need is next due;
- any colony convoy in flight, saved as "landing at".

Old saves load with none.

### 7.9 Build order

1. `settlements.yaml`, the secured check and the founding flow, with the convoy reused from phase 6.
2. Production, store and collecting.
3. Needs, mood and deliveries.
4. The shared militia.
5. Colonies and income.
6. Rank 4, then UI, saves, lines and tests.

### 7.10 Out of scope for phase 7

- Population numbers and housing.
- Settlements in the core.
- Player-chosen settlement names (a name is picked from a Holdout list).
- Treaties (cut from the bible in the game review's phase 3, not deferred).
- Colonies of other factions.
- Kessler-Vance lobbying against the charter (story pass 3).

### 7.11 As built (2026-12-04)

- **Founding needs rank 3** (CHARTERED), so the climb to FRONTIER CONCERN stays in order. A rank the
  company already holds now counts as earned, so a later rank's needs are checked on their own.
- **The fee:** 50,000 CR, 20 hull plates and 10 Holdout preserves from the hold. Colonists set out
  90 s later in two Holdout freighters, 300 km out from the body. If none land, Holdout standing
  drops by 4. A landing in flight is saved and flies again when the ship is back in that system.
- **The secured check shows on the status line** when SETTLEMENT is chosen from the Build menu, for
  example "NEEDS: FRIENDLY STANDING WITH THE HOLDOUTS". It is not shown on the body's card.
- **A settlement is a player structure** with 6,000 hull. Raiders knock it out rather than destroy
  it: it goes offline, its mood drops by 30 once, and builders repair it as any other structure.
  Each hit it takes costs 0.5 mood.
- **Needs are taken from the settlement's own store** when they fall due. A settlement needs 10 hull
  plates every 2 hours and 20 volatile ices every 90 minutes; a colony also needs 10 metallic hydrogen
  every 3 hours. A need met lifts mood by 8, one missed lowers it by 12. The card's DELIVER button
  tops the store up from the hold, within 80 km. *Game review phase 10:* a logistics drone can be given
  a settlement, and keeps one of each of its needs in store, fetched from the player's other storages;
  off-screen as well.
- **Safety:** a raid starting in the system lowers mood by 6; driving it off while the settlement still
  works lifts mood by 4. This replaces "each raider destroyed lifts mood".
- **Production:** 2 goods a minute (4 for a colony), times 1.5 on a HABITABLE world, scaled by mood,
  into a store of 60 (120). Only its own goods count toward the store limit. The card's INVENTORY
  button opens the store; there is no separate COLLECT button.
- **Colonies:** raised from the card at rank 4, after 30 minutes at mood 70 or more, for 150,000 CR,
  40 hull plates and 20 metallic hydrogen. A colony pays up to 20,000 CR an hour, scaled by mood.
  At mood 0 it falls back to a settlement at mood 30; a settlement at mood 0 is abandoned and costs
  15 Holdout standing.
- **One militia:** the Tau Ceti militia still launches at FRIENDLY standing. Elsewhere, the working
  settlement in the system with the most militia launches its own boats (2, or 3 for a colony) while
  its mood is 40 or more. Settlement militia does not depend on Holdout standing.
- **A hostile outpost destroyed in a settled system is not rebuilt.**
- **No company-window list.** Settlements appear on the STRUCTURES tab as "NAME (SETTLEMENT)" or
  "(COLONY)", on their target card, and as a marker on the galaxy map.
- **Lines:** 15 LEDGER lines and 8 from the colony warden (voice script section 4.13). The warden uses
  the ElevenLabs library voice "John North - Warm Northerner" rather than a designed voice. Mother
  Sorensen's once-only line on the first settlement was added in game review phase 10.
- **Game review phase 10 (2026-12-10):** SECOND LANDING (Sorensen, after SITE PREPARATION) walks the
  planet loop: survey a world that could be settled, build an outpost on it, carry 10 preserves and
  20 hull plates, found the settlement. A positive Holdout standing does not drift down while the
  company holds a settlement; every other standing keeps `driftPerHour: 6`. The rank card says what
  founding still waits on, as "NEEDS: FRIENDLY WITH THE HOLDOUTS (14 / 20)".
- **Names** come from a Holdout list in `settlements.yaml` (HOLDFAST, NEW SEVERN, and so on).

## Phase 8 in detail

**Status:** designed 2026-12-04. 8a, 8b and 8c built on feature/lore (2026-12-04), awaiting QA; sections 8.11 to 8.13 list where the build differs. Decisions taken with the user:
- **Three parts, one design.** Phase 8 is built and committed in three parts on `feature/lore`:
  **8a campaigns**, **8b wells and player gates**, **8c the Choir**. Each part gets its own QA.
- **Two authored campaigns** open at rank 4: Operation Lantern against the Syndicate and The Rigel
  Line against the Void. Finishing either earns rank 5, FRONTIER POWER. The Foundry waits for phase 9.
- **A player gate needs a well at each end.** Building on a living well has costs.
- **Drifters can be hunted; leviathans can be hurt but never killed.**

### 8.1 Campaigns (8a)

A campaign is a chain of **stages** written in a new `campaigns.yaml`. Each stage is one objective
in one system, reusing the contract and objective engines from phases 2 and 3:
- kill N ships of a faction, destroy an outpost, survey or salvage, escort a convoy, or hold a
  system (no raider outpost standing, and survive N raids there).

How it runs:
- **Offered** by a poster's comms (Okafor for the Federation, the Comptroller for the Syndicate)
  once the company is rank 4. It shows in the company window as a third tab, CAMPAIGNS, with the
  stage list, the current stage and its system.
- **One campaign at a time.** It does not use a contract slot.
- **No deadline per stage.** Raiders come every 20 to 60 minutes, so stages are not timed. A
  campaign can be abandoned, at a standing cost with its poster.
- **Allies join:** during a stage, the campaign's allies fly with the ship in that system, using
  phase 6 allies. Federation patrols join in tiers 1 to 3, Holdout militia in Holdout space, and
  hired escorts as usual.
- **Pay** comes per stage (credits) and at the end (credits, standing, a blueprint).
- **The map changes when it ends.** A destroyed outpost on a campaign's list is **never rebuilt**,
  and a faction can be **pushed back**: its raids stop in the systems the campaign names.

**Operation Lantern** (Syndicate, about 5 stages, Aldebaran → Proxima → Epsilon Eridani):
- Break the Aldebaran "toll", escort a Holdout convoy through Proxima, destroy the Aldebaran outpost,
  then face the Comptroller at AEGIR in Epsilon.
- **The last stage is a choice** made on a comms card:
  - **War:** destroy the Epsilon outpost. The Syndicate is pushed out of Aldebaran and Proxima, and
    its standing is fixed at HOSTILE.
  - **Deal:** pay a large sum. Tribute ends for good and the Syndicate's standing rises to
    NEUTRAL, but Kessler-Vance standing drops (they armed the Syndicate).

**The Rigel Line** (Void, about 6 stages, Proxima → Rigel):
- Survey Rigel's half-built Halcyon works, hold Proxima against two Void raids with Federation and
  Holdout help, salvage a Void core for the Archive, then destroy the Rigel outpost.
- At the end, Void raids stop in tier 3 systems, and the Rigel outpost is never rebuilt.
- FOREMAN's first message plays at the last stage, addressed to "Halcyon Combine field personnel".
  This is a text-only line until FOREMAN's voice is designed.

**Rank 5:** `company.yaml` gives FRONTIER POWER a `campaigns: 1` need.

### 8.2 Wells (8b)

- **Where:** each well is a fixed point in a system, listed in a new `wells.yaml`. It is drawn as a
  faint lens, like a gate without a target.
  - **Empty wells:** under every core gate (the core counts as one), plus Proxima, Aldebaran,
    Sirius-B and Teide.
  - **Living wells:** Betelgeuse, Rigel, Zeta Puppis and WR-104. The Choir uses these.
- **Well-glass** floats near every well as a small field of shards. The ship mines the shards as it
  mines asteroids. The fields regrow slowly and are larger at living wells.
- **The galaxy map** shows a well marker on each system with a known well. A well is known once the
  ship has been in its system.

### 8.3 Player gates (8b)

- **Building:** at rank 5, target a well and choose JUMP GATE from the Build menu, then pick the far
  end from the wells already known. Neither well may hold a gate already.
- **Cost:** a large fee, well-glass and parts, delivered by builders like a station, for example
  60 well-glass, 80 structural beams, 40 power conduits, 20 computer cores and 2,000,000 CR.
  The amounts live in YAML.
- **When it is finished,** a gate appears at both wells. The two systems are gate-linked from then
  on: gates are free to use, convoys can route through them, and contracts treat the systems as
  linked. A gate can be attacked and knocked out like other structures; while knocked out it does
  not work.
- **On a living well:**
  - Holdout and Driftborn standing drop when building starts.
  - The well's Choir herds leave that system.
  - A **choir harm** tally rises. It is saved for the endings in phase 9.
- **LEDGER** says so before the build is confirmed: building on a living well needs a second click.

### 8.4 The Choir (8c)

- **Drifters** (tens of metres) graze in groups of 3 to 6 in asteroid belts in the frontier, mostly
  in tier 3 and above. They drift slowly, scatter from gunfire and regroup.
- **Leviathans** (kilometres long) live in the gas giants of Betelgeuse, Rigel and WR-104. One rises
  out of the atmosphere now and then, follows a slow path around its world, and sinks again.
- **Not hostile.** The Choir is not a combat faction. Targets show as CHOIR, and raiders ignore them.
  (FOREMAN hunts them in story pass 3, not here.)
- **Singing:** the ship's sensors pick up the Choir as a sound cue and a line on the target card.

Harvesting:
- **Gently:** staying near a herd or a leviathan for a while leaves **choir resin** shed in its wake,
  collected like loot. There is no cost.
- **Hunting drifters:** a drifter can be shot and killed for much more resin. Each kill costs
  Holdout and Driftborn standing, adds to the choir harm tally, and makes nearby herds flee the system
  for a time.
- **Hurting a leviathan:** weapons make it shed resin faster, at a larger standing cost. Below a
  hull threshold it dives into its gas giant and does not rise again for hours. It cannot be killed.

### 8.5 Trade goods

- **Well-glass:** needed for gates. Prized in the core.
- **Choir resin:** medical and luxury use. Sells highest in Sirius.
- **Void cores:** dropped by destroyed Void ships, and needed by one Rigel Line stage.

### 8.6 Lines and comms

- **LEDGER, about 30 lines:** campaign offered, stage done, campaign won, the Lantern choice; the first
  well, well-glass, a gate begun and finished, a living well warning; the first drifter, the first
  leviathan, resin, a drifter killed, a leviathan diving.
- **Okafor, about 6 lines** for The Rigel Line, and **the Comptroller, about 6 lines** for Operation
  Lantern and its choice.
- **Rattle, 2 or 3 lines** on hunting the Choir. The Driftborn call them the Choir.
- **FOREMAN:** one text-only line at the end of The Rigel Line.

### 8.7 UI

- **Company window:** a CAMPAIGNS tab with the offer, the stages and an ABANDON button.
- **HUD objective line:** the current campaign stage, as the induction shows its steps.
- **Galaxy map:** well markers, player gate links drawn like core links, and the campaign's systems
  outlined.
- **Target cards:** well (empty or living, glass nearby, linked to), drifter and leviathan.

### 8.8 Saves

All new state is optional, so old saves load with none of it:
- the campaign held, its stage, its progress and choice, and campaigns finished;
- pushed-back factions and outposts never to be rebuilt;
- known wells, player gates (both ends, hull, offline) and the choir harm tally;
- regrowing well-glass fields, and leviathans diving (until when).

Herds and leviathans in flight are not saved; they appear again on arrival.

### 8.9 Build order

1. **8a:** `campaigns.yaml` and its loader, stages on the objective engine, the CAMPAIGNS tab, the
   two campaigns, map changes at the end, rank 5, lines, saves and tests. Commit.
2. **8b:** `wells.yaml`, wells in systems and on the map, well-glass fields, the JUMP GATE structure,
   gate links in `GalaxyMap`, the living-well costs, lines, saves and tests. Commit.
3. **8c:** drifters and leviathans, harvesting and hunting, the choir harm tally, lines, saves and
   tests. Commit.

### 8.10 Out of scope for phase 8

- The Foundry campaign and FOREMAN's voice (phase 9).
- Generated campaigns.
- Gates to systems beyond the current map.
- Choir standing as its own faction, and the Choir speaking.
- Kessler-Vance as ships in space.

### 8.11 As built: 8a (2026-12-04)

- **Config:** both campaigns are in `config/campaigns.yaml` (`CampaignConfigLoader` checks every
  faction, hull, system, item and station). Rank 5, FRONTIER POWER, needs one campaign won.
- **Outpost owners are pinned.** Owners used to come from a hash of the system id, which made
  Aldebaran's outpost a Scavenger one. `frontier.outpost.owners` in `items.yaml` now fixes Aldebaran
  and Epsilon as Syndicate and Rigel as the Void; other systems still use the hash.
- **HOLD stages call their own raids.** The Void flies no tier 3 hulls, so the threat director would
  rarely send them. While the ship is in the stage's system a HOLD stage calls a raid of its faction
  (`ThreatEvents.callRaid`) and, once one is driven off, waits `holdGapSeconds` before the next. A
  raid only counts once it has arrived.
- **The map changes without new save state.** A withdrawal sets that faction's tribute in the system
  to "paid until for ever", which stops its raids and its tribute there. An outpost destroyed for a
  campaign gets a rebuild time of for ever. Both use maps that are already saved.
- **Void cores** drop from the Void at the chance in `campaigns.yaml`, and sell for 6,000 CR.
- **Allies:** the campaign's wing (allied role CAMPAIGN WING) arrives 30 km from the ship
  `allySeconds` after raiders show up in the stage's system, and leaves once they are gone. It is
  not saved.
- **UI:** campaigns are a section of the contracts window (H), not a tab of their own, with ACCEPT,
  ABANDON (asks twice), DELIVER and the choice of ending. The contract panel shows the campaign
  first, and the galaxy map marks the stage's system with a gold frame.
- **No ESCORT stage.** The kinds are KILL, OUTPOST, SURVEY, DELIVER and HOLD.
- **FOREMAN's message on the Rigel Line is status text only.** It is not voiced (FOREMAN speaks in
  phase 9).
- **Lines:** 21 recorded lines (voice script section 4.14): LEDGER, Okafor for the Rigel Line and
  the Comptroller for Lantern.

### 8.12 As built: 8b (2026-12-04)

- **Config:** wells and gate costs are in `config/wells.yaml` (`WellConfigLoader`). The gate's parts
  are also read early (`GateParts`) so that `StructureType.JUMP_GATE` can take its cost from YAML.
- **The core counts as one well, at Sol.** The design put a well under every core gate; there is
  one core well instead, and with `coreGates: 1` only one company gate may reach the core.
- **Wells are placed by angle and distance** in the YAML, out past every planet and the core gates
  (a test checks this), not by planet orbit, so a gate's far end can be placed without loading
  that system.
- **Wells are drawn as faint lenses** through the jump gate lens pass, with nothing to see through
  them: grey-blue for empty wells, violet for living ones. A working company gate replaces it.
- **Well-glass** is a new ore, `ORE_WELL_GLASS` (sells for 320 CR). Each well has one field of
  shards beside it, mined by mining drones like a wreck and drawn as tumbling shards. Fields regrow
  one unit every `regrowSeconds`, everywhere, and are saved. There is no extra price in the core.
- **Known wells:** a well is known once the ship has been in its system. Sol's is known at once and
  silently; frontier wells raise WELL_FOUND. The galaxy map notes WELL, LIVING WELL, GATE BUILDING
  or COMPANY GATE under each known well, and draws dotted lines for the core's gate links (faint)
  and working company gates (gold).
- **Building:** JUMP GATE on the build menu, with a well targeted, opens the gate window, which lists
  the known wells free of gates. LINK pays the fee and places the gate under construction on the
  well; builders bring the parts. A living well at either end needs a second click, and LEDGER
  warns on the first. Living-well costs (standing with the Holdouts and the Driftborn, choir harm)
  apply when building starts.
- **Finishing:** once builders finish it, the far end appears, finished, at the other well. While
  both ends are working, each is a jump gate in its system (`JumpGate.isPlayerBuilt`), so the ship
  uses it like a core gate, raiders can arrive through it, and convoys and contracts treat the two
  systems as linked (`PlayerGates.links`). A knocked-out end breaks the link until it is mended.
- **Herds leaving a living well** is left to 8c: it can check for a gate on the well, so nothing is
  saved for it now.
- **Lines:** 7 recorded lines (voice script section 4.15): 6 for LEDGER and 1 for Rattle.

### 8.13 As built: 8c (2026-12-04)

- **Config:** `config/choir.yaml` (`ChoirConfigLoader`) holds herd chances by tier, herd size,
  speeds, hull, harvesting and the costs of hunting. The code is in `spaceinc.choir`.
- **Herds:** on arrival, a herd of 3 to 6 drifters grazes at a random place in the asteroid belt,
  by chance per tier (none in the core, 25% in tier 2, 75% in tier 3, always in 4 and 5). A living
  well's system always has a herd unless a company gate stands on the well; building one while the
  herd is there sends it fleeing, at no extra cost. Herds are made afresh on each arrival.
- **Leviathans:** one each in Betelgeuse III, Rigel III and WR104 III. On arrival it is up or down
  at random. Up, it circles its world at 1.7 radii for 5 minutes, then sinks for 2.5 minutes;
  rising and sinking take 20 seconds.
- **Targets:** drifters and leviathans are combat targets (shown as CHOIR in the object list and
  with faction CHOIR), so they can be picked, locked and ordered attacked by combat drones. T
  (lock nearest) never picks them, and raiders do not hunt them. **A first pick only selects one;
  picking it again locks on**, so that reading its card does not start a hunt while weapons are free.
- **Target card:** that the sensors hear it singing, the herd's mood or the leviathan's phase and
  hull, how long until resin sheds (or how near to come), and that hunting it costs standing.
- **Singing:** a new `CHOIR` sound cue (`audio/sfx/choir.wav`, a soft synthesised placeholder) plays
  from the nearest creature every 45 seconds, quieter with distance like combat sounds.
- **Gentle harvest:** 50 seconds within 45 km of a grazing herd sheds 1 resin; 40 seconds within
  160 km of a leviathan that is up sheds 2. Resin goes straight into the hold, like kill drops.
- **Hunting:** a hit scatters the herd for 25 seconds. A kill pays 12 resin, costs 4 Holdout and
  5 Driftborn standing and 1 choir harm, and the herd flees and stays away from that system for
  2 hours of play. Each 2500 hull damage to a leviathan sheds 5 resin for 3 Holdout and 4 Driftborn
  standing and 1 harm; below half its hull it dives and stays down for 4 hours of play. It rises
  again with its hull whole. The choir harm tally is the one in `Wells`.
- **Choir resin:** a new good, `CHOIR_RESIN`, listed at 900 CR; Sirius wants it, so pays 25% more.
- **Saves:** `ChoirState` (save field 21) keeps, by system, until when a herd stays away and a
  leviathan stays down. Herds and leviathans themselves are not saved.
- **Lines:** 9 recorded lines (voice script section 4.16): 6 for LEDGER and 3 for Rattle.

## Phase 9 in detail

**Status:** designed 2026-12-04. 9a, 9b and 9c built on `feature/lore` (2026-12-04), awaiting QA; sections
9.12, 9.13 and 9.14 list where the build differs. Decisions taken with the user:
- **Three parts, one design**, built and committed in order on `feature/lore`, each with its own QA:
  **9a FOREMAN and the Foundry**, **9b the relay and the Directive**, **9c the post-game and the
  eldest**.
- **The ending is final for a save.** It is confirmed twice and autosaved at once. Another ending
  means another save.
- **Rewrite the directive needs** Holdout standing of FRIENDLY or better, a choir harm tally under a
  limit, and having met the Choir: seen a leviathan and gathered resin gently.
- **FOREMAN gets a designed voice**: flat, corporate, never angry, always "on schedule".
- **The WR-104 epilogue is a hook only.** The eldest's decision is made and saved, with lines; no new
  systems are added. Expansions plug in later as "the wells are opening".

### 9.1 FOREMAN's comms (9a)

- **A new speaker, FOREMAN**, with its own ElevenLabs voice designed for it and its own comms card
  style: Halcyon grey, a data-burst sound before it speaks, and its lines addressed to "Halcyon
  Combine field personnel".
- **It speaks from Act 3 on, never before.** Its lines:
  - the Rigel Line's last stage: the message that is status text today, now voiced;
  - **registration requests:** on first entering a tier 5 system, and now and then after, it asks
    for the company's Halcyon registration code. LEDGER declines to give it;
  - each stage of the Foundry campaign;
  - the relay (9b) and the post-game (9c).
- It never threatens and never raises its voice. Escapes from the Void, which already add
  interceptors, get a FOREMAN line about "optimising site defence".

### 9.2 The Foundry campaign (9a)

A third campaign in `campaigns.yaml`, using the 8a engine unchanged except for one new field:
- **`requires: [RIGEL_LINE]`:** it is offered only once The Rigel Line is won (and the company is
  rank 5).
- **Poster:** the Federation (Okafor). **Against:** the Void. **Allies:** Federation and Holdout
  ships. About 5 stages, all at Zeta Puppis:
  1. SURVEY the Foundry's outer works (2 signals).
  2. KILL 8 Void ships in Zeta Puppis.
  3. DELIVER 3 Void cores to Okafor, who needs them to read FOREMAN's codes.
  4. HOLD Zeta Puppis against 3 Void raids while the codes are read.
  5. OUTPOST: destroy the Foundry, the Zeta Puppis outpost (pinned to the Void, never rebuilt).
- **Outcome:** Void raids stop in tier 4 systems, and the relay at the Crab Pulsar opens (9b).
  Pay as the other campaigns, with a Mk II blueprint.

### 9.3 The Crab Pulsar relay (9b)

- **A fixed site** in the Crab system: HALCYON COMMAND RELAY, drawn as a slowly turning dish timed
  to the pulsar. It is a target like a well, with its own card.
- **Before the Foundry falls**, docking at it gets FOREMAN's "access denied: unsanctioned
  personnel", and nothing else.
- **After the Foundry**, the ship at the relay opens the **DIRECTIVE window**: FOREMAN reads out its
  FC 214 directive, LEDGER offers the Lot 7 charter and its own codes, and three buttons choose the
  ending.

### 9.4 The Directive: three endings (9b)

| Ending | At once | What the frontier becomes |
|---|---|---|
| **Shut it down** | FOREMAN halts. Every Void outpost goes dark and becomes a huge salvage wreck. | Void raids stop everywhere. Syndicate raids rise in the frontier, and Kessler-Vance moves in: its standing rises, Holdout standing falls a little. |
| **Take command** | The Void comes under the company's charter. | Void raids stop. Void outposts become company works that yield Void goods. A Void wing flies with the ship in fights in the frontier. Holdout standing falls and cannot rise above NEUTRAL. |
| **Rewrite the directive** | FOREMAN's order becomes "protect the frontier, including the Choir". | Void raids stop. Void ships patrol the frontier against raiders, as Federation patrols do in the core. Herds graze in every frontier system and at every living well, even one with a gate. Hunting the Choir there brings the Void down on the ship. |

- **Rewrite's conditions** live in config: Holdouts FRIENDLY or better, choir harm at most a limit
  (about 15: one living-well gate is 10), a leviathan seen, and resin gathered gently at least once.
  The window shows each condition, met or not; the button is greyed until all are met.
- **Final:** the first click on an ending arms it, LEDGER says what it means, and a second click
  confirms. The game autosaves straight after.
- **After the choice:** a short ending card (what happened, what the frontier becomes), then play
  goes on in the post-game. The company window shows the ending under the company's name.

### 9.5 The post-game (9c)

Each ending changes how factions behave from then on, using levers that exist already:
- **Threat:** which factions raid where (the threat director's weights, and the "paid until for
  ever" withdrawal from 8a for the Void).
- **Standing:** one-off changes at the ending, and limits on how high a faction can rise.
- **Allies:** a Void wing or Void patrols, using the phase 6 allied ships.
- **The Choir:** herd chances and living-well rules from 8c.
- **Outposts:** Void outposts as wrecks (shut down) or company works (take command), never rebuilt as
  hostile.
- **LEDGER and FOREMAN** each get a few post-game lines for their ending.

### 9.6 The eldest at WR-104 (9c)

- After any ending, the WR-104 living well holds **the eldest**: a leviathan larger than any, that
  never moves and cannot be targeted for weapons. Staying near it plays its singing and LEDGER's
  lines, then the eldest decides.
- **Its decision:** the wells stir (they will reopen) if the ending was Rewrite, or the choir harm
  tally is low; otherwise they stay closed. It is saved and shown on the galaxy map ("THE WELLS
  STIR" at every well). It opens no systems yet: expansions read it.

### 9.7 Lines and comms

- **FOREMAN, about 20 lines** (designed voice): the Rigel Line message, registration requests, the
  Foundry stages, the relay, each ending, and the post-game.
- **LEDGER, about 20 lines:** the Foundry, declining the registration code, the relay and the
  charter, each ending before and after it is confirmed, the eldest.
- **Okafor, about 5 lines** for the Foundry. **Rattle, 2 lines** for the post-game of Take command and
  of Rewrite.

### 9.8 UI

- **Comms card:** FOREMAN's style (9.1).
- **DIRECTIVE window:** the directive text, three endings, Rewrite's conditions, arm and confirm.
- **Ending card**, and the ending under the company name in the company window.
- **Galaxy map:** the relay's system marked once the Foundry falls; THE WELLS STIR after the eldest.
- **Target cards:** the relay, and the eldest.

### 9.9 Saves

All new state is optional, so old saves load with none of it:
- the ending chosen and when, and whether the eldest has decided and what;
- in the Choir state from 8c: whether a leviathan has been seen, and the resin gathered gently.

The post-game effects are worked out from the ending on load, not saved separately.

### 9.10 Build order

1. **9a:** FOREMAN's voice and comms card, `requires` in `campaigns.yaml`, the Foundry campaign,
   FOREMAN, LEDGER and Okafor lines, tests. Commit.
2. **9b:** the relay site, the DIRECTIVE window, the three endings and Rewrite's conditions, the
   ending card, saves, lines, tests. Commit.
3. **9c:** post-game faction behaviour for each ending, the eldest at WR-104, map notes, lines,
   tests. Commit.

### 9.11 Out of scope for phase 9

- New systems beyond the wells (expansions).
- Revisiting the ending in the same save.
- Kessler-Vance as ships in space (they stay a standing and economy presence).
- The story pass itself (Act 4 and endings): phase 9 builds the systems and placeholder-plus lines;
  story pass 4 writes them in full.

### 9.12 As built: 9a

- **FOREMAN** is a speaker in `story.yaml` (title HALCYON COMBINE // SEED FLEET COORDINATION, Halcyon
  grey on the comms card, faction VOID) with a new speaker flag, `burst: true`: as a line from such a
  speaker comes up on the card, the game plays a short synthesised data burst (`data_burst.wav`, sound
  cue DATA_BURST) at the same moment the voice starts. The voice is "SpaceINC - FOREMAN", designed for
  it in ElevenLabs.
- **Act 3 is company rank 4** (`Foreman.FROM_RANK`). From then on:
  - coming into a tier 5 system raises FOREMAN_REGISTRATION: FOREMAN asks for the registration code
    (one line the first time, then one of two now and then, quiet 45 minutes), and LEDGER declines
    (once, then now and then);
  - getting away from a Void chase (the threat director's escape count) raises FOREMAN_ADAPTING, a
    FOREMAN line about site defence, quiet 30 minutes, and LEDGER's comment once.
- **A new story event, CAMPAIGN_STAGE_STARTED,** is raised as each stage of a campaign starts, with
  the subject `<CAMPAIGN>_<n>` counted from 1. FOREMAN uses it for each Foundry stage, and for the
  Rigel Line's last stage: the status-text message there is gone, replaced by FOREMAN's voiced line.
- **`requires`** in `campaigns.yaml` lists campaigns that must be won first; the loader rejects an id
  that is not a campaign. The Foundry requires RIGEL_LINE only, with no extra rank gate: winning the
  Rigel Line earns rank 5 anyway.
- **The Foundry** is as designed (5 stages at Zeta Puppis, allies Federation 3 and Holdouts 2, pay
  250,000, blueprint BP_TORPEDO_BAY_MK2). The Zeta Puppis outpost is now owned by the Void in
  `items.yaml`. Its outcome withdraws the Void from Epsilon, Rigel and Zeta Puppis for ever, using the
  8a withdrawal, rather than from "tier 4 systems"; opening the relay is left to 9b.
- **Lines:** 23 recorded (FOREMAN 12, LEDGER 6, Okafor 5), listed in voice-script section 4.17. The
  relay, ending and post-game lines come with 9b and 9c.
- **Tests:** ForemanTest (new), and in CampaignsTest and CampaignConfigLoaderTest, the Foundry waiting
  for the Rigel Line, a stage starting, and an unknown `requires` rejected.

### 9.13 As built: 9b

- **The relay** is set out in a new `config/directive.yaml`: in Crab, placed like a well (angle and
  distance from the star), drawn as a grey dish on a mast that leans back and turns once every 33.7
  seconds of play, in step with the pulsar. It is picked like a well, listed under SITES, and has its own
  card: what it is, whether the Directive is open or settled, the distance, and **HAIL**, which works
  from within 15 km. Arriving in Crab, LEDGER points it out (once).
- **Hailing:** before the Foundry is won, FOREMAN's "access denied" (and LEDGER's comment once); after
  it, the DIRECTIVE window opens, FOREMAN reads the directive the first time (later times, a shorter
  line) and LEDGER makes the charter offer once. Once settled, HAIL only says which ending was chosen.
- **The DIRECTIVE window** shows the directive and LEDGER's offer, then each ending with what happens
  at once and what the frontier becomes. The first click on an ending arms it and LEDGER says what it
  means; arming another ending moves the arm; a second click on the armed ending chooses it. Rewrite
  lists its four conditions, MET or NOT MET, and its button reads NOT YET until all are met.
- **Rewrite's conditions** (config): Holdouts FRIENDLY or better, choir harm at most 15, a leviathan
  seen, and at least 1 resin gathered gently. The Choir now keeps the last two: a leviathan counts as
  seen whenever one is up while the ship is in its system, and every gentle shed adds to the count.
- **Choosing an ending** is final for the save: the ending and when are saved, the window closes, the
  ending card shows (GO ON or ESC closes it), and the game autosaves at once. The contracts window
  shows "THE DIRECTIVE: <ending>" under the company's name. FOREMAN and LEDGER each say a line for the
  ending chosen.
- **What 9b changes at once,** for every ending: the Void is withdrawn from every system for ever (the
  8a withdrawal), so Void raids stop. FOREMAN's registration and adapting lines stop too. Everything
  else in 9.4's "at once" and "what the frontier becomes" columns (outposts as wrecks or works,
  standing, the Void wing and patrols, the Choir everywhere) is left to 9c's post-game, as is marking
  the relay's system on the galaxy map.
- **Saves:** `DirectiveState directive = 22` (the ending, or empty, and when) and, in `ChoirState`,
  `leviathan_seen` and `gentle_resin`. Older saves load with no ending and the Choir not yet met.
- **Lines:** 16 recorded (FOREMAN 7, LEDGER 9), in voice-script section 4.18. Story events
  RELAY_FOUND, RELAY_DENIED, DIRECTIVE_OPENED, DIRECTIVE_ARMED and DIRECTIVE_CHOSEN (the last two with
  the ending as subject).
- **Tests:** DirectiveTest, DirectiveSavesTest and DirectiveConfigLoaderTest (new), ChoirSavesTest
  updated.

### 9.14 As built: 9c

- **Post-game rules** are in `config/directive.yaml` under `postgame`, one block per ending: a one-off
  standing change as the ending is chosen, and what holds from then on. Nothing new is saved for them:
  they are worked out from the ending each time. All of it applies in the frontier only; the core is
  left as it was.
- **Shut it down:** Kessler-Vance +15, Holdouts -5. Each Void outpost goes dark the first time the
  ship comes into its system: it is gone, never rebuilt, and leaves a "DARK OUTPOST" wreck with four
  times an outpost's salvage. The wreck expires like any other wreck. The Syndicate is picked for half of
  frontier raids where it flies.
- **Take command:** Holdouts -25, and Holdout standing is held at 19 or below (NEUTRAL at best) for
  good. Void outposts are no longer raiders' bases; each is a works that makes one Void core every 2
  hours, up to 6, handed over when the ship comes into its system (the times are saved). A Void wing of
  three interceptors comes in 25 km from the ship 15 seconds after any non-Void raiders appear.
- **Rewrite:** no standing change. Two Void interceptors patrol against raiders, arriving after 45
  seconds as the Federation's do in the core. Herds graze in every frontier system, and a living-well
  gate no longer drives them off. Harming the Choir there (killing a drifter, bleeding a leviathan)
  brings a Void squad for the ship, if no Void raiders are already present; FOREMAN says so.
- **Differences from the design:** taken Void outposts (Take command, Rewrite) are not drawn; the works
  is felt only in the hold. The Void patrols and wing never answer Void raiders (the revenge squad).
  FOREMAN's post-game lines play for Take command and Rewrite only; after Shut it down he is silent.
- **The eldest** (config `eldest`): after any ending, a leviathan 36 km across lies 140 km beyond the
  WR-104 well, away from the star. It never moves, is never a weapons target, has its own card and an
  OBJECTS row, and is drawn like a leviathan, larger and paler. Within 120 km it sings every 18 seconds
  and listens; after 120 seconds near it decides, once and for good: the wells stir after Rewrite, or
  after any ending with choir harm at most 10; otherwise they stay closed. LEDGER speaks on meeting it
  and on its decision. What "the wells stir" opens is left to the story pass.
- **Map notes:** "COMMAND RELAY" under Crab once the Directive is open; "THE WELLS STIR" under every
  known well once the eldest has so decided.
- **Saves:** `DirectiveState` gains `works_collected`, `eldest_listened`, `eldest_decided` and
  `wells_stir`. Older saves load with nothing collected and the eldest not yet met.
- **Lines:** 16 recorded (FOREMAN 5, LEDGER 9, Rattle 2), in voice-script section 4.19. Story events
  POSTGAME_ARRIVAL (subject: the ending), CHOIR_AVENGED, ELDEST_NEAR and ELDEST_DECIDED (subject STIR
  or CLOSED).
- **Tests:** PostGameTest, EldestTest and VoidAlliesTest (new); DirectiveConfigLoaderTest,
  DirectiveSavesTest and the persistence fixture updated.

## Game modes in detail: STORY and FREE PLAY

**Status:** designed and built on `feature/lore` (2026-12-05), awaiting QA. M.6 lists where the
build differs. Story pass 1 depends on it. Decisions taken with the user:
- **Two modes.** STORY has everything. FREE PLAY has the induction and every game system, but not
  the plot.
- **Plot only.** FREE PLAY takes out the story: the prologue and epilogue, the story missions,
  FOREMAN's reveal, the Directive and the endings. The characters who react to what the player does
  stay: LEDGER, Okafor, the Comptroller, Rattle and the Colony Warden. So do lines from them that hint
  at the lore (Rattle's singing, Okafor's tone): they are flavour, not plot.
- **Fixed per save.** The mode is chosen on NEW GAME and kept for that save, as the ending is.
- **Older saves load as STORY.** They were made with the lore on, and nothing they have is taken away.

### M.1 Choosing a mode

NEW GAME on the title screen opens a card with two choices:

| Button | Line under it |
|---|---|
| **STORY** | "Build a company and find out what happened to the frontier. With characters, missions and an ending." |
| **FREE PLAY** | "Build a company in the frontier. Every system, no plot, no ending." |

- STORY starts with the prologue (S1.3), then the world and the induction's offer.
- FREE PLAY goes straight to the world and the induction's offer.
- The induction and the later tours run the same in both modes.
- The save list and the pause menu show the save's mode.

### M.2 What each mode has

| In both modes | STORY only |
|---|---|
| The induction, combat training, the fabrication course and LEDGER's tips | The prologue (S1.3) and the epilogue cards |
| Comms reactions from LEDGER, Okafor, the Comptroller, Rattle and the Colony Warden | Story missions (pass 1 and pass 4), and the offers and missions waiting in the comms log |
| Reputation and standing | FOREMAN's voice: registration requests, the relay, and his campaign-stage lines |
| Contracts, and company rank 1 to 5 | The Crab Pulsar relay, the Directive, the three endings and the post-game |
| Signals, surveys and sites, with their loot | The Archive: its window, entries and chain rewards |
| Planets, stations and trade goods | The eldest and the wells stirring |
| Allies, convoys and settlements | Margit Vance and Mother Sorensen, who speak only in the story |
| Campaigns (Lantern, the Rigel Line, the Foundry), with their stage text and rewards | Rank 6, Sovereign Charter |
| Wells, well-glass, player jump gates and the Choir | |

The Void is the same hostile faction in both modes: FOREMAN's swarms. In FREE PLAY it never speaks,
so the reveal that it is Halcyon's seed fleet never happens.

### M.3 Gaps FREE PLAY fills

Taking the plot out leaves a few gaps in the game systems. FREE PLAY fills them so that nothing is
locked out:
- **Mk II blueprints.** Today they come from campaigns, the Archive's chain rewards and rare drops
  in tiers 4 and 5. Without the Archive, the Beam Laser Mk II and Shield Generator Mk II would come
  only from drops. In FREE PLAY the fabrication yards sell all seven Mk II blueprints, priced from
  600,000 to 1,200,000 CR, alongside the dearer subcomponent blueprints. STORY is unchanged.
- **Rank 3.** In STORY it comes from THE CHARTER (S1.5). In FREE PLAY it keeps today's rule: 10
  contracts and 2,000,000 CR net worth.
- **The top rank is 5** (Frontier Power, from a campaign). Rank 6 needs an ending, so FREE PLAY's
  rank card shows rank 5 as the last.
- **No ending.** FREE PLAY never ends. Winning the Foundry campaign pays its reward and nothing more:
  no FOREMAN, and no relay.
- **The Choir harm tally** is still counted, but only Rewrite reads it, so it does nothing in FREE
  PLAY. Building a gate on a living well still costs Holdout and Driftborn standing, because those
  factions care about the Choir in both modes.

### M.4 Saves

- A new field in the save: `game_mode`, STORY or FREE_PLAY. A save without it is STORY.
- The mode never changes after NEW GAME. There is no option to change it.

### M.5 Build notes

- **One check.** `GameState.mode` holds the mode, and one helper (`Lore.isOn(s)`) is what every
  story feature asks. In FREE PLAY:
  - `Missions.update` offers nothing.
  - The relay, the Directive and the eldest are never placed or targeted.
  - The prologue and the epilogue never open.
  - The Archive never unlocks, and its window is not shown.
  - FOREMAN's registration and campaign-stage lines are not raised.
- **Silent speakers.** FREE PLAY silences FOREMAN, VANCE and SORENSEN with `Comms.silence`, the hook
  built in 4c for Mother Sorensen leaving. Their game-event lines then fall away on their own.
- **The fabrication market** gains the Mk II blueprints, marked for FREE PLAY only.
- **The rank rule** reads the mode for rank 3 and rank 6.
- **Tests:**
  - A FREE PLAY game offers no missions, places no relay, unlocks no Archive entries, and hears
    nothing from FOREMAN, Vance or Sorensen.
  - Its yard sells the Mk II blueprints.
  - Rank 3 by the numbers, and a top rank of 5.
  - The mode survives a save, and an old save loads as STORY.
  - STORY is unchanged.

### M.6 As built (2026-12-05)

- **The mode** is `game.GameMode` (STORY or FREE_PLAY), held in `GameState.mode`. Every story
  feature asks `s.mode.hasStory()`; there is no separate `Lore` helper.
- **NEW GAME** opens `ui.menu.ModeMenu`: STORY and FREE PLAY, two lines under each, and BACK (or ESC)
  to the menu. NEW GAME on the game-over screen starts a new game in the same mode as the one that
  ended. The pause menu shows the mode under its buttons.
- **The save** has `game_mode` (field 24). A save without it, or with a name it does not know, loads as
  STORY.
- **Off in FREE PLAY:**
  - No mission is updated or offered (`Missions.update`).
  - No relay is in the Crab system (`Relay.isHere`), and the Directive never opens
    (`Directive.isOpen`). With no ending, there is no epilogue, eldest or post-game.
  - FOREMAN never takes notice (`Foreman.speaks`).
  - FOREMAN, Vance and Sorensen are silenced every frame (`story.FreePlay`, using `Comms.silence`).
  - The Archive decrypts nothing (`Archive.unlock`), so its chain rewards are never paid. U says
    "THE ARCHIVE IS PART OF STORY MODE".
  - The rank line shows Frontier Power as the top rank (`RankText`).
- **The Mk II blueprints** are `freePlayFactoryMarket` in `items.yaml`, added after a fabrication
  yard's usual listings by `MarketCatalog.listingsFor(GameState, station)`.
- **Differences from the design:**
  - The save list does not show each save's mode, since it would have to read every save; the pause
    menu does.
  - Selling a Mk II blueprint pays the usual price for an unlisted item in both modes, so STORY's
    economy is unchanged.
  - Rank 3 keeps today's rule in both modes until story pass 1 gives STORY its own.
- **Tests:**
  - `FreePlayTest`: no missions; no relay or Directive; FOREMAN takes no notice; the three voices
    are silent while Okafor still speaks; no Archive.
  - `GameModeSavesTest`: the mode through a save, an old save as STORY, a new game after game over.
  - `RankTextTest` and a FREE PLAY case in `MarketCatalogTest`.
  - The mode card in `TitleMenuTest` and `UiControllerScreensTest`.

## Story pass 1 in detail: the prologue and Act 1

**Status:** designed 2026-12-05; built 2026-12-05 (1a, the prologue, and 1b, Act 1). Decisions taken with the user:
- **A new player comes first.** Nothing in pass 1 asks for a skill the player has not been shown,
  and nothing makes them wait while the world runs.
- **The prologue is two cards.** Few names, with the lore left for later.
- **Missions are offered when the player is ready,** after something they have done, not after a
  timer.
- **No Orbis loan in pass 1.**
- **Signing the charter is enough for rank 3.** The first frontier jump is left to the player, and to
  Act 2.

Pass 1 is the start of the game: how the player comes to own a ship, a dead company and LEDGER, and
the first hours in the core up to the frontier charter (bible 8, "Prologue" and "Act 1"). **All of
pass 1 is STORY only** ("Game modes in detail"): a FREE PLAY game has no prologue and no Act 1
missions. It builds on what is already in the game:
- the induction and the two later tours;
- the mission engine from pass 4a;
- contracts and rank (phase 3);
- the epilogue cards (pass 4b);
- the scripted first contact and Rattle's line after it.

### S1.1 The rule: nothing makes the player wait while air runs out

The ship starts with 20 units of oxygen, about 20 minutes of play, and oxygen burns whenever the
world runs. So pass 1 keeps to one rule: **the story never asks the player to sit and watch while
the world runs.**

- **The prologue runs while the game is paused.** It is two cards in the style of the epilogue,
  shown on NEW GAME before the world starts. While they show, the world stands still, as it does
  behind the pause menu: no oxygen, no hydrogen, no threat clock, no drones.
- **It is short and the player sets the pace.** There is one voiced line per card, about 20 seconds
  in all if both are heard. GO ON moves on at once, even mid-line. SKIP on the first card, or ESC on
  either card, starts the game straight away.
- **Everything after the prologue is played, not watched.** Act 1's beats are missions: things to do
  in the world, with lines on the comms card while you do them. The comms card never stops the game
  and never blocks play.
- **Nothing in pass 1 adds to the oxygen pressure.** No mission starts with a timer, and no mission
  is offered during the induction. The induction's oxygen reserve (2.3) is unchanged.

### S1.2 How it fits the induction

On a new game:

1. **Title screen, NEW GAME, STORY** (M.1). FREE PLAY skips straight to step 3.
2. **The prologue's two cards**, paused (S1.3). The last card's button is START.
3. **The world starts.** The induction's offer card shows (TAKE THE INDUCTION or SKIP), as today.
4. **The induction runs** as built in phase 2, with no changes. LEDGER's new-game line is spoken on
   the last prologue card, so it is not said again. If the prologue was skipped, the NEW_GAME line
   plays as it does today.
5. **Act 1's missions follow the player's skills** (S1.4). The first is offered only once the
   induction's homework, the first structure, is done. As in pass 4, a mission is never offered while
   a tour is showing. *(Changed in the game review's phase 4: THE PAPERWORK now comes once the
   induction is over or skipped, or 15 minutes in, and leads into the first structure.)*

The induction stays the "how to play" and the missions are the "why". In the story, the induction is
LEDGER running Halcyon's New Contractor Induction on a new owner: a direct sequel to the prologue's
last card, with nothing between them.

**Old saves** never see the prologue, the same as the induction. **PROLOGUE** in the company window
replays it, as EPILOGUE does, and the replay also pauses the game.

### S1.3 The prologue: LOT 7

Two cards: a title, one or two lines of text, and one spoken line. They name only what the player
needs in order to start: they bought a ship at an auction, and it came with an AI. Halcyon, the
Bureau and the charter are left for Act 1, when the player has a reason to care.

| # | Title | Text | Spoken |
|---|---|---|---|
| 1 | LOT 7 | "A Federation auction. The last lots of a company that went bust a long time ago. You bid on Lot 7." | Okafor: "Lot 7. One survey ship, one mining licence near Sol, one crate of sundries. Sold, to the only bidder." |
| 2 | THE CRATE | "The tug leaves you and your ship at your licence in Sol. In the crate is an old company AI. You switch it on." | LEDGER: "Good morning. According to my records, it is FC 263 and you are not authorised personnel. I'll assume one of those is wrong." |

- **Card 2 reuses a line already recorded** (`vo_ledger_new_game_01`). It moves out of the NEW_GAME
  pool, so a skipped prologue still has four new-game lines to choose from.
- **Okafor is heard before play,** so her voice is familiar when THE PAPERWORK brings her back.

### S1.4 Act 1: the missions

Four missions in `missions.yaml`, offered one at a time. **Each is offered after something the player
has already done,** so it never asks for a skill they have not been shown. None blocks the sandbox,
and NOT NOW leaves each waiting on the comms log.

| Mission | Poster | Offered | Steps | Reward |
|---|---|---|---|---|
| THE PAPERWORK | Okafor | Once the induction is over (its homework may still be open) or skipped, or 15 minutes in (game review phase 4; it was the first structure) | Jump to Alpha Centauri; fly to Okafor's Bureau (NEAR STATION); accept a contract (EVENT CONTRACT_ACCEPTED); finish it (EVENT CONTRACT_COMPLETED) | 10,000 CR, FEDERATION +5, entry 1 |
| HALCYON GEAR | Rattle | Once first contact has ended and combat training is finished or skipped | Rattle points to a Halcyon tug wreck in Sol's outer belt (a new hidden site); find it (NEAR) and salvage it (SALVAGING) | SCAVENGERS +10, entry 2, the tug's salvage |
| THE UNDERBID | Vance | At rank 2 (Licensed Contractor), after THE PAPERWORK | Vance has taken the next Federation tender under your price and offers a subcontract. Choice: SUBCONTRACT (deliver 20 ore to Kessler-Vance Yards, Procyon, at KV's price; KV +10) or COMPETE (finish two more contracts; FEDERATION +5, KV -5) | 15,000 CR, entry 3 |
| THE CHARTER | Okafor | 10 contracts done and 2,000,000 CR net worth (today's rank 3 rule) | Fly to Okafor's Bureau; choice: SIGN (the Federation recognises the Halcyon charter and asks you to take the frontier risk). Signing finishes the mission | Rank 3, 50,000 CR, entry 4 |

- **The first gate jump is taught in the mission.** The induction opens the galaxy map but never
  makes the player jump. So THE PAPERWORK's first step teaches it as the tours do. The objective
  line names every key: `M FOR THE MAP · CLICK ALPHA CENTAURI · J AT THE SOL GATE TO JUMP · GATES
  ARE FREE`. Okafor's start line says the trip is short and free, and LEDGER has a nudge line.
- **The charter comes back in THE PAPERWORK.** At the Bureau, Okafor mentions the Halcyon charter
  that came in the crate, "never revoked, mostly because nobody could find the form". LEDGER says
  it would like to read that charter. This plants the finale once the player has met Okafor in
  play.
- **Every step is something the game already has.** The goals are ones the engine already checks
  (EVENT, NEAR, IN_SYSTEM, SALVAGING, RANK, MISSION_DONE, CHOSEN). The one new reward is `rank`.
- **The layers of the story are hinted at:**
  - Rattle's wreck carries Halcyon logos, and the salvage line mentions "the old ones singing in the
    gas giants", which nobody believes.
  - LEDGER finds its own serial number in the tug's manifest.
  - Okafor's charter line says a little more than she should.
- **THE CHARTER ends Act 1.** Signing is enough: rank 3 is never held behind a trip the player is
  not ready for. Okafor's and LEDGER's lines point at the frontier, and the first one-way jump is the
  player's to make, and Act 2's (pass 2) to build on. With no Act 2 yet, the sandbox follows.

### S1.5 New systems

Pass 1 is mostly YAML on top of the engines already built. Three small pieces of code:

1. **Story cards, shared by the prologue and the epilogue.** `EndingCard` becomes a general story
   card, with the epilogue and the prologue as its two users.
   - A prologue card pauses the game: `GameState.isPaused` gains it.
   - A new SKIP button and the replay are added.
   - The prologue's cards live in a new `prologue` block of `story.yaml`.
2. **In STORY, rank 3 comes from THE CHARTER.** A rank rule can name a mission
   (`{ mission: THE_CHARTER }`). In FREE PLAY rank 3 keeps today's rule (M.3).
   - Rank is computed on load, and nothing a save already has is taken away. So a save that has
     already met the old rule (10 contracts and 2,000,000 CR) counts THE CHARTER as done when it
     loads, without being offered it.
   - Until THE CHARTER is done, the rank 3 card in the factions window shows "OKAFOR HAS A CHARTER
     FOR YOU" once the numbers are met.
3. **A mission reward may give a rank:** `reward: { rank: 3 }`.

### S1.6 THE ARCHIVE: SOLD AS SEEN

A new chain of four entries, one per mission, in the way THE DIRECTIVE chain has one per pass 4
mission. They are what Lot 7 really was:
1. The auction record.
2. The tug's manifest: one survey ship and one LEDGER unit, "for disposal".
3. Kessler-Vance's bid file: KV did not bid for Lot 7 because its lawyers had already read the
   charter.
4. The charter's own text.

It pays 40,000 CR and a mining drone.

### S1.7 Lines

About 24 new lines, recorded with Eleven v3 like pass 4:

| Speaker | Lines |
|---|---|
| Okafor | 8: the prologue's first card, THE PAPERWORK (with the charter) and THE CHARTER |
| Vance | 4: THE UNDERBID, and each choice |
| Rattle | 5: HALCYON GEAR, with the singing |
| LEDGER | 7: the gate-jump nudge, reactions on each mission, the tug manifest and the chain's completion |

Card 2 reuses `vo_ledger_new_game_01`. No new voice is needed.

### S1.8 Build order

On `feature/lore` like the other passes, after the game modes ("Game modes in detail"), in two
parts, each committed and QA'd on its own:
1. **1a, the prologue:**
   - The shared story card.
   - The pause, SKIP and replay.
   - The two cards and their one new Okafor line.
   - The new-game line moved.
   - Tests: the prologue pauses the world (oxygen does not fall while it shows), SKIP, ESC, the
     replay, and old saves.

   **As built (1a):**
   - `config.StoryCard` is the card for both the prologue and the epilogue (it replaced
     `DirectiveRules.EpilogueCard`). `ui.story.StoryCardPage` draws either one, and the cards are
     in story.yaml under `prologue:`.
   - `story.Prologue` holds the logic (start, next, skip, replay). `ui.story.PrologueCard` draws it
     over a dimmed screen and takes every click and key while it shows; ESC skips.
   - While it shows, the game is paused (`GameState.isPaused`). Each card's line plays at once
     (`Comms.sayNow`), cutting off the line before it.
   - It plays only on a STORY new game started by the player, from the title screen or after the
     game is over (`GameLoader.newGame(s, mode, true)`). FREE PLAY, loaded games and old saves never
     see it. The plain `newGame` that tests use has no prologue.
   - Card 2 says `vo_ledger_new_game_01`, which left the NEW_GAME pool. If the player skips before
     card 2 the first time, the NEW_GAME greeting is said as before. A replay greets nobody.
   - The PROLOGUE replay button is on the company line of the contracts window, in STORY only.
   - Tests: `ui.story.PrologueCardTest`.
2. **1b, Act 1:**
   - The four missions.
   - The rank rule and rank reward, and the old-save rule.
   - The new Sol tug site.
   - The SOLD AS SEEN chain.
   - Lines and tests, in the way pass 4's were. Tests cover the Act 1 missions, including that none
     is offered before the first structure, and the rank rule.

   **As built (1b):**
   - **Missions** (missions.yaml, at the top of the list):
     - THE PAPERWORK: offered at `STRUCTURES 1` (since the game review's phase 4: `TOUR_OVER
       induction` or `MINUTES_PASSED 15`). The bureau step is `NEAR STATION` at Centauri,
       and the contract step is `CONTRACTS_DONE 1`.
     - HALCYON GEAR: offered at `FIRST_CONTACT_OVER` plus `TOUR_OVER combat_training`. A second way
       in is `FIRST_CONTACT_OVER` plus `RANK 2`, for saves that never saw the tour. Its steps are
       `SITE_FOUND` then `SITE_SALVAGED` on the new hidden site `sol_halcyon_tug` (Sol, near
       Jupiter's orbit). The site has no Archive entry of its own; the mission gives one.
     - THE UNDERBID: SUBCONTRACT is a DELIVER stage of 20 hematite ore to Kessler-Vance Yards (600
       CR). COMPETE is `CONTRACTS_DONE 2`.
     - THE CHARTER: offered at `RANK_READY 3`. Its choice has one option, SIGN (a choice may now
       have one option).
   - **New goals:** STRUCTURES, CONTRACTS_DONE, TOUR_OVER, FIRST_CONTACT_OVER, SITE_FOUND,
     SITE_SALVAGED and RANK_READY. A mission reward may give a `rank`.
   - **The rank rule:**
     - A rank need may name a `mission` and a `ready` line (company.yaml). Charter Company needs THE
       CHARTER in STORY; FREE PLAY ignores the mission.
     - The factions window shows "OKAFOR HAS A CHARTER FOR YOU" once the numbers are met.
     - On load, a save that already holds a rank has the missions of its needs counted as done,
       quietly (`CompanyRank.settle`, `Missions.settle`).
   - **The chain:** SOLD AS SEEN (archive.yaml) pays 40,000 CR and a mining drone. LEDGER has a
     line when it is complete.
   - **Lines:** 22 recorded (Okafor 7, Vance 4, Rattle 5, LEDGER 6), listed in voice-script 4.20.
   - **Tests:** `story.ActOneMissionsTest`, plus the rank lines in `ui.company.RankTextTest`.
   - **Known:** an older save that has a structure but is below rank 3 is offered Act 1's
     missions as new content. Only THE CHARTER is settled on load.

### S1.9 Out of scope for pass 1

- Acts 2 and 3 (passes 2 and 3).
- Changes to the induction's steps or lines.
- Cutscenes or animation: the prologue is cards with voices, like the epilogue.
- The Orbis loan, and an Orbis voice. Orbis stays a bank and insurer with a station until a later
  pass.
- A Kessler-Vance presence in space beyond its station.

## Story pass 2 in detail: Act 2, the frontier

**Status:** designed 2026-12-05; built as 2a and 2b (17c9c15, 00f2e3b), awaiting QA. Rank 4 decided with the user: the settlement and the reveal (S2.6). Game review phase 10 added SECOND LANDING to make that settlement reachable on purpose.

Act 2 runs from THE CHARTER (rank 3) to the layer 2 reveal in Rigel (bible 8, "Act 2: The Charter").
The player leaves the core for the first time and meets the near frontier:
- the Holdouts at Tau Ceti, and Mother Sorensen;
- the Driftborn at the Drift;
- Vega's dead listening post;
- the seed fleet's graveyard at Sirius-B;
- the Syndicate's first invoice.

It ends when LEDGER sees a Void outpost built from Halcyon parts and says what it is.

**All of pass 2 is STORY only,** like pass 1. It is mostly YAML: six missions on the engine from pass
4a and the goals added in pass 1b, with one new goal and one new station. It also sets up what pass 4
expects of Act 2 (S4.11):
- **Sorensen is introduced.**
- **The Holdouts' trust is earned.**
- **LEDGER has a line at Sirius-B** that LOT 7 later pays off.

### S2.1 Rules carried over from pass 1

- **Nothing makes the player wait while air runs out.** No mission has a timer. Every step is
  something to do. The comms card never stops play.
- **Each mission is offered after something the player has done.** It never asks for a skill they
  have not been shown. Where a step needs a new skill, its objective names the keys, as THE
  PAPERWORK does for the gate.
- **The danger rises a tier at a time.** The first missions go to tier 2 systems (Tau Ceti, the
  Drift, Vega), then tier 3 (Sirius-B, Aldebaran). Rigel (tier 4, the Void) comes only at the
  finale, and the finale needs **a scan, not a fight**: the outpost is read from scan range, and the
  player can jump out.
- **The sandbox is never blocked.** Every mission can be put off with NOT NOW. None is needed except
  the finale, and only for rank 4 (S2.6).

### S2.2 The first blind jump

The first frontier trip is the most dangerous thing a new player has done: the drive empties the
xenon tank, and Tau Ceti has no gate back. So THE LONG TABLE teaches it as THE PAPERWORK taught the
gate.

1. **Get ready:** `DRIVE_READY`, a new goal: the xenon tank is full **and** a spare unit is in the hold.
   - Objective: `FILL THE XENON TANK AND CARRY ONE SPARE UNIT · THE DRIVE EMPTIES THE TANK · THE SPARE
     GETS YOU HOME`.
   - LEDGER's start line says why, and where xenon comes from: buy it, or refine gas.
2. **Jump:** `IN_SYSTEM TAU_CETI`.
   - Objective: `M FOR THE MAP · CLICK TAU CETI · THE DRIVE JUMPS AT ONCE`.
   - The drive already asks twice before a jump with no spare xenon, so step 1 also keeps that
     warning from being the player's first sight of the drive.

**A fix to pass 1 found while designing this:** clicking a star on the map is a **drive** jump (it
uses `JumpController.useDrive`). THE PAPERWORK's objective and LEDGER's nudge say "M FOR THE MAP ·
CLICK ALPHA CENTAURI · J AT THE SOL GATE". A player who follows that burns the xenon tank on a core
trip that should be free. Both are rewritten to select the Sol gate to Alpha Centauri, fly to it,
and press J. LEDGER's nudge is recorded again. This ships with 2a.

### S2.3 The missions

Six missions in `missions.yaml`, after Act 1's.

| Mission | Poster | Offered | Steps | Reward |
|---|---|---|---|---|
| **THE LONG TABLE** | Sorensen | THE CHARTER done | `DRIVE_READY`; jump to Tau Ceti; fly to the Long Table (NEAR STATION); bring 10 hull plates (DELIVER to `TAU_CETI_MARKET`) for the Holdouts' new depot; hold Tau Ceti against 2 Syndicate raids with the Holdout militia (HOLD) | 25,000 CR, HOLDOUTS +10, entry 1 |
| **THE DRIFT** | Rattle | THE LONG TABLE and HALCYON GEAR done | Jump to Teide; fly to the Drift (NEAR STATION, S2.5); salvage the Halcyon hauler Rattle's people found (`SITE_SALVAGED teide_hauler`) | SCAVENGERS +10, entry 2 |
| **THE LISTENING POST** | Okafor | THE LONG TABLE done | Jump to Vega; salvage the listening post (`SITE_SALVAGED vega_listening_post`) | 30,000 CR, FEDERATION +5, entry 3 |
| **SALVAGE RIGHTS** | Vance | THE LONG TABLE and THE UNDERBID done | Jump to Sirius-B; find the graveyard (`SITE_FOUND sirius_b_graveyard`) and salvage it; then a **choice**: SELL the fleet logs to Kessler-Vance (60,000 CR, KESSLER_VANCE +10) or KEEP them (LEDGER asks you to; a Mk II blueprint) | entry 4 |
| **THE FIRST INVOICE** | Comptroller | THE LONG TABLE done, and the Syndicate has asked for tribute anywhere (`EVENT TRIBUTE_DEMANDED`) | A statement of account. **Choice:** PAY ON ACCOUNT (-15,000 CR, SYNDICATE +10) or CONTEST it (SYNDICATE -10, then destroy 3 Syndicate ships in Aldebaran: KILL, 20,000 CR) | entry 5 |
| **SITE PREPARATION** | LEDGER | THE LISTENING POST and SALVAGE RIGHTS done | Jump to Rigel; scan the Halcyon structure there (`SITE_FOUND rigel_site_prep`). The Void are near it; the scan can be done from 40 km and the player may jump out at once | 50,000 CR, entry 6; needed for rank 4 (S2.6) |

- **The existing sites carry the old chains along.** Teide, Vega, Sirius-B and Rigel already hold
  sites whose entries belong to THE SEVERANCE INQUIRY and SEED FLEET LOGS. The missions send the
  player to them, so those chains advance too. Each mission also gives its own entry of a new chain
  (S2.4).
- **The layers are hinted at, one step further than in Act 1:**
  - **Rattle at the Drift:** the singing is "louder out here".
  - **Okafor at Vega:** some lines of the log are blacked out, and "I didn't black them out". This
    sets up her leak in Act 3.
  - **LEDGER at Sirius-B:** it knows the hull numbers before the scan shows them, and does not say
    how. This is the seed LOT 7 pays off.
  - **Sorensen at the Long Table:** her grandmother "watched the gates close" (the line pass 4
    repeats, now earned).
- **SITE PREPARATION is the reveal.** On the scan, LEDGER says: "That's FOREMAN. That's... my
  department." Its done line points to Act 3: whatever is building out here is still following
  orders.
- **Sorensen points to the settlement.** THE LONG TABLE's done line says the Holdouts will send
  families to a world the company makes safe. That leads to rank 4's settlement need, using phase 7
  as built.

### S2.4 THE ARCHIVE: THE QUIET YEARS

A new chain of six entries, one per mission, about FC 270 to 400: the years the frontier was cut off.
1. A Holdout ledger of the first winter on Tau Ceti E.
2. A Driftborn crew list, the first to call themselves that.
3. A Bureau circular classifying the Vega log (signed by Okafor's predecessor).
4. The seed fleet's last roll call, with one unit marked "returned to Sol for audit".
5. The Syndicate's founding articles, written as a company charter.
6. A Void work order for Rigel, in Halcyon's format, dated last week.

It pays 75,000 CR and a Mk II blueprint not yet given out, chosen when it is built.

### S2.5 New systems

Three small pieces:
1. **`DRIVE_READY`:** a new goal, met when the xenon tank is full and the hold has a spare xenon unit
   (`ShipTanks.spareUnits`).
2. **THE DRIFT, a station at Teide** (`stations.yaml`, placed as the Long Table is).
   - It is owned by SCAVENGERS, and wants salvage and data cores.
   - It sells Halcyon salvage and spare parts cheaply.
   - It refuses to trade while the Driftborn are hostile, as any station does.
   - It gives the bible's "floating market of patched hulks" a place in the game, and gives THE DRIFT
     a station to fly to.
3. **The pass 1 gate-jump fix** (S2.2).

Everything else uses what pass 1 built: `SITE_FOUND`, `SITE_SALVAGED`, `CONTRACTS_DONE`, rank needs
that name a mission, and mission rewards.

### S2.6 Rank 4 (decided: the settlement and the reveal)

Today rank 4, FRONTIER CONCERN, needs **one settlement**. Two things hang on rank 4:
- **Campaigns** are offered from it, including THE RIGEL LINE against the Void.
- **FOREMAN starts to speak** from it (Act 3).

So the reveal must come before rank 4, or FOREMAN talks to a player who has not been told what he is.

- **Chosen (2026-12-05):** in STORY, rank 4 needs the settlement **and** SITE PREPARATION. This is the same
  pattern as rank 3 and THE CHARTER: `{ settlements: 1, mission: SITE_PREPARATION, ready: "LEDGER
  HAS SOMETHING TO SHOW YOU IN RIGEL" }`.
  - FREE PLAY keeps the settlement alone.
  - A save already at rank 4 counts SITE PREPARATION as done when it loads, as pass 1 does for the
    charter.
- **Not chosen:** rank 4 from SITE PREPARATION alone, as the bible's Act 2 finale says, with
  settlements left to Act 3. This is closer to the bible. But it drops a need the game already
  teaches, and makes rank 4 easier in STORY than in FREE PLAY.

### S2.7 Lines

About 32 new lines, recorded with Eleven v3. No new voice is needed.

| Speaker | Lines |
|---|---|
| Sorensen | 6: THE LONG TABLE, with her grandmother and the families |
| Rattle | 4: THE DRIFT, with the singing |
| Okafor | 4: THE LISTENING POST, with the blacked-out lines |
| Vance | 4: SALVAGE RIGHTS, and each choice |
| Comptroller | 4: THE FIRST INVOICE, and each choice |
| LEDGER | 10: the drive teaching and its nudge, the THE PAPERWORK nudge re-recorded, Sirius-B, the KEEP choice, the reveal, the chain's completion |

### S2.8 Build order

On `feature/lore`, in two parts, each committed and QA'd on its own:
1. **2a, out of the core:**
   - The pass 1 gate-jump fix.
   - `DRIVE_READY`.
   - The Drift station.
   - THE LONG TABLE, THE DRIFT and THE LISTENING POST.
   - THE QUIET YEARS chain (all six entries; three can be unlocked in 2a).
   - Their lines.
   - Tests: no Act 2 mission before THE CHARTER or in FREE PLAY, `DRIVE_READY`, each mission's
     steps, the Drift's trading.
2. **2b, the machine:**
   - SALVAGE RIGHTS, THE FIRST INVOICE and SITE PREPARATION.
   - The rank 4 rule and its old-save rule.
   - The rest of the lines.
   - Tests: the choices and their standing, the reveal, and rank 4 in STORY and in FREE PLAY.

**As built (2a):**
- **The gate-jump fix:** THE PAPERWORK's jump step now says to left click the gate to Alpha Centauri,
  use Go to and press J. Okafor's take line and LEDGER's nudge were re-recorded to match.
- **New goals:** `DRIVE_READY` (`JumpController.canJumpAndReturn`: the tank can be filled and one
  spare unit is left, so a half tank needs two units) and `CARGO_HELD` (at least an amount of an item
  in the hold).
- **THE DRIFT** is `TEIDE_MARKET` (owner SCAVENGERS, Teide II). It wants data cores, salvage and
  drones, and sells only Halcyon salvage, salvage, hull plates, xenon and oxygen. Selling xenon lets
  THE DRIFT skip a drive step.
- **THE LONG TABLE delivers 20 iron, not 10 hull plates.** Hull plates cannot be bought in the core,
  and iron can be bought or refined. Its steps: `CARGO_HELD EL_FE 20`, `DRIVE_READY`, `IN_SYSTEM
  TAU_CETI`, `NEAR STATION`, a DELIVER stage (3,000 CR), then a HOLD stage of 2 Syndicate raids.
- **THE DRIFT:** after THE LONG TABLE, offered once HALCYON GEAR is done. `IN_SYSTEM TEIDE`, `NEAR
  STATION`, `SITE_SALVAGED teide_hauler`.
- **THE LISTENING POST:** after THE LONG TABLE. `DRIVE_READY`, `IN_SYSTEM VEGA`, `SITE_SALVAGED
  vega_listening_post`.
- **THE QUIET YEARS** (`quiet_years`) has all six entries. Entries 4 to 6 are unlocked by 2b's
  missions. (2b changed its blueprint and added its CHAIN_COMPLETE line.)
- **Lines:** 14 new and 2 re-recorded (voice script 4.21).
- **Tests:** `ActTwoMissionsTest` (13).

**As built (2b):**
- **SALVAGE RIGHTS** (Vance): after THE LONG TABLE, offered once THE UNDERBID is done. `DRIVE_READY`,
  `IN_SYSTEM SIRIUS_B`, `SITE_FOUND` then `SITE_SALVAGED sirius_b_graveyard`, then the choice. SELL
  pays 60,000 CR and KESSLER_VANCE +10. KEEP gives `BP_TORPEDO_BAY_MK2`: a choice option may now name
  a `blueprint`.
- **THE FIRST INVOICE** (Comptroller): after THE LONG TABLE, offered on `EVENT
  TRIBUTE_DEMANDED:SYNDICATE` (another faction's demand does not count). PAY ON ACCOUNT is -15,000 CR
  and SYNDICATE +10. CONTEST is SYNDICATE -10, then a KILL stage of 3 Syndicate ships at Aldebaran
  that pays 20,000 CR.
- **SITE PREPARATION** (LEDGER): after THE LISTENING POST, offered once SALVAGE RIGHTS is done.
  `DRIVE_READY`, `IN_SYSTEM RIGEL`, `SITE_FOUND rigel_site_prep` (the scan reaches 40 km), with the
  reveal as the scan's done line. Pays 50,000 CR.
- **Rank 4** in `company.yaml`: `{ settlements: 1, mission: SITE_PREPARATION, ready: "LEDGER HAS
  SOMETHING TO SHOW YOU IN RIGEL" }`. FREE PLAY ignores the mission, and a save already at rank 4
  counts SITE PREPARATION as done on load (as pass 1 does for the charter).
- **THE QUIET YEARS** pays 75,000 CR and `BP_MISSILE_POD_MK2`, the one Mk II blueprint no reward or
  site gives (2a had picked the autocannon, but the Sirius-B graveyard's loot already holds one).
  LEDGER has a CHAIN_COMPLETE line for it.
- **Lines:** 16 (voice script 4.22).
- **Tests:** `ActTwoMachineTest` (8); `SettlementsTest` now checks rank 4 in STORY with and without
  SITE PREPARATION, and in FREE PLAY; the save fixture has SITE PREPARATION done.

### S2.9 Out of scope for pass 2

- Act 3 (pass 3): Kessler-Vance arming the Syndicate, Okafor's leak, the first leviathan, player
  gates.
- FOREMAN speaking: from rank 4, as built.
- The Orbis loan, which is still left for a later pass.
- New combat: the HOLD and KILL stages use the threat engine as it is.

## Story pass 3 in detail: Act 3, the Reach

**Status:** designed and built 2026-12-06 (3a and 3b). Rank 5 decided with the user: a campaign and THE HEARING (S3.6).

Act 3 runs from the reveal at Rigel (rank 4) to the Foundry (bible 8, "Act 3: The Reach"). The
company becomes a power. The bible's beats are:
- an alliance with the Holdouts;
- Kessler-Vance arming the Syndicate, and lobbying to revoke the charter;
- the first leviathan at Betelgeuse: the Choir is real;
- Okafor leaking the classified Severance file: **layer 3**, the gates were built on living wells;
- FOREMAN asking for the registration code (built in 9a);
- the first player-built jump gate, on an empty well or a living one;
- the finale: a Void campaign through Rigel and Zeta Puppis to the Foundry.

**Most of Act 3 is already in the game as systems.** Settlements (phase 7), the three campaigns (8a and
9a), wells and gates (8b), the Choir (8c) and FOREMAN's registration requests (9a) all exist. Pass 3
does not add new mechanics for them. It adds six missions that **tie them into a story**, and sets up
what pass 4 expects of Act 3 (S4.11):
- **Okafor leaks the Severance file**, which THE CODES refers back to;
- **Kessler-Vance lobbies against the charter**;
- **the first leviathan**, so CASE FOR THE CHOIR in Act 4 is a second visit, not a first.

**All of pass 3 is STORY only,** like passes 1 and 2. It is mostly YAML: six missions, one new goal,
one new site, and an Archive chain.

### S3.1 Rules carried over from passes 1 and 2

- **Nothing makes the player wait while air runs out.** No mission has a timer.
- **Each mission is offered after something the player has done,** and names any new keys.
- **The danger rises a tier at a time.** Act 3 goes to tier 3 (Aldebaran, Betelgeuse) and uses the
  campaigns for tiers 4 and 5. No mission sends the player into the Void's space: the campaigns do
  that, with allies.
- **The sandbox is never blocked.** Every mission can be put off. None is needed except THE HEARING,
  for rank 5 (S3.6).
- **The campaigns stay campaigns.** Operation Lantern, the Rigel Line and the Foundry are offered by
  the campaign board as built. Pass 3 does not wrap them in missions. Its missions run alongside them.

### S3.2 The shape of Act 3

Three threads, which can run in any order once rank 4 is reached:

1. **The Holdouts and the guns:** THE COMPACT (Sorensen), then THE NEW GUNS (Okafor), then THE
   HEARING (Vance). The company signs with the Holdouts, finds Kessler-Vance weapons on Syndicate
   ships, and has to defend the charter against Kessler-Vance's petition.
2. **The Choir and the file:** THE SONG (Rattle), then THE SEVERANCE FILE (Okafor). The player sees a
   leviathan rise, then Okafor leaks the file, and LEDGER reads it beside Betelgeuse's living well.
3. **The gate:** THE FIRST GATE (LEDGER), from rank 5, once the file has been read. The player builds
   a gate knowing what a living well is.

The finale is the Foundry campaign, as built. Winning it offers THE CODES, which opens Act 4.

### S3.3 The missions

Six missions in `missions.yaml`, after Act 2's.

| Mission | Poster | Offered | Steps | Reward |
|---|---|---|---|---|
| **THE COMPACT** | Sorensen | SITE PREPARATION done | Reach FRIENDLY with the Holdouts (`STANDING HOLDOUTS:FRIENDLY`); fly to the Long Table (`IN_SYSTEM TAU_CETI`, `NEAR STATION`); **choice** with one option, SIGN THE COMPACT | HOLDOUTS +15, entry 1 |
| **THE SONG** | Rattle | SITE PREPARATION done | Jump to Betelgeuse; find the Singing Shoal (`SITE_FOUND betelgeuse_song`, which exists); find the herd (`NEAR HERD`); stay until a leviathan rises (`EVENT CHOIR_LEVIATHAN_RISEN`) | SCAVENGERS +10, entry 2 |
| **THE NEW GUNS** | Okafor | THE COMPACT done | Destroy 3 Syndicate ships at Aldebaran (KILL); salvage the Syndicate freighter they were escorting (`SITE_SALVAGED aldebaran_kv_freighter`, a new hidden wreck); LEDGER reads the serial numbers: Kessler-Vance | 40,000 CR, FEDERATION +5, entry 3 |
| **THE SEVERANCE FILE** | Okafor | THE SONG and THE NEW GUNS done | Fly to the Bureau at Alpha Centauri (`NEAR STATION`), where Okafor hands over the file off the record; jump to Betelgeuse and fly to its living well (`NEAR WELL`), where LEDGER reads the file against the well | entry 4; layer 3 |
| **THE HEARING** | Vance | THE NEW GUNS done | Fly to the Bureau (`NEAR STATION`), where Kessler-Vance's petition to revoke the charter is heard; **choice** (below) | entry 5 |
| **THE FIRST GATE** | LEDGER | THE SEVERANCE FILE done and rank 5 | Build a jump gate (`GATES_BUILT 1`, new). The objective says that an empty well is safe and a living well is the Choir's. FOREMAN notices it when it is done | 100,000 CR, entry 6 |

**THE HEARING's choice:**
- **THE SERIALS:** show the Bureau the Kessler-Vance serial numbers. The petition is withdrawn in
  embarrassment. KESSLER_VANCE -20, FEDERATION +5. Vance: "Well played. I'd have done the same."
- **THE CHARTER:** let LEDGER read the charter aloud. It "may not be revoked while any part of the
  Combine survives", and its annex lists "one accounts module". LEDGER: "I'm a part." The petition
  fails on the wording. KESSLER_VANCE -5. This pays off SOLD AS SEEN's last entry.
- **SETTLE:** give Kessler-Vance a share of the frontier salvage, and the petition is dropped.
  KESSLER_VANCE +15, HOLDOUTS -10, SCAVENGERS -5. Vance: "Partners, then. I did say I'd rather it
  were you."

Each option ends the mission; none changes later missions. Pass 4's CASE FOR THE DARK reads well
after any of them.

**The layers are hinted at, then told:**
- **Rattle at Betelgeuse:** the singing he talked about at the Drift is real, and he goes quiet.
- **Okafor's file:** the Federation found that every gate was seeded on a living well, and that the
  wells went quiet as the gates were built. The Severance was the Choir closing them. The Bureau
  published "natural instability". She leaks it because of the blacked-out lines at Vega.
- **LEDGER at the well:** it checks the file against its own readings and agrees. It also notes
  that Halcyon's gate specification preferred living wells. LEDGER does not know whether it helped
  choose them.
- **FOREMAN at the first gate:** "Unregistered gate construction detected. Halcyon Combine field
  personnel are reminded that site selection is a Combine function."

### S3.4 THE ARCHIVE: THE CLASSIFIED ANNEX

A new chain of six entries, one per mission. It holds the parts of the Severance inquiry that were never
published. The existing SEVERANCE INQUIRY chain holds what was published.
1. **The Long Table compact:** the Holdouts' first written agreement with an outsider since FC 263.
2. **Survey 12, Betelgeuse:** a Federation acoustic survey from the Gate Century that recorded the
   singing and filed it as "instrument fault".
3. **Kessler-Vance export licence:** weapons shipped to "agricultural co-operatives" in Aldebaran.
4. **Classified annex A:** "Each gate was seeded on a living well. Each well fell silent as its gate
   was built. Recommend the finding be published as natural instability."
5. **Petition to revoke:** Kessler-Vance's petition, with the Bureau's note on how it ended.
6. **Halcyon gate specification, site selection:** "Wells showing biological activity are preferred.
   They hold a gate more steadily." Signed off by FOREMAN, for the Combine.

It pays 150,000 CR and HOLDOUTS +10. (A chain's reward can be credits, a blueprint and standing, and
every Mk II blueprint has been given out already.)

### S3.5 New systems

Three small pieces:
1. **`GATES_BUILT`:** a new goal, met when the company has at least the amount of finished jump
   gates. It is a count, not an event, so a gate built before the mission is offered still counts.
2. **`aldebaran_kv_freighter`:** a new hidden WRECK site at Aldebaran, a Syndicate freighter with
   Kessler-Vance crates. It has no entry of its own (THE NEW GUNS gives one), like `sol_halcyon_tug`.
3. **The rank 5 rule** (S3.6).

Everything else uses what exists: `STANDING`, `NEAR WELL`, `NEAR HERD`, `EVENT
CHOIR_LEVIATHAN_RISEN`, `SITE_FOUND` and the KILL stage.

### S3.6 Rank 5 (decided: a campaign and THE HEARING)

Today rank 5, FRONTIER POWER, needs **one campaign won**: any of them, so Operation Lantern alone
earns it. Rank 5 unlocks jump gates, and the Foundry waits for the Rigel Line. The options for
STORY are:

- **Chosen (2026-12-06), option A: a campaign and THE HEARING.** `{ campaigns: 1, mission: THE_HEARING, ready:
  "KESSLER-VANCE WANTS YOUR CHARTER REVOKED" }`. The company cannot be a Frontier Power while its
  charter is in question. This follows the pattern of ranks 3 and 4: the numbers, then a story beat.
- **Not chosen, option B: the Rigel Line.** Rank 5 needs THE RIGEL LINE, not just any campaign. This is closer to
  the bible, where the Void campaign is the finale and earns rank 5. But Operation Lantern would then
  not count, and it needs a new kind of need (a named campaign).
- **Not chosen, option C: no change.** Any campaign makes rank 5, and the missions are all optional.

Under A and B, FREE PLAY keeps one campaign alone, and a save already at rank 5 counts the mission as
done when it loads (as for ranks 3 and 4).

### S3.7 Lines

About 34 new lines, recorded with Eleven v3. No new voice is needed.

| Speaker | Lines |
|---|---|
| Sorensen | 4: THE COMPACT, and the signing |
| Rattle | 5: THE SONG, the herd, the leviathan rising |
| Okafor | 8: THE NEW GUNS and THE SEVERANCE FILE, with the leak |
| Vance | 5: THE HEARING, and each choice |
| LEDGER | 10: the serial numbers, the file at the well, THE CHARTER option, THE FIRST GATE, the chain's completion |
| FOREMAN | 2: the gate noticed, and its site-selection reminder |

### S3.8 Build order

On `feature/lore`, in two parts, each committed and QA'd on its own:
1. **3a, the Holdouts and the guns:**
   - `aldebaran_kv_freighter`.
   - THE COMPACT, THE NEW GUNS and THE HEARING.
   - The rank 5 rule and its old-save rule.
   - THE CLASSIFIED ANNEX chain (all six entries; three can be unlocked in 3a).
   - Their lines.
   - Tests: no Act 3 mission before SITE PREPARATION or in FREE PLAY, each mission's steps, each of
     THE HEARING's choices, rank 5 in STORY and in FREE PLAY.
2. **3b, the Choir and the gate:**
   - `GATES_BUILT`.
   - THE SONG, THE SEVERANCE FILE and THE FIRST GATE.
   - The rest of the lines, and the chain's completion.
   - Tests: the leviathan step, the file read at the well, a gate built before or after the offer.

**As built (3a):**
- **`aldebaran_kv_freighter`** in `discoveries.yaml`: a hidden WRECK at Aldebaran, "SYNDICATE FREIGHTER",
  12,000 CR and a data core in its loot. It has no Archive entry of its own; the entry comes from the
  mission.
- **THE COMPACT** (Sorensen): after SITE PREPARATION. `STANDING HOLDOUTS:FRIENDLY`, `IN_SYSTEM
  TAU_CETI`, `NEAR STATION`, then a one-option choice, SIGN. HOLDOUTS +15 and `annex_compact`.
- **THE NEW GUNS** (Okafor): after THE COMPACT. `IN_SYSTEM ALDEBARAN`, `SITE_FOUND` then
  `SITE_SALVAGED aldebaran_kv_freighter`, with LEDGER reading the serials as the salvage's done line.
  40,000 CR, FEDERATION +5 and `annex_export_licence`. **Deviation:** the design's KILL stage is
  dropped. Operation Lantern (WAR or DEAL) can withdraw the Syndicate from Aldebaran, which would
  leave the stage with nothing to kill.
- **THE HEARING** (Vance): after THE NEW GUNS. `IN_SYSTEM CENTAURI`, `NEAR STATION`, then the choice:
  SERIALS (KESSLER_VANCE -20, FEDERATION +5), CHARTER (KESSLER_VANCE -5, said by LEDGER) or SETTLE
  (KESSLER_VANCE +15, HOLDOUTS -10, SCAVENGERS -5). `annex_petition`. **Deviation:** because it
  follows THE NEW GUNS, rank 5 in STORY in effect needs THE COMPACT and THE NEW GUNS as well.
- **Rank 5** in `company.yaml`: `{ campaigns: 1, mission: THE_HEARING, ready: "KESSLER-VANCE WANTS YOUR
  CHARTER REVOKED" }`. FREE PLAY ignores the mission. A save already at rank 5 gets THE HEARING
  counted as done on load, through the same settle rule as ranks 3 and 4.
- **THE CLASSIFIED ANNEX** in `archive.yaml`: six entries, 150,000 CR and HOLDOUTS +10 for the set (a
  chain reward cannot give items, so the design's well-glass became credits). `annex_survey_12`,
  `annex_a` and `annex_gate_spec` wait for 3b; `DiscoveryConfigLoaderTest` allows them as PENDING_3B.
- 14 lines, in the voice script's section 4.23. Tests in `ActThreeMissionsTest`.

**As built (3b):**
- **`GATES_BUILT`** in `GoalKind`: met when `PlayerGates.finished` (pairs of company gates whose far
  end has appeared, each counted once) reaches the amount. A begun gate does not count; a gate built
  before the mission is offered does.
- **THE SONG** (Rattle): after SITE PREPARATION, listed after THE COMPACT so it is offered second.
  `DRIVE_READY`, `IN_SYSTEM BETELGEUSE`, `SITE_FOUND betelgeuse_song` (LEDGER on Survey 12), `NEAR
  HERD`, then `EVENT CHOIR_LEVIATHAN_RISEN`. SCAVENGERS +10 and `annex_survey_12`. A leviathan already
  up when the player arrives does not count; the player waits for the next rise.
- **THE SEVERANCE FILE** (Okafor): after THE SONG, offered once THE NEW GUNS is done. `IN_SYSTEM
  CENTAURI`, `NEAR STATION` (Okafor hands over annex A), `DRIVE_READY`, `IN_SYSTEM BETELGEUSE`, `NEAR
  WELL` (LEDGER reads the file against the living well). `annex_a`. **Deviation:** a `DRIVE_READY`
  step is added before Betelgeuse, as in Act 2's blind jumps.
- **THE FIRST GATE** (LEDGER): after THE SEVERANCE FILE, offered at rank 5. `GATES_BUILT 1`, with
  FOREMAN noticing the gate as the step's done line and his site-selection reminder as the mission's.
  100,000 CR and `annex_gate_spec`.
- **THE CLASSIFIED ANNEX** can now be finished; LEDGER's chain-complete line is in `story.yaml`. The
  PENDING_3B allowance is gone from `DiscoveryConfigLoaderTest`.
- 16 lines, in the voice script's section 4.24. Pass 3 has 30 in all, against the design's about 34:
  LEDGER has 7 rather than 10 and Okafor 7 rather than 8; the others are as designed.

### S3.9 Out of scope for pass 3

- New campaign mechanics: Operation Lantern, the Rigel Line and the Foundry stay as built.
- Kessler-Vance ships in space. Kessler-Vance arms the Syndicate, but its own ships are not added.
- The Orbis loan, which is still left for a later pass.
- Changes to pass 4. CASE FOR THE CHOIR stays as written. After THE SONG it reads as a second visit,
  which it can carry.

## Story pass 4 in detail: Act 4, the endings and the post-game

**Status:** designed 2026-12-04; built on `feature/lore` in three parts, 4a, 4b and 4c (2026-12-05),
awaiting QA. S4.17 to S4.19 list where the build differs. Decisions taken with the user:
- **Pass 4 was built first.** Passes 1 to 3 came after it (2026-12-05 and 12-06). Where pass 4 relies on
  an earlier act (the Holdouts trusting the company, Okafor's leak, the first leviathan), S4.11 says
  so; the continuity pass recorded there brought its lines into line with the acts before it.
- **Story missions.** Pass 4 adds the bible's hand-written story missions (bible 9.2) as a small
  engine on top of the tour engine. Passes 1 to 3 will reuse it.
- **Two new voices:** **Mother Abeke Sorensen** (Holdouts) and **Margit Vance** (Kessler-Vance). Both
  are now met first in Acts 1 and 2.
- **The wells stirring has a small payoff:** Choir migrations, empty wells waking, well-glass
  returning, and gates the Choir accepts. No new star systems; expansions still plug in later.
- **The story never blocks the sandbox** (bible 8). Every mission is optional, none expires, and the
  Directive can be chosen whether or not any mission was done.

### S4.1 The shape of Act 4

Act 4 runs from the Foundry's fall to the eldest's decision, in three movements:

1. **Before the choice** (four missions, any order once the first is done): everyone who cares makes
   their case. Okafor finds the relay, Margit Vance argues for the dark, Mother Sorensen for the Choir,
   and FOREMAN for command. LEDGER, last, tells the captain what it is.
2. **The choice** at the relay: the DIRECTIVE window as phase 9 built it, with its placeholder words
   rewritten, and the ending card replaced by a short voiced **epilogue**.
3. **After the choice:** a two-mission thread for the chosen ending, then **the eldest**, offered after
   any ending. The eldest's decision closes the story; the post-game runs on.

The layers (bible 2) end here: layer 2 (the machine) is settled by the choice, and layer 3 (the deep)
gets its last word from the eldest, which answers without words (canon rule 3).

### S4.2 Story missions (the engine)

- **A mission** is a hand-written chain in `config/missions.yaml`, run by the same objective engine as
  the induction and LEDGER's tours (phase 2), with these differences:
  - **Any speaker** for any line: each line names its speaker, so one mission can be Okafor's intro,
    LEDGER's nudge and FOREMAN's interruption.
  - **Offered by the story, not taught:** an `offerWhen` names what must be true: a campaign won, a
    mission done, an ending chosen (any or a given one), the eldest decided, company rank, standing.
    The offer is a comms line from the poster and a card on the objective panel: **TAKE IT** or
    **NOT NOW**. NOT NOW leaves it on the comms log's MISSIONS list to take later.
  - **One mission at a time**, alongside a campaign. Missions can be dropped from the panel (hold to
    confirm) and taken again later from the start; nothing is lost but progress.
  - **A reward** when it ends: credits, standing, an Archive entry and, now and then, a blueprint.
- **A step** is either:
  - a **goal** from the tour library (phase 2's goals: `TARGET_SELECTED`, `WINDOW_OPEN`,
    `CARGO_GAINED`, `EVENT` and the rest), plus four new goals:
    `IN_SYSTEM {system}`, `NEAR {RELAY | ELDEST | WELL | HERD | STATION}` (within the site's own
    near distance), `GENTLE_RESIN {n}` (the Choir's gentle-resin count rises by n) and
    `STANDING {faction, band}` (the faction's standing is at this band or better); `EVENT` gains an
    optional subject (`EVENT {CAMPAIGN_WON: FOUNDRY}`);
  - or a **stage** from the campaign library (8a: `KILL`, `OUTPOST`, `SURVEY`, `DELIVER`, `HOLD`),
    run by the campaign code unchanged, with its own allies if the mission names them;
  - or a **choice**: two buttons on the objective panel, each with a label, a line of what it does,
    and an outcome (as 8a's campaign endings: standing, credits, `withdraw`, plus the post-game
    levers in S4.7). Arm and confirm as in the DIRECTIVE window.
- **Saves:** the active mission and step, the missions done and dropped, and the choices made. All
  optional; older saves load with no missions taken.

### S4.3 New speakers

| Speaker | Card | Voice (designed in ElevenLabs, like FOREMAN's) |
|---|---|---|
| **SORENSEN** | MOTHER SORENSEN · TAU CETI HOLDOUTS, Holdout gold | An older woman, blunt, warm under it, grudging with praise. Speaks for people who were left behind. |
| **VANCE** | MARGIT VANCE · KESSLER-VANCE HEAVY INDUSTRIES, steel blue | Courteous and cold. Every sentence is a proposal; every pause is a price. |

Both join `story.yaml`'s speakers. The existing COLONY WARDEN stays for settlements.

### S4.4 Before the choice: four missions

| Mission | Poster | Offered | Steps | Reward |
|---|---|---|---|---|
| **THE CODES** | Okafor | The Foundry is won | `IN_SYSTEM CRAB` · `NEAR RELAY` · `EVENT {DIRECTIVE_OPENED}` | 50,000 CR, Federation +5, Archive: *Bureau memo, disposition of FOREMAN* |
| **THE CASE FOR THE DARK** | Vance | THE CODES done | `SURVEY` the Foundry's ruins at Zeta Puppis (2) · `DELIVER` 2 Void cores to Kessler-Vance Yards, Procyon | 80,000 CR, Kessler-Vance +10, Archive: *Kessler-Vance board minutes, frontier claims* |
| **THE CASE FOR THE CHOIR** | Sorensen | THE CODES done | `IN_SYSTEM TAU_CETI` · `NEAR HERD` in Betelgeuse · `GENTLE_RESIN 3` | Holdouts +10, Archive: *A colonist's diary, the night the gates closed* |
| **LOT 7** | LEDGER (FOREMAN interrupts) | The other three done, or 2 hours of play after THE CODES | `IN_SYSTEM SIRIUS_B` · `SURVEY` the first seed depot (1) · `NEAR RELAY` | Archive: *Halcyon personnel file: LEDGER* |

- **THE CODES:** Okafor has read FOREMAN's codes from the Foundry's cores: the relay, and the
  directive number. The Bureau's position is that FOREMAN should be shut down. Her own position, off
  the record: it's the company's charter, so it's the company's call. She hints that the Bureau knew
  about the wells (layer 3 from her side).
- **THE CASE FOR THE DARK:** Vance wants the frontier empty and safe, so Kessler-Vance can file
  claims on it "properly". She is not lying; she is just not saying who the frontier will be safe for.
  If the Directive is shut down she promises a partnership; she never threatens.
- **THE CASE FOR THE CHOIR:** Sorensen's people saw the gates close in FC 263. She takes the captain
  to a herd, to watch it, not to take from it. The mission walks a player towards Rewrite's
  conditions (a leviathan seen, resin gathered gently, the Holdouts' trust) without saying so; the
  objective panel shows them once the mission is done.
- **The case for command** is not a mission: FOREMAN's registration requests (9a) become an offer
  once THE CODES is done ("Register, and all units await your instruction"), with three new lines.
- **LOT 7:** LEDGER's own beat, and its last reveal. LEDGER was the seed fleet's accounts module,
  pulled from the fleet for an audit before launch in FC 214 and never sent; it has held the fleet's
  codes for two hundred years and could have registered itself at any time. At the relay it says so,
  and asks the captain to choose: "You bought me at auction. That makes it your decision. I find I'm
  glad." FOREMAN, listening on the relay, logs LEDGER as "a missing unit, located".

None of the four is needed for the Directive. A player who goes straight to the relay can choose at
once, as now.

### S4.5 The choice

- **The DIRECTIVE window** keeps phase 9's layout and rules. Its placeholder words are rewritten in
  full: the directive, LEDGER's charter offer, and each ending's "now" and "becomes" lines.
- **Voices when an ending is confirmed:** as now, FOREMAN and LEDGER; then one more speaker for the
  side that wins or loses most: Vance for Shut it down, Sorensen for Take command, and Sorensen for
  Rewrite (a different line).
- **The epilogue** replaces the ending card: **three voiced cards** in turn, each a short scene with a
  title, two or three lines of text and one spoken line:
  1. **The relay** (FOREMAN's last order acknowledged);
  2. **The frontier** (what it becomes, voiced by Vance, Sorensen or Okafor, by ending);
  3. **The company** (LEDGER).
  GO ON moves through them; ESC closes. The epilogue can be seen again from the company window.

### S4.6 After the choice: one thread per ending

Each ending gets two missions, offered one after the other, the first an hour of play after the choice.

| Ending | Mission 1 | Mission 2 |
|---|---|---|
| **Shut it down** | **CLAIMS** (Vance): salvage a dark outpost (`SALVAGING` a "DARK OUTPOST" wreck), then a **choice**: sell the salvage rights to Kessler-Vance (150,000 CR, Kessler-Vance +10, Holdouts -10) or sign them to the Holdouts (Holdouts +15, Kessler-Vance -10). | **THE TOLL RETURNS** (Sorensen or Vance, whoever got the rights): `HOLD` Tau Ceti against 3 Syndicate raids, then a **choice** with the Comptroller: a standing invoice (the Syndicate stops raiding the near frontier, for a fee every week) or war (`OUTPOST` Epsilon). |
| **Take command** | **WORKS ORDER** (FOREMAN): collect from a Void works, `DELIVER` 4 Void cores to Kessler-Vance Yards, then FOREMAN asks for "a production schedule" (a **choice**: quotas high, works make cores twice as fast and Holdouts -10; or quotas kept, nothing changes). | **THE HOLDOUT QUESTION** (Sorensen): Holdout militia blockade a works. A **choice**: hand the Rigel works to the Holdouts (it stops making cores; the Holdout cap rises from 19 to 59, so FRIENDLY again) or break the blockade (the cap stays; Sorensen says goodbye and leaves the comms for good). |
| **Rewrite** | **THE MIGRATION** (FOREMAN and Sorensen): a herd moves from Betelgeuse to Rigel. `NEAR HERD` in each system as it passes, and `HOLD` against a Syndicate raid on the herd with the Void patrol. | **THE LONG WAY ROUND** (Sorensen): follow the migration's last leg towards WR-104; ends at `NEAR ELDEST`, which also starts the eldest's listening (S4.8). |

Each thread ends with an Archive entry for its ending (S4.9). Rattle and the Comptroller have lines in
every thread; Okafor closes each one with a Bureau view of what the frontier has become.

### S4.7 Post-game levers the choices need

The post-game (9c) is worked out from the ending. Pass 4's choices add a few saved settings it reads:
- **Shut it down:** who holds the salvage rights (`KESSLER_VANCE` or `HOLDOUTS`): Kessler-Vance
  convoys (6.3) or Holdout militia (6.4) appear around dark outposts. The Syndicate deal or war uses
  8a's `withdraw` and standing unchanged.
- **Take command:** the works rate (1 or 2 times) and the Holdout cap (19 or 59); a works handed to
  the Holdouts is left out of `VoidWorks`.
- **Rewrite:** none.

### S4.8 The eldest

- **THE ELDEST** mission: offered after any ending by **Rattle** ("Old ones are singing louder out at
  WR-104. Something big's listening."), unless THE LONG WAY ROUND brought the ship there already.
  Steps: `IN_SYSTEM WR104` · `NEAR ELDEST` · `EVENT {ELDEST_DECIDED}`. The listening, the decision and
  its rule are phase 9's, unchanged.
- **The scene:** while it listens, LEDGER reads the eldest's pulses as patterns, not words (canon
  rule 3), with three new lines at a third, two thirds and the end. Each speaker who mattered in the
  ending gets one closing line after the decision.
- **Reward:** the last entry of the Choir's Archive chain: *What the wells are*.

### S4.9 The wells stir: a small payoff

If the eldest decides the wells stir, from then on:
- **The empty wells wake:** Proxima, Aldebaran, Sirius-B and Teide become living wells. Herds graze
  there; a gate already built on one stays and costs nothing more.
- **The Choir accepts gates:** building a gate on a living well no longer costs standing or choir
  harm, and herds no longer flee a gate.
- **Migrations:** herds may appear in any frontier system with a well, whatever the ending (after
  Rewrite they already graze everywhere in the frontier).
- **Well-glass returns:** every well's field grows to the living size (90) and regrows twice as fast.

If the wells stay closed, nothing changes. LEDGER's closing line says what was lost, and the last
Archive entry reads differently. Expansions still read the decision; "the wells are opening" is how
new systems plug in later.

### S4.10 The Archive

- **A new chain, THE DIRECTIVE** (5 entries, all reachable in one save): the four missions before the
  choice, and the eldest's decision. Reward: 100,000 CR and a Mk II blueprint not yet given out.
- **A new chain, THE FRONTIER AFTER** (one entry per ending; only the chosen ending's entry is listed
  and needed, so the chain finishes in every save). This needs one Archive change: an entry may name
  an `ending`, and is hidden for the others.
- The Choir's last entry is added to an existing Choir chain if pass 3 makes one; otherwise it opens a
  one-entry chain, THE ELDEST.
- The relay entries already in `archive.yaml` (`seed_relay` and others) are rewritten from placeholder.

### S4.11 What pass 4 assumes from passes 1 to 3

Pass 4 works today without them, but reads better once they exist. Passes 1 to 3 should:
- introduce **Sorensen** and **Vance** (Acts 1 and 2), so their Act 4 voices are not new;
- show the Holdouts' trust being earned (Act 2), and Kessler-Vance lobbying against the charter
  (Act 3);
- have Okafor leak the Severance file (Act 3), which THE CODES refers back to;
- seed LEDGER's past: a line in Act 2 at Sirius-B that LOT 7 pays off.
Until then, pass 4's lines are written so they make sense to a player meeting these people for the
first time.

**Continuity pass (2026-12-06), after passes 1 to 3 were built.** In STORY, campaigns need rank 4,
and rank 4 needs SITE PREPARATION, which needs THE LONG TABLE (Sorensen) and SALVAGE RIGHTS (Vance, at
the Sirius B graveyard). So every STORY player reaching Act 4 has met both and been to the graveyard
with LEDGER. THE COMPACT, THE SONG, THE SEVERANCE FILE and THE HEARING are optional, and a line cannot
depend on whether a mission was done, so lines that touch them must read either way.
*Game review phase 10 changed the critical path:* THE CODES now needs THE SEVERANCE FILE, which follows
THE NEW GUNS (no longer THE SONG). So the path to Act 4 runs through THE COMPACT, THE NEW GUNS and THE
SEVERANCE FILE; THE SONG stays optional. The timeline
holds: the seed fleet launched in FC 214 (about two hundred years ago), the Severance was FC 263 (150).
Five lines were rewritten and re-recorded (voice script 4.25), and three briefs changed with them:
- **CASE FOR THE DARK:** Vance no longer introduces herself; she pays "as usual".
- **CASE FOR THE CHOIR:** Sorensen no longer introduces herself, and asks you to the Table.
- **THE CODES:** Okafor's aside ties the codes to the Severance file (the leaked annex, or the published
  inquiry for a player who skipped it).
- **LOT 7:** LEDGER asks to go back to Sirius B, admitting it didn't tell you everything at the
  graveyard; the take line goes "past the graveyard, to the seed depot".

### S4.12 Lines

About 110 new lines, all voiced:

| Speaker | Lines | For |
|---|---|---|
| LEDGER | ~35 | each mission, LOT 7, the epilogue, the eldest's scene |
| Sorensen (new) | ~20 | her mission, Rewrite, her threads, the eldest |
| Vance (new) | ~15 | her mission, Shut it down, CLAIMS, the epilogue |
| FOREMAN | ~15 | the offer, LOT 7, the epilogue, WORKS ORDER, THE MIGRATION |
| Okafor | ~10 | THE CODES, the thread endings |
| Rattle | ~8 | the eldest's offer, threads |
| The Comptroller | ~6 | THE TOLL RETURNS, threads |

The existing 9b and 9c lines stay; a few may be re-recorded if their wording changes.

### S4.13 UI

- **Objective panel:** mission offers (TAKE IT / NOT NOW), steps, and choice buttons (arm and confirm).
- **Comms log:** a MISSIONS list of offers not yet taken, and those done.
- **Epilogue cards** (S4.5), and REPLAY EPILOGUE in the company window.
- **Speakers' cards** for Sorensen and Vance.

### S4.14 Saves

All optional, so older saves load with none of it: missions (S4.2), the post-game settings (S4.7) and
whether the epilogue has been seen. The wells-stir payoff is worked out from the eldest's saved
decision.

### S4.15 Build order

Built on `feature/lore` like phase 9, in three parts, each committed and QA'd on its own:
1. **4a, the engine and the voices:** `missions.yaml`, the mission engine with goals, stages and
   choices, the four new goals, offers on the panel and in the comms log, saves; Sorensen's and Vance's
   voices designed; tests with a test mission.
2. **4b, before the choice:** the four missions, FOREMAN's offer, the rewritten DIRECTIVE text, the
   voiced reactions, the epilogue cards, THE DIRECTIVE chain, lines, tests.
3. **4c, after the choice:** the six thread missions and their post-game levers, THE ELDEST mission
   and scene, the wells-stir payoff, THE FRONTIER AFTER chain, lines, tests.

### S4.16 Out of scope for pass 4

- Story passes 1 to 3, and any rewrite of Acts 1 to 3 content.
- New star systems (expansions), and Kessler-Vance ships in space.
- Revisiting the ending in the same save.
- Cutscenes: the epilogue is cards with voices, not animation.

### S4.17 As built: 4a

- **Config:** `config/missions.yaml` (empty list for now; its header documents the format), read by
  `MissionConfigLoader` into `MissionRules`. Checked at load: unique ids, `after` and `MISSION_DONE`
  naming real missions, each step having exactly one of goal, stage and choice, a choice having two
  or more options, the reward's Archive chain and blueprint existing, and every line's speaker and mp3.
  `offerWhen` is `anyOf` of `allOf` goal lists; a line names its own `speaker` or the poster says it.
- **Engine:** `Mission` (one mission's status, step and progress) and `Missions` (all of them, the
  choices made, offers), driven from `StoryEvents` beside the tours. Stages run through the new public
  `company.StageRun`, which wraps the campaign stage code (progress, HOLD, deliveries and pay).
  `MissionOutcome` pays choices and rewards; `MissionChoices` keeps "mission.step" → option.
- **Goals:** the four designed (`IN_SYSTEM`, `NEAR`, `GENTLE_RESIN`, `STANDING`, plus `EVENT` with a
  subject as `CAMPAIGN_WON:FOUNDRY`), and five more for `offerWhen`: `CAMPAIGN_WON`, `MISSION_DONE`,
  `ENDING` (ANY or one ending), `ELDEST_DECIDED` (STIR or CLOSED) and `RANK`. Checks are in
  `MissionChecks`. New events: `MISSION_OFFERED`, `MISSION_TAKEN`, `MISSION_CHOICE`
  (subject "mission.option") and `MISSION_DONE`.
- **UI:** `MissionPanel` draws in the poster's colour on the objective panel: TAKE IT / NOT NOW, the
  step's objective, DELIVER where a stage can, choice buttons (click to arm, SURE? AGAIN to confirm)
  and DROP (click again to confirm). The comms log has a MISSIONS WAITING list with TAKE buttons.
- **Saves:** `SaveGame.missions` (field 23): each mission's status, step, progress and next raid time,
  and the choices made. Older saves load with none.
- **Voices:** designed in ElevenLabs and saved as "SpaceINC - Sorensen" (`ri5IngunneWAuX2Mjx3Y`) and
  "SpaceINC - Vance" (`3DaGkgYKBrxy3XnxB7G9`). Both are speakers in `story.yaml` (SORENSEN in Holdout
  gold, VANCE in steel blue); their lines come with 4b.
- **Differences from the design:**
  - A mission is offered only while no tour is showing; tours come first.
  - NOT NOW and DROP both leave the mission waiting on the comms log; DROP starts it again from step 1.
    DROP is click-twice, not hold.
  - Mission stages have no allies yet, and choices have no post-game levers yet (both 4c).
  - The comms log lists missions waiting, not those done.
- **Tests:** `MissionsTest`, `MissionGoalsTest`, `MissionConfigLoaderTest` and `MissionSavesTest`,
  run on a test mission (`missions-test.yaml`: a goal, a delivery stage, a choice and a reward) and
  four bad configs; the save round trip covers missions.

### S4.18 As built: 4b

- **The four missions** are in `config/missions.yaml`: THE_CODES (Okafor, offered once FOUNDRY is
  won), CASE_FOR_THE_DARK (Vance) and CASE_FOR_THE_CHOIR (Sorensen), both after THE_CODES, and LOT_7
  (LEDGER), after THE_CODES once both cases are done or 120 minutes have passed. Steps and rewards are
  as S4.4; THE CASE FOR THE CHOIR goes to Tau Ceti, then Betelgeuse, then near the herd, then 3 gentle
  resin. Mission stages pay nothing; the rewards pay.
- **Surveys never block a story:** a mission's SURVEY stage counts as done on arrival in a system with
  nothing left to survey or identify (`StageRun`), since bodies can only be surveyed once.
- **FOREMAN's offer:** FOREMAN_REGISTRATION now has a subject: ASK, or OFFER once THE CODES is done,
  with three new FOREMAN lines (`Foreman.registration`).
- **The DIRECTIVE window's words** are rewritten in `config/directive.yaml`: the directive (198 years
  elapsed), LEDGER's charter offer, and each ending's "now" and "becomes".
- **Reactions:** Vance (Shut it down) and Sorensen (Take command, Rewrite) speak after FOREMAN and
  LEDGER when an ending is confirmed.
- **The epilogue** (`directive.yaml` `epilogue`, `Epilogue`, `EndingCard`): three cards per ending,
  THE RELAY (FOREMAN), THE FRONTIER (Vance, Sorensen or Okafor) and THE COMPANY (LEDGER). Each speaks
  its line as it opens; GO ON moves on, CLOSE after the last, ESC closes. EPILOGUE in the company
  window replays it. `StoryWindowState.endingCardOpen` became `epilogueCard`.
- **THE DIRECTIVE chain** in `archive.yaml`: four entries, one per mission, paying 100,000 CR and
  BP_SHIELD_GEN_MK2. The eldest's fifth entry joined it in 4c (S4.19).
- **Lines:** 39 recorded with Eleven v3 on 2026-12-05: Okafor 5, Vance 6, Sorensen 7, LEDGER 14,
  FOREMAN 7. Two LEDGER lines (`vo_ledger_relay_found_01`, `vo_ledger_chosen_shut_down_01`) were
  re-recorded to say two hundred years, not four: FOREMAN launched in FC 214 and the game is FC 412.
- **Differences from the design:**
  - The objective panel does not yet show Rewrite's conditions after THE CASE FOR THE CHOIR.
  - ~~LOT 7's two-hour wait starts again after a load (offer timers are not saved).~~ Fixed in phase 3
    of `docs/game-review-roadmap.md`: an offer timer starts when the mission before it is done, and is
    saved (`MissionState.waiting_since`).
- **Fixed later (game review, phase 3):**
  - An ending chosen before THE CODES was done left THE CODES waiting for ever, and with it the cases
    and LOT 7. An ending now needs THE CODES done; an older save with an ending chosen settles THE
    CODES, the two cases and LOT 7 on load (`Directive.settleLoaded`).
  - Choosing an ending now gives rank 6, SOVEREIGN CHARTER, which nothing gave before.
  - THE FIRST INVOICE counts a Syndicate tribute demand raised at any time (`EVER_RAISED`), not only
    one raised while it was being looked at.
  - Once-a-game comms lines are always queued, so a busy fight no longer drops them.
- **Tests:** `ActFourMissionsTest`, `EpilogueTest`, `StageRunTest`, a FOREMAN offer test in
  `ForemanTest`; the Archive test counts entries unlocked by missions, and the line check counts the
  epilogue's lines.

### S4.19 As built: 4c

- **The thread missions** are in `config/missions.yaml`, each offered an hour after its ending:
  - Shut it down: CLAIMS (Vance: near a dark outpost, salvage, then give the salvage rights to
    Kessler-Vance or the Holdouts), then THE TOLL RETURNS 20 minutes on. It has two missions,
    `THE_TOLL_RETURNS_KV` (Vance) and `THE_TOLL_RETURNS_HOLDOUTS` (Sorensen), one per rights holder,
    which share their steps through YAML anchors: hold Tau Ceti, then the Comptroller's terms, then,
    only if WAR was chosen, the Syndicate outpost at Epsilon.
  - Take command: WORKS ORDER (FOREMAN: 4 Void cores to the Procyon market, then quotas HIGH or
    KEPT), then THE HOLDOUT QUESTION (Sorensen: Rigel, then HAND_OVER or BREAK the blockade).
  - Rewrite: THE MIGRATION (FOREMAN: Betelgeuse, the herd, Rigel, the herd, then hold Rigel), then
    THE LONG WAY ROUND (Sorensen: WR-104, near the eldest).
  - Each pair's last mission unlocks that ending's entry of a new chain, THE FRONTIER AFTER.
- **The mission engine gained:** a CHOSEN goal (`MISSION.step.OPTION`); ENDING goals that wait
  `amount` minutes after the ending; NEAR DARK_OUTPOST; and `onlyIf: step.OPTION`, a step run only
  if that option was chosen earlier. The loader checks it names an earlier choice step and option.
  An OUTPOST stage counts as done on arrival when the outpost is already gone, since an ending or a
  campaign may have destroyed it.
- **Post-game levers** (`Aftermath`) are read from the choices, so nothing new is saved:
  - The salvage rights. Holdout rights base the Holdout militia at a dark outpost. Kessler-Vance
    rights add a convoy endpoint there, THE KESSLER-VANCE CLAIM.
  - HIGH quotas make the Void works twice as fast.
  - HAND_OVER: the Rigel works makes nothing for the company, and Holdout standing may reach 59 after
    any ending.
  - BREAK: Mother Sorensen is silenced on the comms for good (`Comms.silence`).
- **THE ELDEST** (Rattle) is offered 30 minutes after Shut it down or Take command. After Rewrite it
  comes after THE LONG WAY ROUND, or 180 minutes on. Its steps are WR-104, near the eldest, then
  ELDEST_DECIDED, so it cannot stick if the eldest decided first. It rewards `directive_eldest`, THE
  DIRECTIVE chain's fifth entry.
- **The eldest's scene:**
  - LEDGER remarks at one third and two thirds of the listening (ELDEST_LISTENING).
  - The decision unlocks "What the wells are", in a variant for each outcome. They are a new chain,
    THE ELDEST, and the entries are named in `directive.yaml`.
  - Those who mattered in the ending have a last word (ELDEST_FAREWELL): Vance and Okafor after Shut
    it down, FOREMAN and Sorensen after the other two.
- **The wells stir** (`Stir`):
  - The four empty wells count as living: the Choir grazes there, and the HUD, map and gate window
    show them so.
  - Gates no longer cost standing or Choir harm, and the Choir no longer flees them.
  - Well-glass fields widen to a living well's size and grow back twice as fast.
  - If the wells stay closed, nothing changes.
- **Archive variants:** an entry may be kept for one ending or decision (`only` in `archive.yaml`).
  The Archive lists only the variants that could still come to pass, and one variant finishes its
  chain.
- **Lines:** 53 recorded with Eleven v3 on 2026-12-05: Sorensen 13, FOREMAN 10, Vance 8, Rattle 7,
  the Comptroller 6, LEDGER 5, Okafor 4. The two TOLL missions share their lines.
- **Differences from the design:**
  - The invoice is a one-off 75,000 CR charge, not a weekly fee. It ends Syndicate raids on Tau Ceti,
    Proxima and Aldebaran for good.
  - WORKS ORDER has no separate "collect" step; the delivery step tells the player to collect at the
    works.
  - CLAIMS uses the general SALVAGING goal after reaching a dark outpost.
  - LEDGER's two remarks are new lines; the existing decided lines are the eldest's last line.
  - The Kessler-Vance claim is a convoy endpoint, not a new kind of ship.
  - Mission stages still have no allies. After Rewrite, the post-game Void allies cover THE
    MIGRATION's hold.
  - Mother Sorensen is silenced from the BREAK choice every frame; nothing more is saved.
  - If the queue is full when the eldest decides, a farewell line may be dropped, as any reaction is.
- **Tests:** `ActFourThreadsTest`, `AftermathTest`, `StirTest`, `ArchiveVariantsTest`, the eldest's
  marks, entries and farewell in `EldestTest`, OUTPOST stages in `StageRunTest`, and ENDING minutes
  in `MissionGoalsTest`. The Archive test now counts 6 chains and the eldest's entries. The line
  check counts a shared mission line once.

## Open questions

1. **Comms card position:** top-left under the threat line, or bottom-left above the cargo bar?
2. **Keys:** which keys for the comms log and the faction panel?
3. **Reputation strength:** should standing ever lock you out of core stations (EVE-style), or only
   change prices and patrols?
4. **Rank unlocks in phase 3:** answered 2026-12-04: yes, new things only (bigger contracts, bounties
   against outposts, a cheaper jump drive); nothing a save already has is ever taken away.
