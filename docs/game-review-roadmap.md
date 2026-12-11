# Roadmap: fixing the game review findings

This roadmap answers [game-review.md](game-review.md). It covers every finding there, and every document in the repo:
- each phase lists the findings it fixes and the documents it must update;
- phase 0 fixes the documents that are already wrong today;
- the tables at the end map every finding, and every document, to a phase.

Every phase:
- branches from `dev`, except phase 1, which finishes the open `feature/threat-status` branch;
- is small enough to QA in one sitting;
- passes the CodeScene 9.0+ gate on every Java class it touches;
- **updates the documents named in its "Docs" list in the same branch.** A phase is not done while a doc still describes the old behaviour.

New tests are run on their own, never the whole suite.

---

## Decisions

**Decided by you (2026-12-09):**

| Question | Decision |
|---|---|
| How does a new player reach the first structure? | **Buyable parts.** Core stations sell the four depot sub-components at about 1.5–2× their sell price. THE_PAPERWORK moves to after the induction. Blueprints become an optimisation. |
| What is refining? | **Cap and teach.** NPC stations get 2–3 refinery nodes, player stations more. LEDGER and the market UI explain refined value. |
| What does purity do? | **Hybrid.** Purity scales yield. Rare ores are found mostly on the frontier, and still occur in the core, but much more rarely. |
| How punishing is failure? | **Soften, keep the stakes.** Confirm jumps into tier 3+, add CALL FOR TOW, pause oxygen in station windows. Oxygen death stays, but becomes hard to reach. |

**Assumed defaults.** Each is marked ⚑ where it is used. Overturn any of them and only that phase changes.

| # | Question | Default |
|---|---|---|
| A1 | What does HOSTILE ACTIVITY LIKELY mean? | Something is **announced**, or the next event is within half the tier's shortest wait. |
| A2 | Should heat change how often events come? | **No.** Fix the docs and javadoc to match the code, and add a LEDGER line when heat is high. |
| A3 | Rank 4 | Keep "settlement + SITE_PREPARATION". Teach it with a mission, and stop the Holdout standing from drifting down while the company holds a settlement. |
| A4 | Is the central mystery required? | Yes. THE_SEVERANCE_FILE must be done before THE_CODES. THE_SONG stays optional. |
| A5 | Orbis Mutual | **Trim the bible**: no loan. Orbis stays a bank, an insurer and an escort hire. |
| A6 | The player station | Make it the **home hub**: a fee-free refinery, fuel and air for sale, and a tow point. |
| A7 | Bible promises with nothing built (Syndicate enforcers, Kessler-Vance acquisition, Driftborn scouts, treaties, fleet command, AEGIR Free Port, Proxima black market) | **Trim the bible** to what the game does. Building them would be scope creep. |

---

## Phase overview

| Phase | Name | Branch | Size | Depends on | Fixes |
|---|---|---|---|---|---|
| 0 | Documentation baseline | `docs/baseline` | M | — | docs already wrong today |
| 1 | Threat status follow-ups | `feature/threat-status` (open) | S | — | 4 |
| 2 | Quick fixes | `fix/review-quick-wins` | S | — | 7 (part), 10 (part) |
| 3 | Story bugs and contradictions | `fix/story-dead-ends` | M | — | 8, 9 (part) |
| 4 | Opening and first structure | `feature/opening-economy` | M | — | 1, 7 (contracts) |
| 5 | Refining, capped and taught | `feature/refining-taught` | S–M | 4 | 2 |
| 6 | Purity and rare ores | `feature/ore-purity` | M | 5 | 5, planets (2, 3) |
| 7 | Safety and failure | `feature/safety-net` | M | — | 3, 11 |
| 8 | Fewer clicks | `feature/fewer-clicks` | M | — | 10 |
| 9 | The player station as a hub | `feature/home-station` | M | 5, 7 | 7 (station) |
| 10 | Act 2 to Act 3 pacing and planets | `feature/second-landing` | L | 3, 6 | 6, 9, planets (1, 4, 5) |
| 11 | Economy retune and QA | `dev` | S | 4–6, 9 | timeline check, QA checklist |

Phases 0, 1, 2, 3, 4, 7 and 8 do not depend on each other and can run in parallel. Two pairs must not run at the same time:
- phases 2 and 8 both touch `UiController`;
- phases 0 and 3 both edit `universe-bible.md` and `lore-features-roadmap.md`. Do phase 0 first, or have phase 3 skip its doc edits until phase 0 has merged.

---

## Phase 0: Documentation baseline

> **Status: done, committed in 4d0f869 (2026-12-09).** All 16 items below are fixed. `python3 tools/check_voice_script.py` passes: config, both voice-script files and the audio all have the same 713 lines.
>
> Found while doing it, for follow-up:
> - `vo_ledger_relay_found_01` and `vo_ledger_chosen_shut_down_01`: config and the script say "two hundred years", but the recorded audio may still say "four hundred". **Listen to both, and re-record them if needed.**
> - The "Plays when" and "Direction" notes for the 85 new Act 4 lines (voice script section 4.26) were written from the triggers, not from a recording session. They are worth a skim.
> - Some older csv rows describe "plays when" differently from the md. They were left as they were.
> - `config-export-plan.md` #4 (`AsteroidField`, now in `render/`) was not re-checked.

*Fixes the documents that are already wrong today, apart from any code change. Later phases then update documents that start out accurate.*

Findings come from a sweep of every doc against `921cc1d`. The line numbers below are from that commit.

### Release blocker

1. **AI voice is not disclosed.**
   - The game ships 713 AI-voiced MP3s, made with ElevenLabs (`voice-script.md:16,31`).
   - `legal/AI-CONTENT.txt` mentions only music and visuals.
   - Add voices to `AI-CONTENT.txt`, to the Steam disclosure text (`release-legal-checklist.md:28-30`) and to its EU AI Act section (:48).
   - Add an item: "replace or keep the placeholder sound effects" (`tools/make_placeholder_sounds.py`; these are script-made, not AI, so they need no disclosure).
   - Re-date the check, which says 2026-12-01.

### Badly stale

2. **`GDD.md`.**
   - Mark it as the original vision and link to `docs/` for what is built.
   - Fix the facts:
     - 25 ores, not 22;
     - saves are protobuf `.pb` files, not JSON;
     - the jump drive uses xenon, not He-3;
     - wormholes don't exist;
     - player-built gates do exist;
     - tick the roadmap items that are built: navigation, mining and refining, stations, factions.
   - Flag the purity claim (:17, "determines refining yield", marked done at :33) as **not true until phase 6**.
3. **`docs/package-structure.md`.**
   - `configitems.yaml` → `items.yaml`, and list the other config files.
   - Add the 9 missing packages: `story`, `company`, `directive`, `discovery`, `choir`, `wells`, `ui.story`, `ui.company`, `ui.discovery`.
   - Add the undocumented classes in the listed packages.
   - Remove `PatrolShip` and `PatrolContractButton`, which no longer exist.
   - Describe combat.threat with `SystemAlert` instead of heat.
4. **`docs/config-export-plan.md`.**
   - Update the "Done" counts: 25 ores, 5 drones, 6 abilities, 5 models, and the goods that now exist.
   - Add every config block and file that is missing from its table.
   - Mark #7 (starting credits) done and #10 partly done.
   - Note that #8 (hangar size) is now hard-coded in 4 places.
5. **`docs/voice-script.md` and `docs/voice-script.csv`.**
   - Add the 85 ids that are missing from the md and the 173 missing from the csv. Config has 713; most are in `missions.yaml`, then `story.yaml` and `directive.yaml`.
   - Bring the csv up to the md (sections 4.20–4.25).
   - Fix the title "(Phases 1 and 2)" and the reference to `comms.yaml`, which doesn't exist.
   - Add a small check, a unit test or script, that every `vo_*` id in config appears in both files, so they can't drift again.
6. **`docs/roadmap-crafting-fitting-stations.md`.**
   - Add a status line.
     - Built, under other names: blueprints, sub-components, Mk II weapons and shields, `StructureType`, `FactoryGraph`.
     - Not built: Mk III, tiered drones, `EquipmentFitting`, `SHIP_FABRICATOR`, `maxAssemblers`, `DEPLOY_*` items.
7. **`docs/roadmap-hostile-ai.md`.**
   - Add an as-built status line:
     - `factions.yaml` → `items.yaml hostiles.factions`;
     - the class names that were built (`ThreatDirector`, `HostileBrain`, `Hostile`, `HostileSteering`, `HostileTactics`, `HostileGuns`);
     - section 4 adaptation exists only as Void escape counting.

### Minor drift

8. **`docs/combat-plan.md`.**
   - Fix the heat-divides-interval text (:56, :455, :512) and the tier interval table to match `encounterMinutes [10,9,8,7,6]`.
   - Remove the heat line and heat bar (:60, :601–604, :895) and VOID ADAPTING (:130).
   - Extend the status line to 4b769fa (combat drones through jumps) and 921cc1d (threat status).
9. **`docs/combat-qa-checklist.md`.**
   - Replace the heat checks (:103–109, :124, :214) with checks of the CALM / LIKELY / UNDER ATTACK status.
   - Remove the "ADAPTING" text (:228, :233).
   - Fix ":279, every 14 minutes" to 3–10 minutes.
   - Add a check for Sol's 20–60 minute wait.
10. **`docs/roadmap-background-simulation.md`.**
    - Mark sections 1–4 as the original design (`CraftingQueue`, drone tiers and `state_timer` were not built that way).
    - Record 4b769fa (`DroneJump`) under "As built".
11. **`docs/logistics-drone-plan.md`.**
    - "Uncommitted" → committed (2f52893, 6534ed0).
    - ":12, pause until the background simulator exists" → the simulator exists, and logistics drones still pause off-screen.
12. **`docs/dev-console.md`.** Document F9, until phase 2 moves it behind `cheatMode`.
13. **`docs/ledger-tips-plan.md`.** Change `story.Induction` to `story.Tours` (:7).
14. **`docs/lore-qa-checklist.md`.** Add `startTour` and `tip` to the speed-ups (:26).
15. **`AGENTS.md` and `.agent/rules/codescene.md`.**
    - Make them say the same thing; one has a "don't touch shaders" rule the other lacks.
    - Optionally add the branch rule and the new-tests-only rule.
16. **`docs/universe-bible.md`.** Purity text (:102, :440: "this matches ore purity … today") is **not true until phase 6**. Add a note now; phase 6 removes it.

**Done when:**
- Every doc has a status line saying what is built.
- The voice-id check passes.
- The AI notice covers voices.

---

## Phase 1: Threat status follow-ups

*Finish this on the open branch before it merges, so the new feature does not ship as permanently yellow.*

> **Status:** built on `feature/threat-status`, committed in ebb709a and merged into dev. The heat warning is a status line, not a voiced comms line, so it needs no new recording and the voice script is unchanged; a voiced LEDGER line can follow if wanted. New tests: `LikelyWindowTest`, `SystemVisitsTest`, `HeatWarningTest`, `AdaptingNewsTest`, `SystemVisitSavesTest`.

1. **`SystemAlert`:** LIKELY means announced (raid warning, tribute, ambush, hostiles present) or `secondsToNextEvent ≤ 0.5 × leastMinutes(tier) × 60` ⚑A1.
   - Today the window is 600 s, and every tier's longest wait is 10 minutes or less, so it is always yellow.
2. **Per-system floor.** Record the last event time per system. `arrive()` uses `max(now + 120 s, lastEventHere + leastMinutes)`, so Sol's 20-minute floor holds even after a jump in.
3. **Heat docs ⚑A2.** Correct `combat-plan.md:56` and the `SystemHeat` javadoc: heat sets squad size, not how often events come. Add one LEDGER line, said once per system per hour, when heat passes about 60: "Our mining is drawing attention."
4. **Void adaptation feedback.** Commit 921cc1d removed "VOID ADAPTING". Bring it back as a short status line when the Void adds an interceptor.

**Docs:**
- `combat-plan.md`: define LIKELY; describe the per-system floor.
- `combat-qa-checklist.md`: add checks for the LIKELY window, Sol's floor after a jump, and the heat line.
- `roadmap-hostile-ai.md`: §4.3, the adaptation status line is back.
- `voice-script.md` and `.csv`: the new LEDGER heat line.

**Done when:**
- Each tier shows CALM between events for a believable share of the time.
- A test covers Sol's floor after a jump.

---

## Phase 2: Quick fixes

Config and small code changes, one branch, no design work.

> **Status:** built on `feature/quick-fixes`, committed in 04a22b4 and merged into dev. F9 is gone; the raid is the console's `raid` cheat. Esc now closes the pause menu first when it is open, then one window a time (`ui.EscapeKey`). The recycler tip's text says "four thousand credits", but `vo_ledger_tip_recycler_01` still needs re-recording. New tests: `RaidCommandTest`, `EscapeClosesWindowsTest`, `QuickFixValuesTest`, `ThreatHintsTest`, `ControlsListTest`.

| Fix | Where |
|---|---|
| Put the F9 raid behind `cheatMode` | `CombatKeys.java:42` |
| Remove "(PLACEHOLDER)" from six mod summaries | `items.yaml` mods |
| Atmospheric recycler: 50,000 → **4,000 CR**, and move its tip to 4k | `items.yaml` market, `tips.yaml:18` |
| Mk II shield above the Aegis: 650 shield, 16 regen | `items.yaml` `SHIELD_GEN_MK2` |
| Armored Window: add 16 to the PLAYER_STATION recipe (phase 9 makes the station worth building) | `StructureType.java:15` |
| Esc closes the topmost window before it opens the menu | `UiController.handleEscape` (`:713`) |
| Controls screen: add H (contracts), U (archive), V (scan or survey) | `ControlsMenu` |
| Tribute banner: "[P] PAY · IGNORE = RAID" | `TributeDemand.java:26` |
| First-contact status: add "T LOCK · G FIRE" | `ThreatDirector.java:239` |
| Remove the dead `ThreatDirector.outlook()`, which only tests call | `ThreatDirector` |

**Docs:**
- `dev-console.md`: a raid command replaces F9.
- `combat-plan.md:19` and `combat-qa-checklist.md:23`: F9 is now a console command.
- `ledger-tips-plan.md`: the recycler tip at 4,000.
- `voice-script.md` and `.csv`: re-record `vo_ledger_tip_recycler_01`, which says "fifty thousand credits".
- `roadmap-crafting-fitting-stations.md` and `lore-features-roadmap.md`: the new Mk II shield values.
- `GDD.md`: controls (Esc, H, U, V).

**Done when:** each change has a unit test where one makes sense, and a manual check covers the UI ones.

---

## Phase 3: Story bugs and contradictions

> **Status:** built on `feature/story-fixes`, committed in f69e08c and merged into dev. Item 1 differs from the plan below: `isOpen` cannot need THE_CODES, since THE_CODES' last step is to hail the relay and read the directive, which only opens once `isOpen` is true. Hailing still opens the window; an ending can be chosen only once THE_CODES is done (`Directive.press`). Rank 6 comes with the ending; an older save with an ending chosen settles THE_CODES, the cases and LOT_7, and reaches rank 6, on load (`Directive.settleLoaded`). Once lines are always queued; offer timers start at the earlier mission's MISSION_DONE and are saved (`MissionState.waiting_since`); THE_FIRST_INVOICE uses a new `EVER_RAISED` goal. The Take Command epilogue is a text card, so it needed no recording; the THE_COMPACT offer needs re-recording (`voice-script.md` 4.27). New tests: `SettledEndingTest`, `CommsOnceLinesTest`, `OfferTimersTest`, `TopRankTextTest`.

1. **Dead end in Act 4.** `Directive.isOpen` also requires `missions.isDone("THE_CODES")` in STORY (`Directive.java:82`).
   - Saves where the ending is already chosen: settle THE_CODES, the two CASE missions and LOT_7 as skipped on load, so they stop blocking the post-game missions.
2. **Rank 6.** `Directive.choose()` calls `s.company.ranking.reach(s, 6)`. Update `RankText`.
3. **Lost "once" lines.**
   - `Comms.react` and `say()` mark a line as said only once `queue()` accepts it.
   - Once-only pools use `insist`, or drop the oldest ambient line instead.
4. **Late offer timers.**
   - A mission's `waiting` starts when its `after` mission's MISSION_DONE fires, and is saved (new proto field).
   - THE_FIRST_INVOICE checks a lasting "has the Syndicate ever demanded tribute" flag instead of an event it may miss.
5. **Text and docs:**
   - THE_COMPACT: reword the offer and objective so they read true with or without a settlement.
   - The Take Command epilogue and THE HOLDOUT QUESTION: change the epilogue to "the Holdouts stop answering, except Sorensen".
   - AEGIR is a planet. Fix bible §5.2.
   - Bible §8, "the story never blocks the sandbox": rewrite it as "the story gates ranks, not features".
   - Trim the bible: Orbis loan ⚑A5, and the unbuilt promises ⚑A7.
   - Rename the settlement name "LANTERN" in `settlements.yaml`.
   - Remove the stale placeholder header in `archive.yaml`.
   - QA checklist: correct the trigger line for combat training.

**Docs:**
- `universe-bible.md`: §4.1 rank 6; §5.2 AEGIR; §6.4 Orbis; the trims to §6.1, §6.7, §9.6 and the rank 4 and rank 5 perks; the §8 rule.
- `lore-features-roadmap.md`: mark S4.18's known gaps that are now fixed; mark the Orbis loan and the trimmed promises as cut, not deferred.
- `lore-qa-checklist.md`: add checks for the Directive after THE CODES, rank 6 at the ending, and offer timers surviving a load.
- `voice-script.md` and `.csv`: the reworded THE_COMPACT and Take Command epilogue lines (re-record or mark them as text only).

**Done when:**
- There are tests for 1–4.
- An old save with the ending already chosen loads and offers CLAIMS (or that ending's equivalent).

---

## Phase 4: Opening and first structure

*The biggest change to how the game feels. Target: the first story mission at about 25 minutes, the first structure at about 1–1.5 hours.*

> **Status:** built on `feature/first-structure`, committed in 0e0ce4d and merged into dev. THE_PAPERWORK's steps were already gate, Bureau, contract, finish, so only its trigger changed. `TOUR_OVER` now counts a tour whose homework is still open as over, as the tours themselves do (`Induction.isOver`); without that, THE_PAPERWORK would still have waited for the first structure, the induction's homework. The four depot parts are sold at 170, 540, 210 and 200 CR. No voice line changed: the induction homework and the fabrication pitch are panel text, and BUY_BP's "250,000" is still the blueprint's price. Contracts needed no change. New tests: `OpeningOrderTest`, `FirstStructurePartsTest`. The timeline check is at the end of this doc.

1. **Story start.** THE_PAPERWORK `offerWhen`: induction done or skipped (a new goal, or `MINUTES_PASSED: 15`). Its steps then become:
   - gate to Centauri;
   - meet the Bureau;
   - accept a contract;
   - finish it.

   Rank 2 still needs 1 contract plus 1 structure, so Okafor's mission now *leads into* the first structure instead of waiting for it.
2. **Buyable parts.** Core stations sell the four depot sub-components. Add `buy` to each in the `items.yaml` market, at about 1.8× the sell price:

   | Part | Sell | Buy | Depot needs | Cost |
   |---|---|---|---|---|
   | Structural beam | 95 | 170 | 60 | 10,200 |
   | Hull plate | 300 | 540 | 60 | 32,400 |
   | Deck plating | 115 | 210 | 40 | 8,400 |
   | Wire harness | 110 | 200 | 20 | 4,000 |
   | **Depot total** | | | | **≈ 55,000** |

   With the 128k builder drone, the first structure costs about 183k. A player who refines (phase 5) can reach that in about 1 hour.

   Keep every other sub-component unbuyable, so the factory and blueprints are still how you reach better structures.
3. **Tours.**
   - Induction homework: "BUY THE PARTS AND A BUILDER DRONE, THEN BUILD A STORAGE DEPOT (B)".
   - The fabrication tour is now offered at the first structure, or at 250k CR with the yard found. Its pitch becomes "make parts yourself, for less".
4. **Contracts.** Rank 1 `fed_delivery_small` picks only buyable or refinable items (beam, hull plate, wire, deck, Fe, Cu). That is now true after step 2, so check only that `fed_construction_small` asks for a STORAGE_DEPOT.
5. **Timeline check.** Rerun the review's milestone table with the new numbers, and record it at the end of this doc.

**Docs:**
- `lore-features-roadmap.md` and `universe-bible.md` (Act 1): THE_PAPERWORK's new trigger, and the opening order.
- `lore-qa-checklist.md`: the Act 1 order.
- `roadmap-crafting-fitting-stations.md` and `GDD.md`: four sub-components are now buyable; blueprints are an optimisation.
- `voice-script.md` and `.csv`: the induction homework, the fabrication offer and BUY_BP lines (they cite 250,000 as the way in), and THE_PAPERWORK offer if its words change.
- `config-export-plan.md`: the market section.

**Done when:**
- A fresh STORY game reaches THE_PAPERWORK within 30 minutes.
- A storage depot can be built without a blueprint.

---

## Phase 5: Refining, capped and taught

> **Status:** built on `feature/refining`, committed in b9718ef (lines recorded in 2e7f13a) and merged into dev.
> - **Cap:** an NPC station runs 3 refinery nodes and a player structure 8 (`RefineryLimit`). The window shows "REFINERIES: 2 / 3" where EFFICIENCY/LOSS was, and greys out + REFINERY at the cap. Old saves keep extra nodes, but only the first 3 run.
> - **Teach:** the tip's spoken line cannot carry real numbers, so the numbers are in two places instead. After a raw sale the status line reads "SOLD 40X HEMATITE ORE FOR 1120 CR. REFINED, ABOUT 7120 CR". The Sell page shows "REFINED: ABOUT Y CR EACH" under each raw ore (`RefinedValue`, at the station's current prices, less the fee).
> - **The tip itself:** `vo_ledger_tip_refining_01` is said once, after the first raw sale (the new lasting event RAW_ORE_SOLD). It and the induction's changed REFINERY_WIRE done line were recorded on 2026-12-09.
> - **Income:** one drone feeding 3 nodes refines 9 ore a minute. That is about **96k CR/h** on hematite and **100–130k CR/h** on a mixed Sol haul, plus about 20k CR/h from the drone's surplus raw ore. Sol's refined values per ore: hematite 178, chalcopyrite 288, spodumene 293, most other common ores 270–440 (raw: 20–52).
> - **Tests:** new `RefineryLimitTest`, `RefinedValueTest`, `RefiningTipTest`.

1. **Cap.** `economy.refinery.maxRefineries: 3` for NPC stations. Add `playerMaxRefineries: 8`, which phase 9 uses.
   - `RefineryGraph.isWithinLimit` already enforces a cap. Make it per owner.
   - The UI greys out the REFINERY tool button at the cap and shows "3 / 3".
2. **Teach.**
   - **LEDGER tip** on the first raw ore sale: "We sold N hematite for X. Refined, that's about Y." Use the real numbers from `MarketDemand`.
   - **Sell list:** beside each raw ore, show "REFINED ≈ Y CR" (the element yields × the station's prices).
   - **Induction:** module 7 adds one line: "you can add up to three refineries here".
3. **Efficiency.** Hide LOSS % until there is something that raises efficiency. Raising efficiency belongs to phase 9 (a better refinery at the player station), not to new mods.

**Docs:**
- `GDD.md`: refining.
- `ledger-tips-plan.md`: the refining tip is now built (and starred).
- `voice-script.md` and `.csv`: the new tip line and the induction module 7 line.
- `config-export-plan.md`: `maxRefineries` and `playerMaxRefineries`.
- `package-structure.md`: any new classes.

**Done when:**
- One drone feeding 3 nodes earns roughly 90–110k CR an hour (record the figure).
- The tip fires exactly once.

---

## Phase 6: Purity and rare ores

> **Status:** built on `feature/ore-purity`, committed in 75c18bb and merged into dev.
> - **Yield:** the plan scaled units with a carried fraction. Scaling the time per unit gives the same rate with no new drone state: `DroneController.secondsPerUnit(s, d)` divides by the target's purity factor, weighted by share (`OrePurity`), and off-screen drones use the same call. Wrecks, strip sites and wells (targets with `takeTargetUnit`) stay at ×1. An outpost fixes its factor when placed (`PlayerStructure.yieldFactor`, saved as `yield_factor`); outposts in older saves load at ×1. Gas harvesters go by their giant's purity too.
> - **Rarity:** a rare ore drawn for a core body is kept with a chance of 1 in 5 (weight 1 against 5) and drawn again otherwise, then held to 10% of the mix, with the rest going to the body's biggest common ore. On the frontier the draw is unchanged, so frontier bodies keep the ores they had. Core bodies other than the named ones may now hold different ores in older saves; they are worked out from the seed each time and were never saved. Drones away from their system keep their saved mix. Measured over 2000 bodies, core bodies yield well under a fifth of the frontier's rare ore.
> - **Config:** everything went into a new `config/deposits.yaml` instead of `bodies.yaml`, which covers surveys and outposts. `MineralRegistry` names no body.
> - **HUD:** the target card's ore heading ends "YIELD X1.3" (the HUD's bitmap font has no × and draws letters in capitals).
> - **Economy:** core drones now mine at about 0.7×. Phase 5's income figures assumed ×1, and phase 11 rechecks them.
> - New tests: `OrePurityTest`, `RareOresTest`, `PurityMiningTest`. `OutpostsTest` was changed for the outpost rate and not run.

*This also prepares for the planet work.*

1. **Purity scales yield.** I recommend scaling at the point of **mining**, not refining:
   - Each mining tick yields `0.5 + purity / 100` units, carried over as a fraction from one tick to the next.
   - Core ore (12–26 purity) then mines at about 0.65×, and frontier ore (65–95 purity) at about 1.3×.

   Why at mining: ore stacks hold no purity, so scaling refinery yield would need purity on every unit and would break stacking and saves. Scaling at mining is about 10 lines in `DroneController.extractOreUnit`, `OffscreenMining` and `Outposts`, and it helps raw sellers and refiners alike.
2. **Rarity of ores.** Each ore pool gets weights. Rare ores (ELECTRUM, SPERRYLITE, MONAZITE, URANINITE, WOLFRAMITE) have weight 1 in the core and 5 on the frontier. Core rocks that do roll a rare ore get it at no more than 10% of the mix.
3. **Body ores in config.**
   - Move `MineralRegistry.forPlanet` and `forMoon` (Earth, Mercury, Venus, Mars by name, then by type) into `bodies.yaml` deposits.
   - Move the asteroid pools and weights into `items.yaml` ores, or into a new `ores` block in `bodies.yaml`.
   - Saved games keep their deposits.
4. **HUD.** The deposit line shows "YIELD ×1.3" beside purity, so the number means something.

**Docs:**
- `GDD.md`: the purity claim becomes true; remove the phase 0 note.
- `universe-bible.md`: :102 and :440 are now true; remove the phase 0 note.
- `config-export-plan.md`: mark #2 (ore pools and body deposits) done.
- `roadmap-background-simulation.md`: off-screen mining now applies purity.
- `package-structure.md`: `MineralRegistry`'s new role.
- `lore-features-roadmap.md`: phase 5's survey and deposit notes.

**Done when:**
- The tests show core and frontier mining rates in the expected ratio.
- Rare ores appear in the core at under 20% of the frontier rate.
- `MineralRegistry` no longer names any body.

---

## Phase 7: Safety and failure

> **Status:** built on `feature/safety-net`, committed in dc874ec and merged into dev.
> - **Jump confirmation:** the existing one-way question (`unconfirmedJumpId`) now also covers tier 3 and up (`survival.confirmJumpTier`), for clicks and number keys alike. The prompt reads "PROXIMA REACH - TIER 3 CONTESTED - JUMP? CLICK OR PRESS AGAIN" (the bitmap font has no "·"), on the status line and the map's bottom strip.
> - **CALL FOR TOW** (`TowCall`, `TowButton`): a second row on the ship card. The second click within 10 s tows for the rescue's 50%, keeps the cargo and fills the hydrogen. Refused while the system is UNDER ATTACK or the ship is already in peril. It grants no grace period.
> - **Oxygen pause** (`StationRest`): the market, the station hangar, the refinery or the factory open, within trade range (22 km) of the active station.
> - **Fees when poor** (`NewcomerFees`, `survival.newcomer`): before rank 2 the disabled tow is capped at 5,000 CR and repairs cost 2 CR a point. The disabled panel says "AT MOST 5000".
> - **Alerts:** XENON_LOW (under 2 units, no gate here; 5 min cooldown) and HULL_LOW (under 30%; 2 min cooldown), in `SupplyWatch`. The plan's xenon rule ("warp on, under 2 systems' worth") gave way to the roadmap's.
> - **Voice:** `vo_ledger_xenon_low_01` and `vo_ledger_hull_low_01` are new, and `vo_ledger_induction_map_open_01` changed ("a dangerous one asks first"). All three were recorded on 2026-12-10 (`voice-script.md` 4.27).
> - New tests: `JumpConfirmTest`, `TowCallTest`, `StationRestTest`, `NewcomerFeesTest`, `SafetyAlertsTest`. Changed and not run: `JumpControllerTest`, `WarpDriveTest`, `SurvivalOverlayTest`, `StationRepairTest` (now at rank 2), `SurvivalConfigLoaderTest`.

1. **Jump confirmation.** Any galaxy-map jump into tier 3+ asks once: "VEGA · TIER 3 CONTESTED · JUMP?". Number keys never jump without that confirmation. Tier 1–2 jumps keep one click.
2. **CALL FOR TOW.** Add a button on the ship card, available anywhere that is not in combat.
   - It uses `SurvivalController.rescue` and the 50% fee.
   - It keeps the cargo, unlike the stranded rescue. That is the reward for asking before you are stranded.
   - Confirm first.
3. **Oxygen pause.** Oxygen does not drain while a station window is open and the ship is in trade range. Hydrogen behaves the same.
4. **Fees when poor.** Before rank 2, the disabled-ship tow costs `min(25% of credits, 5,000)`, and repairs at a station cost 2 CR per hull point instead of 5.
5. **Planned alerts.** Low xenon (fewer than 2 units, and no gate in this system) and hull below 30%, from `ledger-tips-plan.md`.

**Docs:**
- `combat-plan.md` §7: tows, the fee cap before rank 2, CALL FOR TOW.
- `combat-qa-checklist.md`: the jump confirmation, the tow, the fee cap.
- `ledger-tips-plan.md`: the xenon and hull alerts are now built.
- `voice-script.md` and `.csv`: the new alert lines; the induction's map step (:295, "clicking a star jumps straight away").
- `GDD.md`: survival and controls.

**Done when:**
- There is no path from a new game to oxygen death that skips both the low-oxygen warnings and an available tow.
- There are tests for 1–4.

---

## Phase 8: Fewer clicks

> **Status:** built on `feature/fewer-clicks`, committed in 09bfd46 and merged into dev.
> - **Sell** (`SellRows`, `MarketTerminal`): the SELL terminal lists the hangar, then the hold marked "(IN HOLD)" while within 22 km. Empty text: "NOTHING TO SELL. FLY IN RANGE TO SELL FROM YOUR HOLD."
> - **Buy** (`MarketDelivery`): a "DELIVER: HOLD / HANGAR" switch on the BUY title bar, on by default (`GameState.buyToHold`, not saved). Out of range it says "HANGAR (FAR)". A full hold refuses the purchase rather than spilling into the hangar.
> - **Deploy** (`DeployOrders`, `AsteroidField.nearest`): mining drones go to the selected target if it has ore, else the nearest asteroid; the status adds ", SENT TO MINE <NAME>". Other drone types are not sent.
> - **Select:** cargo and BUY-row clicks set `GameState.itemCard`, drawn as a second card under the target card while the hold, hangar or market is open.
> - **Induction:** 39 → 34 steps. RESELECT, ASSIGN, HANGAR_STORE, STATION_AGAIN and AIR_ABOARD are cut with their 15 lines and mp3s. Four lines changed and were re-recorded on 2026-12-10: `drone_select_done`, `drone_deploy_done`, `sell_open`, `buy_air_done` (`voice-script.md` 4.27). The voice check passes with 701 ids.
> - New tests: `MarketHoldTest`, `DeployOrdersTest`, `ItemCardPinTest`, `ItemCardHudTest`. Changed and not run: `UiControllerMarketTest`, `MarketSellOverlayTest`, `HudOverlayCardTest`, `InfoPanelButtonsTest`, `UiControllerCardTest`, `InventorySortButtonTest`, `InventoryDragAndDropTest`, `InductionTest`, `InductionConfigLoaderTest`.

| Loop | Today | After |
|---|---|---|
| Sell | 7+ actions | Select station → GO TO → SELL → SELL ALL. Add **SELL FROM HOLD** rows to `MarketSellOverlay`. |
| Buy | Buy, then drag from the hangar | A "TO HOLD" toggle on BUY, on by default when the ship is in range. |
| Deploy a miner | 6 actions | DEPLOY assigns the drone to the selected asteroid, or the nearest one if none is selected. |
| Select | A cargo click replaces the world target | The world target stays pinned. The item card opens as a second card. |

**Docs:**
- `voice-script.md` and `.csv`: the induction lines that are cut or re-recorded.
- `lore-features-roadmap.md` (phase 2, the induction): the new step list.
- `GDD.md`: the trading and drone loop.
- `package-structure.md`: any new UI classes.

**Done when:** the induction script is shortened to match. Update `induction.yaml` steps HANGAR_STORE, SELL, AIR_ABOARD, RESELECT and ASSIGN, and re-record or cut the matching voice lines in `voice-script.md`.

---

## Phase 9: The player station as a hub

⚑A6.

> **Status:** built on `feature/station-hub`, committed in d2a00fb and merged into dev.
> - **Refinery** (`RefinerySite`): the finished base station's card has a gold REFINERY button where a factory has FACTORY. No fee, 8 refineries, and a new layout starts at `refinery.playerEfficiency: 0.60`, so a common element yields 6 a cycle instead of 5. The refinery window now shows "EFFICIENCY n%  LOSS n%" at every station, and "NO FEE" or the fee. The window opens on a `RefinerySite`, not on `activeStation`; with none chosen it falls back to the active station, and a jump forgets it.
> - **Supplies** (`StationSupplies`, `SupplyButtons`): a third row on the card sells packs of 10 oxygen, 5 hydrogen and 2 xenon (`economy.playerStation.supplyPacks`) at the listed core price, into the hold, within 22 km of a working station. The card is 196 high.
> - **Tow point** (`TowDestination`): every tow and rescue goes to the nearest working base station in the system first. From a system with no station it jumps to a base station's system before Sol. The status line names the place.
> - **Description:** "FREE REFINING, AIR & FUEL, TOW POINT".
> - Not done: whether a station is now "the obvious second structure after a depot" needs a play-through; nothing in the induction or tips points at it yet.
> - No voice line changed. New tests: `PlayerStationRefineryTest`, `StationSuppliesTest`, `TowToBaseTest`, `BaseStationCardTest`.

1. The PLAYER_STATION card gets a **REFINERY** button.
   - No per-ore fee, up to `playerMaxRefineries: 8`.
   - Efficiency is 0.60 instead of 0.50. This is the first real efficiency upgrade, and LOSS % is shown again here.
2. It **sells oxygen, hydrogen and xenon** at core prices.
3. It is a **tow and rescue point.** `towToStation` and the CALL FOR TOW from phase 7 prefer the nearest player station.
4. Update its description to say what it actually does.

**Docs:**
- `roadmap-crafting-fitting-stations.md`: the player station's role.
- `combat-plan.md`: where a tow goes.
- `GDD.md`: stations.
- `combat-qa-checklist.md`: a tow to a player station.
- `config-export-plan.md`: `playerMaxRefineries` and the station efficiency.

**Done when:** building a station is the obvious second structure after a depot.

---

## Phase 10: Act 2 to Act 3 pacing, and the first planet mission

*The bridge into the planet milestone.*

> **Status:** built on `feature/second-landing`, committed in afcf458 (2026-12-10) and merged into dev. All seven items are in.
> Where it differs from the plan below, or adds to it:
> - **SECOND LANDING** uses three new goals: `SETTLEABLE_SURVEYED` and `SETTLEABLE_OUTPOST` (a world in the
>   ship's system that could be settled, surveyed or with a working outpost) and `SETTLEMENTS`. The goods are
>   two `CARGO_HELD` steps. A player who already founded a settlement before the offer still walks the steps.
> - **THE SEVERANCE FILE now follows THE NEW GUNS**, not THE SONG: making it required would otherwise have
>   made THE SONG required too, against ⚑A4.
> - **Rewrite's conditions** show on a THE DIRECTIVE panel in the objective panel's place, whenever no tour
>   or mission holds it, from THE CODES done until an ending is chosen. LEDGER's nudge (`REWRITE_SLIPPING`)
>   fires when Holdout standing falls below the band Rewrite needs (FRIENDLY), once per fall.
> - **Logistics:** a drone can be given a settlement (its upkeep) or a depot or base station (it empties the
>   outposts in that system). Off-screen, drones haul between the player's own structures only.
> - **Archive:** a tenth chain, SURFACE SURVEYS (the three surface sites and SECOND LANDING's entry). The
>   Archive's chain buttons now wrap in rows of five; nine already ran off the left of a 1080p screen.
> - **End card:** `directive.yaml` `finale`, opened when THE ELDEST is done and kept as the epilogue's last card.
> - **Voice:** six new lines, recorded on 2026-12-10 (`voice-script.md` 4.27, "Game review phase 10").
> - **Tests (new, all pass):** `SettlementPathTest`, `HoldoutDriftTest`, `SecondLandingConfigTest`,
>   `RewriteWatchTest`, `DirectivePanelTest`, `FinaleCardTest`, `RankNeedsTextTest`, `SettlementHaulingTest`,
>   `OffscreenHaulingTest`. `LogisticsDroneControllerTest.onlyFactoriesCanBeSupplied` was rewritten for the
>   new rule (a depot can be served now) and was not run.
> - **Not done:** the "done when" playtest (rank 3 to rank 4 from what the game says) and the story QA pass.

1. **New mission SECOND_LANDING** (Sorensen, Act 2, `after: SITE_PREPARATION`). Its steps:
   - survey a marginal or habitable frontier world;
   - build a surface outpost;
   - bring 10 preserves and 20 hull plates;
   - found the settlement.

   This teaches the whole planet loop and makes rank 4 reachable on purpose. Give it its own voice lines, Sorensen's SETTLEMENT_FOUNDED line (roadmap 7.6), and a small Archive entry.
2. **Standing drift.** A positive Holdout standing does not drift down while the company holds a settlement ⚑A3. Other factions keep `driftPerHour: 6`.
3. **Rank card.** It shows what is still missing: "NEEDS: FRIENDLY WITH THE HOLDOUTS (14 / 20)".
4. **The mystery is required.** THE_CODES gets `after: THE_SEVERANCE_FILE` ⚑A4.
5. **Rewrite's conditions.** After THE_CODES, the objective panel lists them. LEDGER nudges when the Holdouts fall back to NEUTRAL.
6. **Planet content gaps:**
   - Surface sites get archive entries (bible §9.3).
   - Outposts that fill up are emptied by logistics drones, including off-screen.
   - Settlement upkeep can be put on a hauler route.
7. **End card.** After THE ELDEST: a closing "The frontier is yours" card, and the rank 6 badge from phase 3.

**Docs:**
- `lore-features-roadmap.md`: SECOND_LANDING, the drift rule, the critical path in S4.11 (now through THE_SEVERANCE_FILE), roadmap 7.6 and 7.11 marked done.
- `universe-bible.md`: rank 4, §9.3 and §9.5 (planets and surface sites), the end card.
- `lore-qa-checklist.md`: new Act 2 to 4 items.
- `voice-script.md` and `.csv`: SECOND_LANDING, Sorensen's settlement line, the Rewrite nudge and the end card.
- `logistics-drone-plan.md` and `roadmap-background-simulation.md`: logistics drones serve outposts and settlements, including off-screen.

**Done when:**
- A playtest can go from rank 3 to rank 4 using only what the game tells it.
- All the story QA items for Acts 2–4 pass.

---

## Phase 11: Economy retune and QA

> **Status:** built on `feature/economy-qa` (2026-12-10, not yet committed). Items 1 and 4 are done; items 2 and 3 need a playtest and are not done.
> - **Prices** (`items.yaml` only, chosen with the user): mining and builder drones 128k → 64k. The factory and base-station blueprints cost about a third: automation 1.2M → 400k, computer core 900k → 300k, life support 950k → 320k, radiator 520k → 175k, conduit 480k → 160k, armored window 380k → 130k, each still selling for 60% of its price. The four depot-part blueprints, the drone blueprints and the combat, logistics and repair drones are unchanged. The second-miner tip and the fabrication tour's builder step moved to 64,000 with them; the tip's spoken line names no price, so nothing needs recording.
> - **Timeline:** see "Timeline check after phase 11" at the end of this doc.
> - **QA (item 2):** `lore-qa-checklist.md` (59 items) and `combat-qa-checklist.md` (115 items) are still all unticked. They need the game played, and that was not done here. Both have since been checked against the code (2026-12-11): items already proven by a test are marked, wrong items corrected, and six combat gaps fixed.
> - **Close-out (item 4):** the voice check passes; every status line is current; `package-structure.md` matches the code; `release-legal-checklist.md` was re-checked; every finding in `game-review.md` has a "Resolved in phase N" note. The roadmap is complete except for the playtest and QA.
> - **Tests:** no new test classes, and no code changed. No test hard-codes a changed price (`TourGoalsTest` passes 128000 as its own amount). Existing tests were not run against the new config.
> - **Full test run (2026-12-11, `feature/test-fixes`):** an IntelliJ run of the whole suite on dev had 111 failures out of 4,516, left by phases 1–10, whose changed existing tests had not been run. All are fixed, and the 23 classes involved pass. Three were real bugs: `EconomyConfigLoader` refused a config without `playerMaxRefineries` (the second argument to `wholeNumber` is a minimum, not a default), the build menu's base-station parts line ran past the menu's edge after phase 2 added armored windows (now shrunk to fit), and the arc test's driver could not meet `EVER_RAISED` or SECOND LANDING's goals. The rest were tests still expecting the old behaviour: the refinery cap, newcomer repair prices, CALL FOR TOW, Esc closing the fleet window, the sell and buy lists including the hold, the voiced AI notice, SECOND LANDING and the new THE CODES order, a tenth archive chain, and a save fixture with an ending chosen but not settled.

1. Rerun the review's milestone table with phases 4–6 and 9 in. Target times:

   | Milestone | Target |
   |---|---|
   | First story mission | ≤ 30 min |
   | Second drone | 30–60 min |
   | First structure | 1–1.5 h |
   | First player factory | 4–6 h |
   | Rank 3 (THE_CHARTER, 2M net worth) | 6–9 h |

   Tune prices in `items.yaml` only, with no code changes.
2. Work through `docs/lore-qa-checklist.md` (currently 0 of about 45) and `docs/combat-qa-checklist.md`, and tick or file each item.
3. Fix whatever the playtest shows.
4. **Docs close-out:**
   - Run the voice-id check.
   - Refresh every doc's status line.
   - Refresh `package-structure.md`'s class lists.
   - Re-check `release-legal-checklist.md` against `build.gradle` and the shipped assets.
   - Add a "Resolved in phase N" note to each finding in `game-review.md`, and mark this roadmap complete.

---

## Kept out of scope

These are in the docs but were not findings that hurt the fun. They stay in their own roadmaps:
- tactical pause;
- ammunition;
- mod loss and wreck looting;
- NPC station guns;
- Mk II/III drones and Mk III items, `SHIP_FABRICATOR`, station fitting slots;
- UCB1 tactic learning;
- off-screen fights by combat drones;
- landing on planets.

Landing belongs to the planet milestone, which phases 6 and 10 prepare for.

---

## Every finding mapped to a phase

| Review finding | Phase |
|---|---|
| 1. The story starts hours in, behind a 1.2M blueprint wall | 4 |
| 2. Refining hidden; free unlimited nodes; efficiency stuck at 50% | 5, 9 |
| 3. One-click deadly jumps; permanent oxygen death; no tow; oxygen drains in menus | 7 |
| 4. LIKELY always shows | 1 |
| 4. F9 raid hotkey | 2 |
| 4. Sol floor skipped by jumping in | 1 |
| 4. Heat docs | 1 |
| 5. Purity is cosmetic; frontier has no pull | 6 |
| 6. Rank 4 wall; drift; untaught settlements | 10 |
| 7. Recycler trap | 2 |
| 7. Useless player station | 9 (plus Armored Window in 2) |
| 7. Armored Window unused; Mk II shield weaker than the Aegis; PLACEHOLDER text | 2 |
| 7. Unusable rank 1 contracts | 4 |
| 8. Directive before THE CODES; rank 6; lost once lines; late offer timers | 3 |
| 9. Central mystery optional | 10 |
| 9. Orbis; unbuilt bible promises; contradictions | 3 (doc trims) |
| 9. No end signal | 3 (rank 6), 10 (end card) |
| 10. Clicks for sell, buy, deploy and select | 8 |
| 10. Esc; controls screen; tribute key | 2 |
| 11. Wealth-scaled failure costs | 7 |
| Planets 1: no planet mission | 10 |
| Planets 2: purity | 6 |
| Planets 3: hard-coded body ores | 6 |
| Planets 4: outposts fill up; upkeep chore | 10 |
| Planets 5: nothing to do at a planet (sites without archive entries) | 10 |
| Planets 5: landing, markets, refuelling | Planet milestone |
| Planets 6: player station as a hub | 9 |
| QA checklist 0 of 45 | 11 |

---

## Every document mapped to a phase

"Baseline" is the phase 0 fix to what is wrong today. The other numbers are the phases that change what the doc describes.

| Document | Today | Baseline (phase 0) | Updated again in |
|---|---|---|---|
| `GDD.md` | Badly stale | Mark it as the vision; fix facts; flag purity | 2, 4, 5, 6, 7, 8, 9 |
| `AGENTS.md` and `.agent/rules/codescene.md` | Minor drift | Make them agree | — |
| `docs/universe-bible.md` | Contradictions; unbuilt promises | Purity note | 3 (trims, fixes), 4, 6, 10 |
| `docs/lore-features-roadmap.md` | Accurate as a log; known gaps open | — | 2, 3, 4, 6, 8, 10 |
| `docs/lore-qa-checklist.md` | 0/45 ticked; one wrong line | Console speed-ups | 3, 4, 10, 11 (tick) |
| `docs/combat-plan.md` | Minor drift since 921cc1d | Heat and timing text; status line | 1, 2, 7, 9 |
| `docs/combat-qa-checklist.md` | Minor drift since 921cc1d | Heat checks → threat status; timing | 1, 2, 7, 9, 11 (tick) |
| `docs/roadmap-hostile-ai.md` | Superseded | As-built status line | 1 |
| `docs/roadmap-background-simulation.md` | Minor drift | Mark §1–4 as original design; record 4b769fa | 6, 10 |
| `docs/logistics-drone-plan.md` | Minor drift | Status: committed; still paused off-screen | 10 |
| `docs/roadmap-crafting-fitting-stations.md` | Badly stale | Status line | 2, 4, 9 |
| `docs/ledger-tips-plan.md` | Accurate | `story.Tours` | 2, 5, 7 |
| `docs/config-export-plan.md` | Badly stale | Counts, table, done items | 4, 5, 6, 9 |
| `docs/dev-console.md` | Minor drift | Document F9 | 2 |
| `docs/package-structure.md` | Badly stale | 9 packages, about 100 classes | 5, 6, 8, 11 |
| `docs/release-legal-checklist.md` | Release blocker (voices) | AI voice disclosure; placeholder sounds | 11 (re-check) |
| `src/main/resources/legal/AI-CONTENT.txt` | Release blocker | Add voices | — |
| `src/main/resources/legal/EULA.txt` and `THIRD-PARTY-NOTICES.txt` | Accurate (versions match `build.gradle`) | — | 11 (re-check) |
| `docs/voice-script.md` | Badly stale (85 ids missing) | Fill the gaps; title; add the id check | 1, 2, 3, 4, 5, 7, 8, 10 |
| `docs/voice-script.csv` | Badly stale (173 ids missing) | Sync with the md | same as the md |
| `docs/game-review.md` | Current | — | 11 (resolved notes) |
| `docs/game-review-roadmap.md` | Current | — | each phase ticks itself off; 11 closes it |

---

## Timeline check after phase 4

The review's milestone table, worked out again with phase 4's numbers [I]. Income is the review's: about 36k CR an hour selling raw ore with one drone, about 250k CR an hour with many free refinery nodes (phase 5 caps those at 2–3 per NPC station, which should land near 75–100k CR an hour).

| Milestone | Gate now | Raw-selling player | Refining player (today) | Refining player (after phase 5, estimate) |
|---|---|---|---|---|
| THE_PAPERWORK offered | induction over or skipped, or 15 min | **~15–20 min** | ~15–20 min | ~15–20 min |
| First contract done (rank 2 half met) | THE_PAPERWORK's last step | ~45–60 min | ~45–60 min | ~45–60 min |
| First structure (storage depot) | ~55k of parts + a 128k builder drone ≈ 183k, less ~25k of mission and contract pay | **~4.5 h** (was ~10–12 h) | **~45 min** (was ~2–3 h) | ~1.5–2 h |
| Rank 2 | 1 contract + 1 structure | as the first structure | as the first structure | as the first structure |

**Against the targets:** the first story mission now comes at about 15–20 minutes (target: about 25), and a fresh STORY game offers it well within 30 minutes. The first structure costs about a seventh of what it did, but a player who only sells raw ore still needs about 4.5 hours, because the builder drone (128k) is now most of the cost. The 1–1.5 hour target depends on phase 5 teaching refining. If it is still missed after phase 5, the next lever is the builder drone's price, not the parts.

---

## Timeline check after phase 11

Worked out from the config [I], ±50%, for a player who refines (phase 5: about 100–130k CR an hour per drone feeding three nodes, plus about 20k CR an hour of surplus raw ore). Not measured in play.

| Milestone | Gate now | Before phase 11 | After phase 11 | Target |
|---|---|---|---|---|
| First story mission | induction over or skipped (the 15-minute fallback only where no induction ran) | ~15–20 min | **~20 min** | ≤ 30 min ✔ |
| Second drone | 64k (was 128k) | ~70 min | **~40 min** | 30–60 min ✔ |
| First structure (storage depot) | ~55k of parts + a 64k builder drone ≈ 119k | ~1.5–2.1 h | **~1–1.3 h** | 1–1.5 h ✔ |
| First player factory | blueprints for beam, hull, wire, automation, computer, conduit and radiator ≈ 1.89M (was 3.95M), plus parts | ~13 h | **~5 h** | 4–6 h ✔ |
| Rank 3 (THE_CHARTER, 2M net worth) | 10 contracts + 2M net worth | ~9–10 h | **~8 h** | 6–9 h ✔ |

A player who only sells raw ore (about 36k CR an hour) is still far slower: about 2 hours to the second drone and 3–3.5 hours to the first structure. The refining tip and the Sell page's REFINED column are how the game moves them onto the faster path. These hours are estimates: a playtest should time the first structure and the first factory before the prices are called final.

**Update (2026-12-11, after the QA checklists were checked against the code).** No price or income figure has changed since phase 11, so the drone, structure, factory and rank 3 estimates stand. Three findings change how the table should be read:
- **First story mission.** Nothing is offered while a tour is on screen, so THE PAPERWORK's 15-minute fallback cannot fire during the induction; it only matters for a game whose induction never started (an older save). A new STORY game is offered THE PAPERWORK when the induction is over or skipped. The review puts the end of the induction at about minute 20, so the estimate is ~20 minutes, not 15–20. A first-time player who takes the induction slowly is later, and nothing caps it at 30 minutes. Time the induction in the playtest.
- **Fabrication course.** It needs combat training over as well as the first finished structure. Combat training comes after the induction, at the first scavenger sighting or 10 minutes later, so it should be over well before the first structure (~1–1.3 h). This does not move a milestone.
- **Older saves.** A save from before the lore work keeps its induction unstarted, so it is never offered combat training or the fabrication course, and THE PAPERWORK comes at 15 minutes.

The combat fixes made after the check (the LIKELY status, sound distance, CALL FOR TOW's 10-minute break, the adapting line, BRUTAL and the tier 2 bomber) do not change income or prices. The one that could slow a player is BRUTAL, where hostiles now go for the ship first; the table assumes STANDARD. The milestones are still unmeasured.
