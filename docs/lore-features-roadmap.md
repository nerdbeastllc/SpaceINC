# Roadmap: Features That Enable the Universe Bible

The universe bible (`docs/universe-bible.md`) describes a game with characters, factions you can win
over, contracts, discoveries, planets, allies, campaigns and creatures. Most of that needs systems the
game does not have yet. This roadmap builds those systems first, **story-neutral but named after the
bible**, and only writes the story into them once enough exist to carry it: **critical mass**.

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
| **Prologue and Act 1** (core) | Comms, reputation, contracts, company rank | Phase 2 |
| **Act 2** (near frontier) | Act 1 plus discoveries and the Archive, planet surveys, station identities | Phase 4 |
| **Act 3** (becoming a power) | Act 2 plus allies, settlements, campaigns, player gates, the Choir | Phase 7 |
| **Act 4 and endings** | Everything, plus FOREMAN's comms and the ending switches | Phase 8 |

So the first story pass (Prologue and Act 1) can start after only two phases.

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

## Phase 2: Contracts and company rank

### 2.1 Objectives and contracts

- **An objective engine** that contracts and, later, story missions both use. An objective is a small
  typed condition with progress: DELIVER (items to a place), BUILD (a structure type in a system),
  DESTROY (hostiles, or an outpost), DEFEND (a structure for N minutes), REACH (a system or body),
  SCAN (a body or a point of interest, from phase 3).
- **Contract boards** at stations. Each faction that owns stations posts contracts in its own voice,
  built from templates in YAML. A board offers 3 to 5 contracts and refreshes over time.
- Contracts pay credits and standing, and have a time limit. Failing or abandoning costs a little
  standing.
- **Tracked contracts** show on the HUD with progress ("HULL PLATES 120 / 400").
- The existing Federation patrol contract becomes one contract type on the same board.

### 2.2 Company rank

- Six ranks from the bible (Sole Trader to Sovereign Charter), earned by **net worth, contracts
  completed and milestones**, all in YAML.
- Each rank unlocks something visible. In phase 2 only ranks 1 to 3 have real unlocks, chosen so
  **nothing a current save already has is taken away** (rank is computed on load, and anything already
  built stays usable).
- A rank-up is a moment: a comms message from LEDGER or Okafor and a banner.
- **Company name and livery** are picked at rank 2: a colour pair used on structures and drones.

**After phase 2: Story pass 1 (Prologue and Act 1).** A first-launch prologue, LEDGER waking up, the
Okafor contract chain, the Kessler-Vance underbid, the scripted first contact with Rattle, and the
charter at the end of Act 1.

---

## Phase 3: Discoveries and the Archive

- **Points of interest** placed per system in YAML: wrecks (Halcyon, colony ship, Federation), dead
  stations, data caches, anomalies. They show on the system list once found.
- **Finding them:** some are visible, some need the ore scanner range or a new **survey scan** (hold
  on a body or a point of interest for a few seconds).
- **Salvaging** a point of interest gives loot (blueprints, Halcyon salvage, credits) and may unlock an
  **Archive entry**.
- **The Archive:** a codex window. Entries belong to chains ("The Severance Inquiry, 2 of 6"). A
  finished chain gives a reward. This is the main way to add lore to the game without missions.
- Wrecks from combat (`WreckField`) stay as they are: points of interest are hand-placed and lasting.

## Phase 4: Planets, stations and trade goods

- **Planet surveys:** scan a planet or moon from orbit to reveal its resources, habitability and
  anything hidden there. Each body gets a short description from YAML.
- **Planet outposts:** a new structure type placed **on** a body instead of in space: surface mining,
  gas giant harvesting (gas giants only), and later a settlement site. Built from the existing
  structure and materials flow.
- **Station identities:** every station gets a name, an owner faction and a market leaning from YAML.
  "NPC MARKET STATION" becomes, for example, "OKAFOR'S BUREAU, ALPHA CENTAURI (FEDERATION)".
- **New trade goods with a story:** Halcyon salvage, Holdout goods, and (from phase 7) Void cores, choir
  resin and well-glass. Each has a source, a lore line and markets that want it.

**After phase 4: Story pass 2 (Act 2).** The Holdouts at Tau Ceti, the Drift, the Sirius-B wrecks, the
Vega listening post, the Syndicate invoices and the Rigel reveal.

## Phase 5: Allies

- **Allied NPC ships** built on the hostile AI with the sides swapped: escorts you hire, Holdout militia
  defending their systems, convoys that trade between stations.
- **Hiring:** at FRIENDLY standing, a faction offers escorts for a fee and a time.
- **Convoys:** NPC freighters that travel between stations. They can be raided by hostiles and escorted
  by you (a contract), which makes the frontier feel inhabited.
- The Federation patrol becomes one kind of ally.

## Phase 6: Settlements and colonies

- Planet outposts grow into **settlements** once a system is secured and the Holdouts are FRIENDLY:
  colonists arrive, the settlement produces goods and asks for supplies and defence.
- **Colonies** under your charter at rank 4: they pay income, raise militia and have simple needs
  (supplies, safety). An unhappy colony produces less and complains on comms.

## Phase 7: Campaigns, player gates and the Choir

- **Campaigns:** chains of objectives against a faction across several systems, with allies joining.
  Each campaign changes the map when it ends: outposts gone for good, a faction pushed back or a deal
  signed.
- **Wells and player-built jump gates:** wells appear on the galaxy map near some stars. A gate is a
  megastructure built on a well with well-glass, and it links two systems permanently.
- **The Choir:** drifters in belts and leviathans in gas giants, with simple herd behaviour. They can
  be followed and harvested gently, or hunted. Hunting has standing costs.

**After phase 7: Story pass 3 (Act 3).**

## Phase 8: The endgame

- FOREMAN's comms, the Crab Pulsar relay, the Foundry campaign and the three ending switches. Each
  ending changes faction behaviour in the post-game.

**After phase 8: Story pass 4 (Act 4, endings and the post-game).**

---

## Phase 1 in detail

**Status:** built on `feature/lore-phase1-comms-reputation` (2026-12-03), awaiting QA. What was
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

## Open questions

1. **Comms card position:** top-left under the threat line, or bottom-left above the cargo bar?
2. **Keys:** which keys for the comms log and the faction panel?
3. **Reputation strength:** should standing ever lock you out of core stations (EVE-style), or only
   change prices and patrols?
4. **Rank unlocks in phase 2:** is it acceptable to gate *new* things (such as frontier charter
   benefits) behind rank, as long as existing features stay open?
