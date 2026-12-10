# SpaceINC: a brutally honest review

Reviewed on 2026-12-09 against commit `921cc1d`. That commit is both `dev` and `feature/threat-status`. Nothing in the code or config was changed for this review.

Each finding is marked:
- **[V]**: verified in the code or config cited.
- **[I]**: inferred from verified rules. The arithmetic is shown so you can check it.

---

## Verdict

The game has an unusual amount of *built* system: combat, a threat director, background simulation, five drone types, refineries, factories, surveys, settlements, wells, gates, three campaigns, an ending and a post-game. The lore is wired up carefully, and the loaders validate every id. The problem is the order in which a player meets it all.

- **The story has a wall in front of it.** The first story mission waits for a built structure (`missions.yaml` THE_PAPERWORK, `STRUCTURES: 1`). Every structure needs manufactured parts. The blueprints for those parts cost about **1.2M CR** before you can make even the cheapest one. The player starts with 2,000 CR and one drone.
- **The economy lies about itself.** The real money is in refining, and you can add refineries for free with no limit. No one tells the player either fact.
- **The frontier has no economic reason to exist.** Ore purity is shown but does nothing.
- **There are several ways to die suddenly and for good.** One click on the galaxy map can jump you into a tier 5 system in the first minute. Running out of oxygen is permanent game over. There is no way to call a tow.

Put together: a new player either:
- grinds raw ore for many hours with nothing new happening, or
- stumbles into a tier 5 system and dies, or
- finds the refinery trick and breaks the curve.

None of these is the game you designed. Most of the fixes are config or small code changes, not new systems.

---

## Timeline of a new game (STORY mode)

**Starting state** (`items.yaml` `economy.startingCredits`, `starterCargo`):
- 2,000 CR
- 1 mining drone
- 20 H, 20 O, 5 Xe, 10 hematite
- ship hold of 500 kg (`ShipInventory()`); hull 500, no shield (`Ship.java:48`)

**One mining drone's output** [I]:
- 8-unit hold (`DroneBoosts.BASE_CARGO = 8`)
- 1.25 s per unit (`DroneController.MINE_SECONDS_PER_UNIT`), so 10 s to fill
- about 10 s round trip at speed 16 when the ship is parked at the rock
- Result: **about 24 ore a minute**. Asteroids never run out (`OffscreenMining` treats normal targets as endless).

**What that ore is worth.** Only 3 ores have a market price: hematite 28, chalcopyrite 38 and spodumene 52 (`items.yaml` `market`). Every other ore sells at `defaultSellPrice: 20`. With a typical Sol mix, the average is about 25 CR.

| Route | Value per ore | Income from one drone |
|---|---|---|
| Sell raw | ~25 CR | ~600 CR/min ≈ **36k CR/h** |
| Refine with **1** refinery node (the default graph) | ~180 CR (hematite → 5 Fe @12 + 5 Mn @24); 1 ore per 20 s per node (`RefineryController.CYCLE_SECONDS`) | ~3 ore/min refined, so **~32k CR/h**, plus surplus raw ore |
| Refine with **8** nodes (free, unlimited: `maxRefineries: 0`, `RefineryUiController.applyToolAction` idx 1) | ~180–290 CR | **~250k CR/h** [I] |

Refining yield is `floor(10 × 0.50 efficiency) = 5` per common element (`RefineryGraph.BASE_MAX_YIELD`, `baseEfficiency = 0.50f`). The refining fee is 2 CR. So refined ore is worth **6–10× raw**. Demand recovery is 20,000 CR of listed value per station per item per 15 minutes (`economy.demand`), which does not bind at these volumes.

### Milestones

| Milestone | Gate (evidence) | Raw-selling player | Player who adds refineries |
|---|---|---|---|
| Hostile sighting | `calmMinutes: 40`; lone skiffs every 6 min for 20 min | 40 min | 40 min |
| First contact | `firstContactMinutes: 90` | ≤ 90 min | ≤ 90 min |
| Second drone (128,000 CR) | `market` DRONE_MINING `buy: 128000` | **~3.5 h** | ~30 min |
| First jump (core gate) | free; Sol links to Sirius, Centauri and Procyon (`GalaxyMap`) | any time | any time |
| First frontier jump | 1 Xe; **possible at minute 1** | (see problem 3) | |
| First structure (storage depot) | BP wire 250k + hull 300k + beam 300k + deck 350k = **1.2M**, plus a builder drone at 128k; materials ≈ 19k CR | **~10–12 h** [I, growing as drones are added] | ~2–3 h |
| **First story mission** (THE_PAPERWORK) | `STRUCTURES: 1` | **~10–12 h** | ~2–3 h |
| First player factory | BPs for beam, hull, automation (1.2M), computer (900k), conduit (480k), radiator (520k) and wire ≈ **3.95M** | 20 h+ | 5 h+ |
| Rank 3, Act 2 | 10 contracts + **2,000,000 net worth** + THE_CHARTER (`company.yaml:256`) | | |
| Rank 4, Act 3 | a settlement + FRIENDLY Holdouts + SITE_PREPARATION | see problem 6 | |

Storage depot parts, worked out: 60 beams, 60 hull plates, 40 deck plates and 20 harnesses take 45 factory jobs, about 7.5 minutes. They need 330 Fe, 120 Al, 60 Ti, 20 Mg, 30 Cu and 15 C, roughly 19k CR. **Blueprints are about 98% of the cost of the first structure.**

---

## Problems, ranked by how much they hurt the fun

### 1. The story doesn't start until hours in, behind the game's biggest grind [V]

> **Resolved in phases 4 and 11: THE_PAPERWORK follows the induction, the depot parts are buyable, and drones cost 64k.** Built; not yet confirmed in a playtest.

**Evidence:**
- THE_PAPERWORK `offerWhen: STRUCTURES 1` (`missions.yaml:38-45`).
- The induction homework says "SAVE UP FOR A BUILDER DRONE, THEN BUILD YOUR FIRST STRUCTURE" (`tours/induction.yaml:36`).
- The fabrication tour is offered only at 250,000 CR (`tours/fabrication.yaml:36-43`).
- Sub-components are "bought by stations but not sold" (`items.yaml` comment above `SUB_STRUCTURAL_BEAM`), except hull plate at The Drift in Teide (a tier 2 frontier station).
- Okafor, Rattle, the Bureau, the Halcyon hook: all of Act 1 sits behind this wall.

From minute 20 (after the induction) to the first structure, the only new things that happen are:
- combat training at minute 10;
- skiffs from minute 40;
- seven tips, one of which is a trap (problem 7).

**Fix (pick one):**
- **Best:** offer THE_PAPERWORK after the induction (or at rank 2 *or* 1 structure). Let Okafor's first contract be the thing that teaches structures. Make a later Act 1 mission reward a basic blueprint (say BP_STRUCTURAL_BEAM).
- **Or:** sell the four depot sub-components at core stations at about 1.5–2× their sell price. Then the first structure costs about 60k instead of 1.2M, and blueprints become an *optimisation*, which is how the tour already pitches them ("vertical integration").
- **Or:** drop the four starter blueprints to 25–40k each.

### 2. The real economy is hidden, and the visible one is a trap [V]

> **Resolved in phases 5 and 9: three refineries per NPC station, eight at a player station, the value shown on the Sell page and in a tip.** Built; not yet confirmed in a playtest.

**Evidence:**
- Refining is worth 6–10× raw (see the table above).
- Extra refinery nodes are free and unlimited: `maxRefineries: 0`, and the REFINERY toolbar button spawns one at no cost.
- The induction teaches wiring *one* refinery, and pitches it as a way to "make your own air" (`induction.yaml:268-276`).
- No tip, tour or LEDGER line says that refining multiplies value, or that you can add refineries (grep of `config/` and `voice-script.md` for "more/another/add refiner": no hits).
- The ledger-tips plan has a refining tip, but it is unstarred and not built.
- `baseEfficiency = 0.50` is fixed. Nothing raises it (only the save loader writes it), yet the UI shows a LOSS %. That looks like something to upgrade when it isn't.

**Effect:** the same player reaches the first structure in about 2 hours or about 12, depending on whether they find a toolbar button by accident. You can't balance anything else until this is fixed.

**Fix:**
- Cap refineries per NPC station (`maxRefineries: 2–3`) and give player stations more.
- Show "REFINED VALUE ≈ N CR" beside each ore in the sell list.
- Add a LEDGER tip at the first raw sale: "We just sold 40 hematite for 1,100. Refined, that's 7,000."
- Either add an efficiency upgrade (a refinery mod, or a rank perk) or hide the LOSS % until one exists.

### 3. One click can kill a new player; running out of oxygen is permanent [V]

> **Resolved in phase 7: jump confirmation, CALL FOR TOW, and gentler early fees.** Built; not yet confirmed in a playtest.

**Evidence:**
- Galaxy map jumps fire on one click or keys 1–9 (`GalaxyMapController`). A second click is asked for only when the jump is one-way (`JumpController.isOneWay`). The induction itself warns "don't click a star: that jumps straight away" (`induction.yaml:295`).
- Starting xenon is 5 units, so every tier is reachable at minute 1.
- In the frontier: the first event comes 1.5 minutes after arrival (`frontierFirstMinutes`). From tier 3 there is a 25% chance of an ambush on arrival. Tier 5 squads have at least 4 ships. Interceptors scramble the drives within 30 km.
- Against a 500-hull, unshielded ship, that is death in seconds [I].
- Oxygen: 1 unit a minute, with 20 to start, so **20 minutes**. At zero it is `Peril.DEAD` (`SurvivalController.java:50`).
- Oxygen keeps draining while market and refinery windows are open (`GameState.isPaused` doesn't count them).
- There is no voluntary tow. Rescue fires only when *hydrogen* runs out, and hydrogen lasts hours, so a stuck player suffocates first.

**Fix:**
- Confirm any jump into tier 3 or higher, naming the tier and showing its colour. Number keys should never jump without a confirm.
- Add a **CALL FOR TOW** button using `SurvivalController.rescue` (50% fee). The game already has the punishment; it just needs a door.
- Pause oxygen while a station window is open and the ship is docked or in trade range.

### 4. The new threat status reads yellow nearly all the time [V]

> **Resolved in phases 1 and 2: the LIKELY window is narrower, each system keeps its own wait, the heat warning, and F9 is gone.** Built; not yet confirmed in a playtest.

**Evidence:**
- `SystemAlert.LIKELY_SECONDS = 600`, so HOSTILE ACTIVITY LIKELY shows whenever the next event is under 10 minutes away.
- After a fight the next event is 3–10 minutes away (`encounterLeastMinutes [3,3,2.5,2,2]`, `encounterMinutes [10,9,8,7,6]`, `ThreatDirector.interval`). So after first contact, every system except Sol (`systemWaits SOL {20,60}`) is permanently LIKELY.
- Arriving in a core system sets the next event to `now + 120 s` (`ThreatDirector.java:103`), which also turns it yellow at once.
- With heat now hidden, this is the only danger signal, and it never changes.

**Related problems:**
- **F9 starts a full raid in a normal build** (`CombatKeys.java:42`), with no cheat gate and no difficulty check.
- **Sol's "hard floor" of 20 minutes is skipped by jumping in.** `nextEncounterAt` is one global timer.
- **Heat no longer affects how often events come.** `interval()` ignores it, though `combat-plan.md:56` and the `SystemHeat` javadoc say otherwise. Mining harder only changes squad size, and the player can't see heat any more.

**Fix:**
- Make LIKELY mean "announced, or within `0.5 × leastMinutes`".
- Move F9 behind `cheatMode`.
- Track the last event time per system.
- Either bring back the heat divisor or fix the docs. Add a LEDGER line when heat crosses a threshold ("our mining is drawing attention").

### 5. The frontier has no economic pull: purity is cosmetic [V]

> **Resolved in phase 6: purity sets mining speed, and rare ores are mostly on the frontier.** Built; not yet confirmed in a playtest.

**Evidence:**
- Core deposits have purity 12–26 and frontier deposits 65–95 (`MineralRegistry.generateSeeded`, `forPlanet basePurity 14 : 68`).
- `purityPercent` is read only by the HUD (`HudOverlay.java:488`) and by saves. Refining (`RefineryController.depositRefinedElements`) and selling (`MarketDemand`) ignore it.
- Asteroid ore pools depend on asteroid type, not on core or frontier.

**Effect:** the bible's core premise, "core = safe, poor ore; frontier = rich, dangerous" (`GalaxyMap` javadoc), is not in the game. Apart from story missions, there is no reason to risk a tier 3+ system for ore, so all the combat tuning out there has nothing to pull players into it.

**Fix:** scale refinery yield by purity. For example, `full = floor(10 × efficiency × (0.5 + purity/100))`: core about 0.65× and frontier about 1.3×. This is about five lines in `RefineryGraph.getYield` plus carrying purity on the ore unit. Or, more cheaply, put rare ores (Sperrylite, Electrum, Monazite) only in frontier pools.

### 6. Rank 4 is a wall in front of Act 3, and nothing explains it [V]

> **Resolved in phase 10: SECOND LANDING, Holdout standing holds while a settlement stands, and the rank card says what is missing.** Built; not yet confirmed in a playtest.

**Evidence:**
- STORY rank 4 needs `settlements: 1` plus `SITE_PREPARATION` (`company.yaml:258`).
- A settlement needs all of: rank 3, a surveyed marginal or habitable frontier world, an outpost on it, no raider outpost in the system, 50k CR, 20 hull plates, 10 Holdout Preserves, and **Holdouts FRIENDLY (20+)** (`SettlementSites.java:29-35`).
- Standing drifts toward 0 at **6 an hour** (`story.yaml:1119 driftPerHour`). The big early Holdout gain is +10 from THE LONG TABLE, which is gone in about 100 minutes.
- No mission or tip teaches surveying, outposts or settlements. The rank card shows only "SETTLEMENTS 0 / 1".
- The bible says rank 4 is "colony **or** settlement alliance".

**Fix:**
- Add a Sorensen Act 2 mission ("SECOND LANDING": survey, outpost, settle). This is also the natural first planet mission (see Planets).
- Stop drift above FRIENDLY while the company holds a settlement, or halve drift for positive standings.
- Show "NEEDS: FRIENDLY WITH THE HOLDOUTS" on the rank card.

### 7. Traps, dead items and a useless structure [V]

> **Resolved in phases 2, 4 and 9: the traps and dead items are fixed, rank 1 contracts are doable, and the base station is a hub.** Built; not yet confirmed in a playtest.

- **The atmospheric recycler is a trap that LEDGER recommends.**
  - Price: 50,000 CR (`market`). LEDGER pitches it at 50k (`tips.yaml:18-22`).
  - It saves 0.5 O a minute × 12 CR = 360 CR an hour, so it pays for itself in **139 hours**.
  - At 50k it also delays the second drone by about an hour and a half for a raw seller.
  - **Fix:** price it at about 4k, or retarget the tip.
- **The player base station is strictly worse than a storage depot.**
  - It has the same 500,000 kg store (`PlayerStructure.java:26`) and only an INVENTORY button (`StructureCard.java:42`).
  - It has no refinery (`UiController.java:502` opens one only for NPC stations), and it is not a tow point.
  - It costs more parts (life support, computer cores, conduits) and has a higher heat floor (10 against 5).
  - Its description, "HUB WITH HANGAR & DOCKING", promises things it doesn't do.
  - **Fix:** give it a fee-free refinery with more nodes, oxygen and hydrogen sales, and make it a tow and rescue point.
- **SUB_ARMORED_WINDOW** is used by no recipe or structure. Its blueprint costs 380,000 CR, and it sells for 370.
- **MOD_SHIELD_GEN_MK2** (380 shield, 11 regen) is *weaker* than the shop's Aegis (550 shield, 14 regen, 5,800 CR), yet it is a 700k blueprint or a tier 4–5 drop.
- **(PLACEHOLDER) text is visible to players.** Six weapon mods have summaries ending "(PLACEHOLDER)" (`items.yaml`). These show in the fitting screen and item card (`FittingOverlay.java:123`, `ItemInfoCard.java:85`).
- **Rank 1 contracts the player can't do.** `fed_delivery_small` picks 4 of its 6 items from sub-components. `fed_construction_small` asks for a structure. Early boards are mostly unusable.

### 8. Story bugs that dead-end or drop content [V]

> **Resolved in phase 3: the Act 4 dead end, rank 6, once lines and offer timers.** Built; not yet confirmed in a playtest.

- **Choosing the ending before THE CODES is done kills Act 4.** `Directive.isOpen` checks only that FOUNDRY is won (`Directive.java:82`). Once an ending is chosen, `hail()` returns "SETTLED" and never raises `DIRECTIVE_OPENED`. THE_CODES' last step waits for that event (`missions.yaml:580`), so it never completes. Its dependants never come: CASE_FOR_THE_DARK, CASE_FOR_THE_CHOIR and LOT_7, which is LEDGER's self-reveal. While THE_CODES sits on the panel, it also blocks the post-game missions. **Fix:** make `isOpen` also require THE_CODES done in STORY.
- **Rank 6, SOVEREIGN CHARTER, can't be reached.** It has no needs (`company.yaml:260`), and nothing grants it. After the ending the rank card says "NOT OPEN YET" forever. **Fix:** call `ranking.reach(s, 6)` in `Directive.choose()`.
- **"Once" lines are lost when the comms queue is full.** `Comms.react` marks a line as said before `queue()` can drop it (cap `comms.waiting: 3`). Dropped lines never reach the comms log. Busy fights fill the queue easily. Lines at risk include Rattle's Halcyon hook, RELAY_FOUND, CHOIR_LEVIATHAN_RISEN, archive chain payoffs and speaker intros. **Fix:** mark a line as said only when it is queued, or let once lines use `insist`.
- **Event-triggered offers start listening late.** `Mission.isDue` starts its `waiting` timer only when it is first checked, and only one mission is checked at a time. The timer resets on load. So THE_FIRST_INVOICE ignores tribute demands raised during earlier missions, and LOT_7's 120-minute timer starts late. The QA checklist already noticed this: "it came very late".

### 9. The central mystery is optional; set-ups with no payoff [V]

> **Resolved in phases 3 and 10: THE_CODES needs THE SEVERANCE FILE, the bible was trimmed, and the game ends with a card.** Built; not yet confirmed in a playtest.

- **The central mystery can be skipped.** The shortest route to two endings skips THE_SONG and THE_SEVERANCE_FILE. A player can choose the fate of the Choir without ever having heard it or learned the truth about the Severance. **Fix:** make THE_SEVERANCE_FILE a requirement of THE_CODES.
- **Orbis Mutual goes nowhere.** It has a faction, a station, a hull and an escort fee, but no missions, speaker or contracts, and no reputation rule moves its standing except +1 for a saved convoy. The bible's Act 1 loan was deferred three times. **Fix:** cut it from the bible, or build the loan as a small Act 1 mission.
- **Other bible promises with nothing behind them:**
  - a Syndicate "enforcers" outcome;
  - Kessler-Vance "acquired at the end";
  - Driftborn scouts joining campaigns;
  - rank 4 treaties and rank 5 fleet command;
  - the AEGIR Free Port and the Proxima black market.
- **Contradictions:**
  - AEGIR is a station in the bible but a planet in `bodies.yaml`.
  - THE_COMPACT's offer says "Holdout families under your charter", but it doesn't need a settlement.
  - The Take Command epilogue says the Holdouts stop answering, yet Sorensen offers THE HOLDOUT QUESTION 80 minutes later.
  - Bible §8 says "the story never blocks the sandbox", but rank 3 needs THE_CHARTER in STORY.
- **There is no "you've finished" moment.** After THE ELDEST there are no missions and no end card, and the rank card shows "NOT OPEN YET".

### 10. Too many clicks for the core loops [V]

> **Resolved in phases 2 and 8: trade from the hold, send miners to work, keep the target, Esc and the controls screen.** Built; not yet confirmed in a playtest.

- **Selling:** the sell screen lists only the station hangar (`MarketSellOverlay.java:19`). The loop is: select station → GO TO → wait → INVENTORY → drag ore → select station again → SELL → SELL ALL. That is 7 or more actions, every trip.
- **Buying:** purchases land in the hangar and must be dragged into the hold. This is how the induction teaches buying oxygen (`AIR_ABOARD`).
- **Deploying a drone:** I → click drone → DEPLOY → close → select the asteroid again → ASSIGN. A cargo click replaces the selected world target on the shared card (`induction.yaml:148, 213-216`).
- **Esc** closes only some windows and opens the pause menu over cargo, fitting, build, fleet, market and hangar windows. ControlsMenu says "ESC: MENU, OR CLOSE A WINDOW".
- **The controls screen leaves out** H (contracts), U (archive) and V (scan). The tribute banner never says how to pay (P).
- **Fix:**
  - Add SELL FROM HOLD rows and a "deliver to hold" toggle on BUY.
  - Have DEPLOY auto-assign the drone to the selected or nearest asteroid.
  - Keep a pinned world target separate from the cargo item card.
  - Have Esc close the topmost window first.

### 11. Failure costs scale with wealth and hit hardest when the player is poorest [V]

> **Resolved in phase 7: fees are capped early on, and a tow is always on offer.** Built; not yet confirmed in a playtest.

- **Disabled ship:** the tow takes 25% of credits, hull comes back at 25%, and repair is 5 CR per hull point. That is about 1,875 CR to mend a 500-hull ship. For a player saving toward 128k, losing 25% at 100k erases about 40 minutes of raw mining.
- **Stranded:** rescue takes 50% of credits *and* all ore, element and sub-component cargo.
- **Planned softer or richer failure paths, not built:** NPC station guns as a safe harbour, wreck looting, and losing a mod (`combat-plan.md §7`).
- **Fix:** put a floor on the percentages. For example, `max(5,000, 10%)` for a tow before rank 2.

---

## Planets: gaps to know before the planet work

**What exists [V]:**
- surveys (hold V; 400 CR, or 2,500 for a habitable world);
- 19 named bodies with deposits;
- surface mines (6 a minute, store 1,200) and gas harvesters (4 a minute, store 800);
- settlements and colonies (`settlements.yaml`);
- 3–4 surface discovery sites.

**What's missing:**
1. **No mission teaches or uses planets**, even though rank 4 requires a settlement (problem 6). This is the obvious first planet mission.
2. **Purity does nothing** (problem 5). Planet deposits are listed with purity, so planets inherit the same "why go there?" gap.
3. **Body ores are hard-coded** in `MineralRegistry.forPlanet` (Earth, Mercury, Venus, Mars by name). The `items.yaml` comment says so. They should move to `bodies.yaml` before planet content grows.
4. **Outposts fill up and stop** ("STORE FULL", `Outposts.java:158`). Logistics drones don't serve them off-screen, and haulers don't supply settlements (roadmap 7.11). Settlement upkeep (hull plates, volatile ices) is a manual chore, and missing it costs mood and Holdout standing.
5. **There is nothing to do *at* a planet:**
   - no landing;
   - no planet markets;
   - no refuelling: no gas skimming to hydrogen, even though GAS_HARVEST yields H;
   - surface sites unlock no Archive entries, against bible §9.3;
   - no "well readings" from surveys, against bible §9.5;
   - Tau Ceti E, the bible's "first planet interactions", can't be settled.
6. **The player station** (problem 7) is the natural "home planet orbit" hub and currently does nothing.

---

## Built vs only planned

| Doc | Built | Not built |
|---|---|---|
| `combat-plan.md` | Phases 1–8: hostiles, threat director, combat drones, batteries, shields, distress calls, outposts, tribute | Tactical pause; mod loss and wreck looting (§7.1); NPC station guns (§7.6); away combat drones fighting off-screen fights; heat divisor on timing (dropped); ammunition is wired but `enabled: false`; all §13 questions open |
| `roadmap-background-simulation.md` | Away mining, building and repair (phases 1–3) and the fleet window | Logistics drones off-screen (they pause); away drones working wrecks, wells or sites |
| `logistics-drone-plan.md` | Marked implemented | Supply sites only in the current system (`SupplySites.java:22`) |
| `roadmap-crafting-fitting-stations.md` | Sub-component chain; 7 Mk II mods | Mk II/III drones, Mk III items, `EquipmentFitting`/`FitTarget`, `SHIP_FABRICATOR`, `DEPLOY_*` items, assembler tier gating, station fitting slots |
| `roadmap-hostile-ai.md` | FSM, utility and squad brains, steering, factions; Void escape counting | `PlayerCombatProfile`, UCB1 tactic learning, counter-doctrine; adaptation feedback weakened (921cc1d removed "VOID ADAPTING") |
| `ledger-tips-plan.md` | 7 starred tips, oxygen, hydrogen and hostile alerts, idle-drone alert | ~30 unstarred tips (refining, factory idle, warp, galaxy map, tribute…), xenon and hull alerts, spoken-alerts setting |
| `lore-features-roadmap.md` | Phases 1–9, story passes 1–4, 28 voiced missions, three endings, post-game, Eldest | Orbis loan, Kessler-Vance ships, rank 6, treaties, Syndicate enforcer outcome, station keepers, objective panel showing Rewrite's conditions, saved offer timers, Sorensen speaking on the first settlement, planet landing |
| `lore-qa-checklist.md` | — | **0 of ~45 items ticked** |

---

## Quick wins (each under an hour, mostly config)

1. Offer THE_PAPERWORK after the induction instead of after the first structure (`missions.yaml:42-45`).
2. Set `maxRefineries: 3` and add a LEDGER line at the first raw sale explaining what refined value is worth.
3. Change the recycler to about 4,000 CR, or retarget its tip (`items.yaml` market, `tips.yaml:18`).
4. Remove "(PLACEHOLDER)" from the six mod summaries (`items.yaml`).
5. Put F9 raid behind `cheatMode` (`CombatKeys.java:42`).
6. Shorten `SystemAlert.LIKELY_SECONDS` to `0.5 × leastMinutes` of the system's tier.
7. Confirm galaxy-map jumps into tier 3 and up.
8. Make `Directive.isOpen` require THE_CODES; grant rank 6 in `Directive.choose()`.
9. Mark comms "once" lines as said only when they are actually queued.
10. Make Mk II shield beat the Aegis (for example 650 shield, 16 regen), and use Armored Window in the player station's recipe or remove it.
11. Add H, U and V to the controls screen, and "[P] PAY" to the tribute banner.
12. Make Esc close the topmost window first.
13. Show "NEEDS: FRIENDLY WITH THE HOLDOUTS" on the rank card.

---

## Open questions

1. **Is the 1.2M blueprint wall meant to be the first-structure gate?** If it is, the story can't hang off it. If it isn't, which lever do you want: cheaper blueprints, buyable sub-components, or a blueprint reward?
2. **Should refining stay the dominant income?** If yes, teach it and cap the nodes. If no, raise the raw ore prices.
3. **Should purity matter?** It is the cheapest way to give the frontier a purpose before planets arrive.
4. **Should running out of oxygen be permanent?** And do you want a voluntary tow?
5. **What should HOSTILE ACTIVITY LIKELY actually mean** to the player: "an event is scheduled soon" or "something is announced"?
6. **Is rank 4 meant to need a settlement *and* FRIENDLY Holdouts before any campaign?** That one rule sets the pacing from Act 2 to Act 3.
7. **Should THE SEVERANCE FILE or THE SONG be required before the ending?**
8. **Orbis Mutual: cut it from the bible, or build the loan?**
9. **Is the player station meant to become a hub** (refinery, fuel, tow point), or should it be cut?

### Method and limits
- Income figures assume one drone, about 10 s round trips and a typical Sol ore mix. Real distances vary, so treat the hours as ±50%.
- The game was not launched, and no tests were run.
- Combat damage numbers are worked out from the config, not measured.
