# Plan: Combat

Status: **approved 2026-12-02. Phases 1 and 2 are committed (9e2cf63), phase 3 (first enemy: Belt Scavengers)
is committed (c31e088), phase 4 (drones in combat) is committed (02a47a5), phase 5 (the threat director) is
committed (8f45cb3), phase 6 (defending structures) is committed (2a3e327). Phase 7 (factions, smart AI and
the frontier) is committed (19e1e09). Phase 8 (point defence, distress calls, the adaptive Void, sound) is
committed (37c094e); ammunition is wired but switched off. Since then: combat drones warp to raids anywhere in
their system and jump with the ship (4b769fa), and heat is hidden behind a CALM / LIKELY / UNDER ATTACK status
(921cc1d). Fixes and follow-ups from the 2026-12-09 review are in `docs/game-review-roadmap.md`.** The open questions in
section 13 are still unanswered. Phase 3 uses the recommended answers to Q2 (40 minutes of calm, first contact
by 90) and Q4 (25% of credits, cargo left in a recoverable wreck; no mod loss yet, since scavengers are tiers 1
to 3), all of them set in the `hostiles:` block of `items.yaml`. Phase 4 uses the recommended answer to Q3
(drones disabled in tiers 1 to 3, destroyed from tier 4), set in the `droneCombat:` block.

Phase 3 as built: skiffs and raiders fly a state machine (patrol, chase, attack, flee, leave) on every tier,
with the tier's profile setting reaction, accuracy, damage share, flee point, hold range and when they may
turn on the ship. Drones have no hit points until phase 4, so a hit on a drone steals a unit of its ore
instead (returned when the thief is killed) and raises the attack warning. The core is calm for 40 minutes,
then skiffs are sighted near the drones, then first contact (armed and past 60 minutes, or at 90), then a
raid on the tier's timer. Frontier systems raid 1.5 minutes after arrival. Kills in the core pay the
Federation bounty. Zero hull gives `Peril.DISABLED` and a tow. The console's `raid` cheat brings a raid at once, for testing.
Hostiles, the threat clock and the player's wrecks are saved.

Phase 4 as built: drones have shield and hull (mining 200, builder 250, logistics 400, combat 200 + 500), and
a hostile's hit now damages the drone as well as stealing a unit of its ore. A drone with no hull is
disabled in tiers 1 to 3: it drifts, takes no orders and cannot be recalled until the ship flies within
5 km and takes it in tow, and it stays in tow until the station repair button mends it (with the ship, for
credits; the button covers drones within 20 km of the ship). From tier 4 it is destroyed with what it
carries. Mining drones at work fall back to the ship when a raider comes within 40 km and go back to work
after 3 safe seconds. Combat drones take GUARD SHIP (the default), ATTACK TARGET (the ship's lock), DEFEND
MINERS and STOP from a new row of buttons in fleet command; they circle at 8 km and engage raiders that are
hunting within the circle plus gun range, with an internal autocannon at 45% damage and 75% accuracy
(about 30 DPS). Hits from drones do not count as the ship provoking a hostile. "DEFEND STRUCTURE or MINING
SITE" became DEFEND MINERS, which guards the middle of the working mining drones, so no target chooser is
needed. Drone damage and orders are saved (an attack order loads as guarding).

Combat drones beefed up (branch `feature/combat-drones`): a guard (GUARD SHIP or DEFEND MINERS) with no raider
hunting near what it guards now warps to the raider nearest it that is hunting any of the player's drones or
finished structures anywhere in the system (`CombatDroneTargets.nearestRaider`); raiders after the ship far off
are still left to the ship. Drones warp from 20 km instead of 50, so they close on a fight sooner. Drones that
can warp jump with the ship to the next system and come out circling it (`DroneJump`), except those defending
miners and any knocked out. Away combat drones still do nothing in paper fights.

Heat hidden (branch `feature/threat-status`): heat still drives the threat director but is no longer shown. The
heat bars under each system on the sector map are gone, and the top-left threat line (tier, heat, outlook,
Void adapting) is replaced by one status from `SystemAlert`: CALM in green; HOSTILE ACTIVITY LIKELY in yellow
when hostiles are about but not fighting, a raid, tribute demand or ambush is on its way, or the next event
(after the core's opening calm and any grace after a tow) is due within half the system's shortest wait
(`SystemAlert.LIKELY_SHARE` × `encounterLeastMinutes`: 10 minutes in Sol, 90 s in the rest of the core, 60 s
in tier 5); and SYSTEM UNDER ATTACK in red while hostiles here are a threat. The peaceful setting is always
calm. Tier labels stay on the map.

Per-system floor: the director's timer is one for the whole game, but `SystemVisits` records when hostiles
last visited each system (an event or sighting starting, or a fight there ending; saved as `last_visit_at`).
Arriving in a system sets the next event no sooner than that visit plus the system's shortest wait, so
Sol's 20-minute floor holds even after jumping out and back.

Heat stays hidden, but once a system's heat reaches 60 (`heat.warnAt`), the status line says "LEDGER: OUR
WORK HERE IS DRAWING ATTENTION. EXPECT BIGGER RAIDS", at most once a system an hour (`heat.warnEveryMinutes`).
When the Void adds an interceptor after an escape, the next arrival shows "VOID COLLECTIVE ADAPTING: +N
INTERCEPTOR(S)".

Phase 5 as built: a `threat:` block in `items.yaml` holds the pacing. Each system has **heat** (0 to 100):
+0.02 per unit of ore mined, +0.5 a minute per working factory, +0.1 per logistics delivery, a floor from
finished structures (station 10, factory 8, depot 5, capped at 40), -3 per skiff and -6 per raider killed,
and -10 an hour toward the floor. **Net worth** is credits plus half the sale value of cargo, hangars,
drones, fitted mods and finished structures, turned into a wealth factor of at most 1.5. An encounter's
**budget** is the section 5.4 formula with a 6-hour ramp after the calm, capped per tier, and buys the squad
(skiff 10, raider 30) within the tier's squad size, which `hostiles.profiles` now sets wider ([1, 4] in tier
1 up to [4, 12] in tier 5). As first built, events came every `encounterMinutes` divided by (1 + heat/100), with 30% jitter,
and at least the tier's gap after a fight ends. **This was later changed:** now each event comes a random wait
after the last one ended, anywhere from the tier's `encounterLeastMinutes` to its `encounterMinutes`
(`ThreatDirector.interval`), and heat no longer changes how often events come, only how big they are (the budget). The tier's weights pick a SIGHTING, a HARASSMENT (half the
budget, no warning) or a RAID (announced 90 s ahead with a bearing, counted down on a banner under the attack
warning, paused while the player is away, called off by a tow). One event at a time per system. The threat
line showed heat and the galaxy map drew a heat bar under each system's tier (both removed in 921cc1d). **Difficulty** (PEACEFUL, RELAXED,
STANDARD, BRUTAL) is in the settings screen and `settings.yaml`: it scales the budget, stretches or shortens
the calm, PEACEFUL stops all events, and BRUTAL makes every hostile hunt the ship as if it had shot at them. In the core, raiders call
a **Federation patrol**: after 90 s, two cutters arrive and hunt them (hostiles ignore them), then leave. A
patrol contract on a core station's card (20,000 CR) halves the wait for 2 hours. Heat, raids on their way
and contracts are saved; patrol ships are not. Ambush, tribute and patrol events are left for phase 7.

Phase 6 as built: a `structureCombat:` block in `items.yaml` gives every finished structure hull (station 8,000,
factory and depot 5,000, battery 3,000, array 2,000 plus a 6,000 shield). Raiders now hunt the nearest working
structure as well as drones, and an announced raid heads for the structure nearest the ship. A **shield array**
within 60 km takes each hit on its own shield first (40 a second regen after the usual delay); the bubble only
shows while that shield is up. A **weapon battery** has 4 gun slots on a panel under its card: drag a weapon mod
from the ship's cargo or the battery's storage onto it, click a gun to take it off (the ship must be within
22 km). It fires at the nearest raider in reach with 75% accuracy and full weapon damage, and its hits do not
provoke hostiles against the ship. A structure with no hull goes **offline** (drawn dark red): it stops refining,
building and serving logistics, is no longer hunted, is never destroyed, and the raider that knocked it out takes
20% of each stack in its storage, given back to the structure (or the ship) when that raider dies. The card shows
hull, shield and status, and **REPAIR WITH BUILDERS** sends the selected builders to fetch 25% of the build
materials (in proportion to the damage); each part mends an equal slice and the last brings it back online. A
**HULL REPAIR KIT** (`SUB_REPAIR_KIT`: stations sell it for 900 CR, factories build two from 2 hull plates and a
wire harness with `BP_REPAIR_KIT`) is used with **R**: 150 hull over 10 s to the ship, then to a drone in tow.
Structure damage, guns, offline state, repair lists and stolen goods are saved; a kit at work is not. Battery
guns add no net worth, so defences add no pressure. Players can still move cargo by hand into an offline
structure.

Phase 7 as built: `hostiles.factions` replaces the single `faction` name (which still loads, flying every tier).
**Belt Scavengers** fly tiers 1 to 3 (skiff, raider), the **Crimson Syndicate** tiers 2 to 4 (raider, gunboat,
bomber) and takes tribute, the **Void Collective** tiers 4 and 5 (interceptor, gunboat, carrier); each tints its
ships and prefixes their names. Hull roles: a **kiter** (gunboat) circles at 95% of its longest reach, a
**bomber** favours structures 4 to 1, a **tackler** (interceptor) favours the ship, holds close and, within
30 km, scrambles the drives (no warp, gate or jump; warp drops; the banner says so), a **carrier** launches 5
swarm drones once its prey is within 90 km; the **warlord** and **swarm drone** are never bought. Brains by
tier: tiers 1 and 2 keep the state machine; tier 3 weighs targets (worth by role, how hurt, how near, double
for a ship that shot it) and pulls back to recharge below 25% shield, rejoining at 80% (hostile shields now
recharge 5% a second); tiers 4 and 5 also fire on their squad leader's target, favouring drones. A tier 5 squad
that loses half its ships calls one wave of reinforcements at half its budget (not after a load). A `frontier:`
block holds the rest. New events: **ambush** (a squad 60 to 80 km from the ship, waiting until it leaves warp;
a jump into tier 3+ springs one 4 s after arrival 25% of the time; from tier 4 it brings an interceptor),
**tribute** (the Syndicate demands 5% of credits, at least 1,000; **P** pays and buys 60 minutes free of its
raids in that system; 60 s unanswered and it raids at once) and **patrol** (a squad roams round the drones for
180 s and fights only what comes within 50 km). Each event picks a faction of the tier that has not been paid
off. Tiers 3+ have an **outpost** 220 km from the star at a bearing fixed by the system, held by one of the
tier's factions: 4,000 shield, 8,000 hull, a railgun and an autocannon (80% accuracy) that fire at the ship or
else the nearest drone in reach; its warlord comes out once the ship is within 120 km, and raids come from its
bearing. Destroying it pays 30,000 CR anywhere, leaves 400 salvage and a Mk II blueprint, holds the system's heat
at its floor for 3 hours, and it is rebuilt after 3 to 6 hours. Kills (not swarm drones) drop a mod 15/20/25/32/
40% of the time by tier (Mk II only from tier 4) and a Mk II blueprint 1% in tier 4, 3% in tier 5, straight into
the hold. Seven **Mk II mods** (pulse laser, beam laser, autocannon, railgun, missile pod, torpedo bay, shield
generator) hit about 1.3 times as hard as Mk I and reach a little further, built from `BP_*_MK2` with sub-components, and sold but never bought
at stations. New hulls are drawn with the skiff or raider meshes and the outpost with the derelict hulk mesh,
scaled up, in faction colours: placeholders until proper meshes are made. Saves keep each hostile's faction,
squad, launch and home, raid factions, tribute demands and payments, quiet systems and outposts.

Phase 8 as built: a `defence:` block in `items.yaml` holds the stretch rules. **Point defence:** a new utility
mod, the **POINT DEFENCE TURRET** (`MOD_POINT_DEFENSE`, 6,500 CR), gives the ship a 35% chance to shoot down
each missile or torpedo that would hit it; turrets stack to at most 70%. Carriers (35%) and warlords (50%) shoot
down the player's missiles the same way. A shot down missile does no damage and shows a small burst.
**Ammunition** is built but switched off (`ammunition.enabled: false`), so there is no micromanagement. Every
gun asks a `Magazine` before it fires: the ship's guns draw on the hold and a weapon battery's on its own
storage. Switching it on and naming a round item per weapon (`rounds: { MOD_MISSILE_POD: AMMO_MISSILE }`) makes
each shot spend one unit, and a gun with none holds fire. Nothing else needs to change. **Distress calls (light
version):** from first contact, every 35 minutes one of the other systems with working structures (not one left
alone after a tow) calls for help against a faction of its tier that has not been paid off. The banner shows
"DISTRESS: VEGA STRUCTURES UNDER ATTACK 2:41" and an alarm sounds. Arriving within 3 minutes turns the call into
a raid announced in the usual way, 20 s out. Otherwise the fight is settled on paper. The system's weapon
batteries (DPS × accuracy) fight the raid (its shields and hulls, and DPS × the tier's aim) for at most 120 s. If
they destroy it, the system cools as if the kills were made. If not, the raid's damage is spread over the working
structures; those left without hull go offline and lose the usual stolen share of each stack. Nothing is ever
destroyed. **Adaptive Void:** every jump out of a system where Void ships were hunting the player counts an
escape. Each 2 escapes add an interceptor to every Void squad (at most 3), and 1 escape is forgotten per hour of
play. The threat line showed "VOID COLLECTIVE ADAPTING: +2 INTERCEPTORS" where the Void flies (removed in 921cc1d; only
the occasional `VOID_ADAPTING` comms line remains). **Sound:** a
`sounds:` block names a `.wav` and a volume for each cue: laser, cannon, railgun, missile, shield hit, hull hit,
explosion, point defence intercept and alarm. Placeholders are generated by `tools/make_placeholder_sounds.py`
into `src/main/resources/audio/sfx/`; replace the files to change the sounds. A sound plays at full volume
within 15 km of the ship. Beyond that it falls off with the square of the distance and fades out completely by
260 km. At most 3 of one kind start in a frame, and 24 play at once. Settings gain an **EFFECTS VOLUME**
slider. Alarms sound for raid warnings, tribute demands and distress calls. Saves keep the distress call, when
the next one is due, and the Void's escape count.

Phase 2 as built: T locks the nearest target (or click it), G holds or frees the weapons, O orbits at 0.9 of the
shortest weapon's range and K keeps still at 0.9 of the longest's. Hit chance (tracking against angular speed,
scaled by signature) is now in `DamageModel`. The training hulk drifts 45 km beyond the Sol trade exchange, respawns
90 s after it is destroyed, and is not saved. Its wreck holds 40 `ORE_SALVAGE` for mining drones and lasts 30 play
minutes; wrecks are saved in `CombatState`.

Phase 1 differs from section 9 in two ways:
- The hit-chance half of `DamageModel` waits for phase 2, the first phase with weapons that fire. The
  damage multipliers live in `CombatRules`, and `Hitpoints.takeHit` applies them.
- The `combat:` config holds only what phase 1 uses: the regen delay, the repair price, the damage
  multipliers, the tier labels and the system tiers. Later phases add their own keys.

Combat is the third pillar of SpaceINC, beside mining and building. It has to keep the player busy and
engaged without replacing the economy game. The aim in one sentence:

> **Every fight is about protecting, expanding or restoring the player's operation, and the player
> always knows how dangerous a system is before they commit to it.**

Headline decisions (each is argued below; the ones marked **(Q)** are also open questions in section 13):
1. **Lock-and-position combat.** The player picks targets and flies the ship (WASD or orbit / keep-at-range
   autopilot). Turrets aim and fire on their own. There is no twitch aiming, which suits the isometric camera.
2. **Two defence layers, three damage types.** Shield (regenerates) and hull (needs repair). ENERGY is good
   against shields, KINETIC against hull, and EXPLOSIVE against big, slow targets. The multipliers are mild,
   so no loadout is useless.
3. **Danger has two separate dials.** The *system tier* (1 to 5, set by where the system is) decides *how
   smart* enemies are. *Pressure* (time, the player's activity and wealth, with a cap) decides *how many*
   enemies come and *how often*. The core stays dumb even late in the game. The frontier is smart from the
   first visit.
4. **About 40 minutes of calm**, then a slow ramp over about 6 hours of play. The first real fight waits
   until the player has a weapon or a combat drone. **(Q)**
5. **Raids are announced.** Each raid gives a countdown and a direction, and only one raid runs at a time in
   tiers 1 and 2.
6. **Losses stay bounded.** A ship at zero hull is **disabled and rescued** through the existing survival
   flow, not lost. A structure at zero HP goes **offline** and is repaired, not deleted. In tiers 1 to 3 a
   drone is **disabled** and can be recovered. **(Q)**
7. **Combat feeds the economy.** Wrecks are mineable salvage that refines into elements. Defences are built
   from sub-components. Frontier kills drop the only Mk II and Mk III blueprints.
8. **Combat only happens in the system the player is in** until background simulation exists. Drones
   already freeze off-screen, and threats will freeze with them. **(Q)**

---

## 0. How the code works today (what this plan builds on)

- **The ship** (`Ship`) uses WASD or an autopilot, flying on the XZ plane. Cruise speed is 20 km/s, the
  afterburner gives 44 and warp gives 500. `ShipFitting(3, 2, 2, 2)` gives 3 WEAPON, 2 SHIELD, 2 PROPULSION
  and 2 UTILITY slots. `maxShieldHp()`, `shieldRegen()` and `maxHullHp()` (base 500) are already summed from
  mod stats, but **nothing tracks current HP and nothing deals damage yet**. `FittingOverlay` shows
  "WEAPONS n/3 (COMBAT SOON)".
- **Weapon mods** in `items.yaml` already have `damage`, `fireRate` and `range`:
  - Pulse laser: 24 × 2.2 per second = about 53 DPS, range 42 km
  - Beam laser: about 46 DPS, range 68 km
  - Autocannon: about 68 DPS, range 36 km
  - Railgun: about 50 DPS, range 85 km
  - Missile pod: about 55 DPS, range 64 km
  - Torpedo bay: about 50 DPS, range 75 km

  Shield mods are `SHIELD_GEN_1` (250 HP, 8/s), `SHIELD_GEN_2` (550 HP, 14/s), `SHIELD_BOOSTER` (+18/s) and
  `HULL_PLATING` (+320 hull). A new player starts with **2,000 credits and no weapon**. A pulse laser costs 1,800.
- **Drones** (`DroneType`, `Drone`, `DroneController`, `FleetCommand`): `COMBAT` exists as an ability and as
  a mesh (`DroneMeshFactory.createCombatDrone`), but `DroneController` gives combat drones **no behaviour**.
  A drone costs 128,000 credits. Drones only step in the player's current system and are frozen elsewhere.
- **Galaxy** (`GalaxyMap`): there are 4 **core** systems (SOL, CENTAURI, SIRIUS and PROCYON), which are
  gate-linked and have stations. There are 12 **frontier** systems, which have no gates or stations and are
  reached with the xenon drive. Only `isCoreFederation` (a true/false flag) exists, with no finer tier.
  `StarSystem.factionName()` already says "SOLAR FEDERATION" or "FRONTIER INDEPENDENT".
- **Structures** (`StructureType`, `PlayerStructure`): `WEAPON_BATTERY` and `SHIELD_ARRAY` can already be
  built, but they have no HP, no fitting and no behaviour. `SceneRenderer.renderShieldBubble` draws the
  shield bubble around the ship and around shield arrays.
- **Survival** (`Peril`, `SurvivalController`): when the ship is STRANDED, the rescue takes
  `creditsShare` (0.5) of the player's credits and forfeits ORE, ELEMENT and SUBCOMPONENT cargo, then tows
  the ship to the nearest station (SOL when the system has none). `GameState.isPaused()` stops the world
  while `peril != NONE`.
- **Effects**: `FxBatch` (camera-facing ribbons and sprites) and `MiningFxRenderer` / `MiningEffects`
  (beam, sparks, smoke and debris) are general enough for tracers, beams, missile trails and explosions.
- **Saves** (`save_game.proto`) are at top-level field 14. Protobuf defaults to 0, which matters for HP
  (see 9.2).
- **There is no play clock.** `StarSystem.orbitSeconds` is saved, but it is scaled sky time. Combat needs
  its own unpaused play-time counter.
- The **`docs/roadmap-hostile-ai.md`** roadmap already sketches a 3-layer AI: a director, a brain (a state
  machine at low tiers, utility scoring at high tiers) and steering, plus tier profiles and four factions.
  This plan **adopts that architecture** and its faction names. It **defers the "adaptive and learning AI"**
  section (telemetry and bandit learning) to a stretch phase, because it is costly to build and to tune, and
  it can make the game feel unfair.

---

## 1. What we learned from other games

| Game | What works | What players find tedious | How pressure ramps |
|---|---|---|---|
| **EVE Online** | Fitting is a puzzle: shield, armor and hull layers, resists, tracking against signature size | Smart NPCs in high-sec belts kill new miners: "belongs in lower security systems". Rats spawn the moment you mine | **Location (security status)** sets strength; rats react to mining |
| **X4** | Station defence gives the economy a purpose | Fights that need hundreds of ships; station fights where either side dies in seconds; faction wars that feel arbitrary | A faction simulation, not personal pacing |
| **Elite Dangerous** | Pip power management gives fights rhythm; interdiction drama | Rebuy cost makes players avoid risk; interdictions interrupt travel | System security and player rank |
| **FTL** | Pausable, readable fights; targeting enemy systems | Early deaths from bad luck | A pursuing fleet forces forward motion |
| **Freelancer** | Arcade feel, fast kills, strong feedback | Little depth | Fixed danger per region, so no surprises |
| **Starsector** | Flux makes shooting and shielding a risk/reward choice; colony threats in stages | Colony defence felt like a tax | Hostile Activity meter with named levels; kills, bases and protection payments lower it |
| **Stellaris** | A long quiet early game; crises scheduled late | Slow late-game wars | Date and a difficulty slider |
| **Factorio** | Defence is a logistics problem (turrets, ammo, walls) | Many players turn biters off as "a chore" | Evolution = time + pollution + spawner kills, squashed: `EF = t/(1+t)` and `×(1-EF)²` |
| **RimWorld** | A storyteller paces raids by colony strength | Feels like a punishment for building up | Raid points come from wealth (0 below 14k, 4,200 at 1M, building wealth at 50%), a cap of 10,000, difficulty ×0.1 to ×2.2, ×0.7 in the opening days |
| **Mindustry / They Are Billions** | Prepare-then-defend rhythm with a visible countdown | Fixed timers punish players who want to build in peace | Wave timer |
| **Avorion** | Difficulty rises toward the centre of the galaxy | Pirate attacks "as often as every 30 seconds" | Distance plus spawns tied to activity |

Sources: [Factorio Enemies wiki](https://wiki.factorio.com/Enemies), [RimWorld Raid points](https://rimworldwiki.com/wiki/Raid_points),
[Starsector Colony threats](https://starsector.wiki.gg/wiki/Colony_threats),
[EVE: Triglavian belt rats too hard](https://forums.eveonline.com/t/triglavian-belt-rats-are-too-hard-to-kill/221687),
[EVE: belt rats in missions](https://forums.eveonline.com/t/belt-rats-attacking-in-missions/257365),
[X4 Steam discussion](https://steamcommunity.com/app/392160/discussions/0/4522261213602722470),
[Factorio forum](https://forums.factorio.com/viewtopic.php?p=453669),
[Avorion Steam discussion](https://steamcommunity.com/app/445220/discussions/0/1867245864110046773).
The Elite, FTL, Freelancer, Stellaris, Mindustry and They Are Billions rows come from general knowledge,
not from fetched sources.

**Principles this plan follows** (and where each one shows up):
1. Combat protects the economy and is not a separate game (sections 6 and 7).
2. A calm start that the player can see (section 5.2).
3. Pressure comes from what the player does, not mostly from the clock (5.3).
4. Diminishing returns, plus a cap per tier (5.4).
5. Wealth counts, but buildings are discounted and defences are not counted, so building defences is never
   punished (5.3).
6. Location sets how smart enemies are, and **smart AI stays out of the core** (section 4).
7. The danger level is visible and named, and raids count down (8).
8. The player has levers to lower pressure: kills, destroying outposts, patrols and tribute (5.5).
9. Penalties come in steps, not wipes: offline structures, cargo theft (7.4).
10. Defence can run on its own (batteries, guard drones), plus a difficulty setting that includes Peaceful (5.6).
11. Failure is cheap and bounded (7.4).
12. Pressure comes in waves with quiet gaps, never constant spawning (5.4).
13. The late game has set pieces that are opt-in and tied to a location: frontier outposts and a
    capital-class boss (6.3).

---

## 2. The combat model

### 2.1 Control: what is manual and what is automatic

| The player does | The game does |
|---|---|
| **Choose the target.** Click a hostile, or press **Tab** to cycle to the nearest hostile. Locking takes 1.0 s (0.5 s with a `SENSOR` utility mod, added later). | **Aiming and firing.** Every fitted weapon fires at the locked target when it is in range. Turrets turn freely and do not need the ship's nose. |
| **Choose the range.** WASD, or the new autopilot orders **ORBIT TARGET** (at the shortest weapon range minus 10%) and **KEEP AT RANGE** (at the longest). | **Keep the distance.** The autopilot holds the orbit or the range while the player watches the fight. |
| **Fire control.** **F** toggles weapons free (on by default) or weapons hold. Weapon groups may come later. | **Shield regen**, cooldowns, missile homing. |
| **Command drones.** GUARD SHIP (default), ATTACK MY TARGET, DEFEND (a structure or a mining site), RECALL. | **Drone behaviour** inside each order. Mining drones **flee to the ship** on their own when hostiles come within 40 km. |
| **Decide to fight or flee.** Use the afterburner, warp, gate or jump. | **Mass lock:** warp cannot start while a hostile is within 30 km (Elite-style), so escaping takes a short burn first. |

Why: EVE-style lock-and-orbit keeps the decisions tactical (which target, what range, when to leave) and
removes clunky aiming from an isometric view. Positioning matters because of range, tracking (2.3) and
missile dodging (2.4), so fights are not just numbers racing down.

**Pause.** FTL-style tactical pause, where orders can be given while paused, is a natural fit here. **(Q)**

### 2.2 Defence layers

- **Shield.** It comes from shield generator mods. It absorbs damage first. It **regenerates only after
  4 s without taking damage** (Elite and Halo style), which rewards breaking line of fire or pulling back.
  A ship with no shield generator has no shield.
- **Hull.** Base 500, plus plating. It **does not regenerate in combat**. It is repaired:
  - at a station for credits (5 credits per HP, so a full starter repair costs 2,500);
  - with a new **REPAIR KIT** item (repairs 150 hull over 10 s, built from `SUB_HULL_PLATE`);
  - for structures and drones, by a builder drone (section 7.2).
- We do **not** add a separate armor layer. EVE's three layers suit a game where fitting is the whole
  game. Here `HULL_PLATING` simply adds hull and **+15% resistance to KINETIC damage**, so it has a purpose
  of its own.

### 2.3 Damage types and hits

Each weapon mod gets a `damageType` and a few hit stats:

| Weapon | Type | Tracking (rad/s) | Delivery |
|---|---|---|---|
| Pulse laser | ENERGY | 0.9 | Instant hit (beam flash) |
| Beam laser | ENERGY | 0.5 | Instant hit (sustained ribbon) |
| Autocannon | KINETIC | 1.2 | Instant hit (tracer sprites) |
| Railgun | KINETIC | 0.25 | Instant hit (bright slug streak) |
| Missile pod | EXPLOSIVE | — | **Homing projectile**, 60 km/s, blast radius 4 |
| Torpedo bay | EXPLOSIVE | — | **Homing projectile**, 30 km/s, blast radius 12 |

**Damage multipliers** (configurable, kept mild so no weapon is useless):

|  | Against shield | Against hull |
|---|---|---|
| ENERGY | ×1.25 | ×0.80 |
| KINETIC | ×0.80 | ×1.25 |
| EXPLOSIVE | ×1.0 | ×1.0, scaled by size (below) |

**Hit chance for instant-hit weapons** (a simpler version of EVE's tracking):

```
angular    = transverse speed of the target relative to the shooter / distance
trackHit   = 1 / (1 + (angular / tracking)²)
sizeHit    = min(1, targetSignature / 3)          // ship 3, skiff 2, drone 1.2, structures 6 to 10
hitChance  = clamp(baseAccuracy × trackHit × sizeHit, 0.05, 0.98)
```

A railgun shooting a skiff that orbits close will miss a lot. Pulling the target out to range or
switching to an autocannon fixes that. This rewards positioning without the player having to aim.

**Explosive weapons** deal `damage × min(1, targetSignature / blastRadius)`, so torpedoes are for
structures and capital ships, not skiffs. Missiles and torpedoes are **real objects in the world**: a
torpedo at 30 km/s can be outrun with the afterburner (44 km/s), and later shot down by point defence.

### 2.4 Time-to-kill targets (the anti-tedium contract)

- **Even fight** (the player's ship against one hostile of the same tier): **15 to 30 s**.
- **A tier 1 skiff** against a starter fit with one pulse laser: **about 8 s**.
- **The player dying** from full HP against a fair encounter of their tier: never in under **20 s**, so
  there is always time to read the situation and leave.
- **No bullet sponges:** enemy HP does **not** scale with pressure. Pressure adds more enemies, smarter
  roles and better fittings, never inflated hit points.

---

## 3. Enemy factions and ship roles

NPC ships use **the same `ModSpec` weapons and shields as the player** (as in the roadmap). What a
hostile can do is readable, and anything the player kills can drop the very mods it was firing.

### 3.1 Factions

| Faction | Where | Personality | Weak to |
|---|---|---|---|
| **BELT SCAVENGERS** | Tiers 1 to 3 | Opportunists. They harass drones and steal cargo, flee when hurt, and rarely fight the player head-on. | KINETIC (unshielded hulks) |
| **CRIMSON SYNDICATE** | Tiers 2 to 4 | Organised pirates. They raid structures, demand tribute and fight in squads. | ENERGY (shield-heavy) |
| **VOID COLLECTIVE** | Tiers 4 and 5 | Alien and machine. Drone swarms, carriers and tacklers. Coordinated and relentless. | EXPLOSIVE and fast autocannons (swarms) |
| **SOLAR FEDERATION** | Core (tier 1) | **Friendly.** Patrols answer raids in core systems after 45 to 75 s and pay bounties. | — |

### 3.2 Hull classes (roles)

| Hull | Role | Signature | HP (shield / hull) | Speed | Typical fit | Budget cost |
|---|---|---|---|---|---|---|
| SKIFF | Harasser, cargo thief | 2.0 | 0 / 300 | 26 | 1× autocannon at 50% damage | 10 |
| RAIDER | Brawler | 3.0 | 200 / 600 | 22 | 2× autocannon, or pulse plus autocannon | 25 |
| GUNBOAT | Kiter | 3.5 | 300 / 700 | 18 | Railgun or beam laser | 40 |
| BOMBER | Anti-structure | 4.0 | 250 / 800 | 16 | Torpedo bay | 50 |
| INTERCEPTOR | Tackler (tiers 4 and 5) | 1.8 | 150 / 350 | 40 | Pulse laser plus **warp scrambler** | 35 |
| CARRIER | Launches 4 to 6 hostile drones | 7.0 | 1,200 / 2,500 | 12 | Missile pod plus drone bay | 120 |
| WARLORD | Capital-class boss (frontier only) | 9.0 | 3,000 / 6,000 | 10 | Mixed, 6 mounts | 300 |

Tier sets the **quality** of a hull's fit. At tier 1 the fit is degraded (50 to 70% damage, Mk I only). At
tier 5 it is the full fit, and later Mk II and Mk III.

### 3.3 Frontier outposts

Tier 3 and above systems can contain a **pirate or Void outpost**: a static structure with batteries,
which is where raids come from. Destroying it (a set-piece fight) **drops the system's pressure to the
floor for 3 hours of play** (Starsector bases, Factorio nests) and drops rich loot, including blueprints.
Outposts come back slowly (after 3 to 6 hours), so the frontier never ends up permanently cleared.

---

## 4. AI by system tier

### 4.1 System tiers

Add `tier` (1 to 5) per system in config. The proposed values follow distance from SOL and how exotic
the star is:

| Tier | Systems | Label shown to the player |
|---|---|---|
| 1 | SOL, CENTAURI, SIRIUS, PROCYON (core) | SECURE |
| 2 | TEIDE DRIFT, TAU CETI, VEGA | LOW RISK |
| 3 | SIRIUS-B REMNANT, ALDEBARAN, PROXIMA REACH, BETELGEUSE REACH | CONTESTED |
| 4 | EPSILON ERIDANI, RIGEL EXPANSE | DANGEROUS |
| 5 | ZETA PUPPIS, CRAB PULSAR, WR-104 NEBULA | LAWLESS |

Frontier ore purity is already higher, so **risk and reward rise together**. That is EVE's
security-status idea.

### 4.2 AI profiles

There is one `AiProfile` per tier. Every hostile uses the same `Hostile`, `AiBrain` and `Steering`
classes; the profile changes the numbers and which behaviours are allowed.

| | T1 SECURE | T2 LOW RISK | T3 CONTESTED | T4 DANGEROUS | T5 LAWLESS |
|---|---|---|---|---|---|
| Brain | State machine: PATROL → CHASE → FIRE → FLEE | State machine plus a range keeper | Utility scoring | Utility scoring plus squad | Utility scoring plus squad plus doctrine |
| Reaction time | 1.5 s | 1.1 s | 0.8 s | 0.5 s | 0.3 s |
| Base accuracy | 0.55 | 0.65 | 0.75 | 0.85 | 0.92 |
| Missile lead | none | 0.3 | 0.6 | 0.85 | 0.95 |
| Holds range | no (flies straight in) | orbits at 70% of range | orbits at its best range | kites | kites and flanks |
| Target choice | nearest or weakest drone; avoids the ship | drones, then cargo | utility: weakest or most valuable | **focus fire**; kills drones first | focus fire; tackles the ship; hits structures |
| Retreat | flees at 50% hull and leaves the system | flees at 35% | breaks off at 25% shield to regen | regroups and re-engages | regroups and calls reinforcements (one wave) |
| Tackle | — | — | — | interceptors scramble warp | yes |
| Squad size | 1 or 2 | 2 or 3 | 3 or 4 | 4 to 6 | 5 to 8 plus carrier drones |
| Attacks the player's ship unprovoked | **no** (only when shot) | yes, if it carries cargo | yes | yes | yes |

**What "smart" means in a frontier system:** enemies focus fire, attack in waves, kill the player's drones
first, tackle so the player cannot escape for free, kite out of autocannon range, pull back to regen
shields, and mix roles (an interceptor holds the player while a gunboat shoots).

**What tier 1 stays:** easy to predict, easy to dodge, cowardly. Scavengers are a problem to deal with,
not a threat to the player's life. This follows the EVE lesson about high-sec.

### 4.3 Brain layers (following the roadmap, scoped down)

1. **`ThreatDirector`** (one per game). It decides *when* and *what* spawns (section 5).
2. **`AiBrain`**, which thinks every `reactionSec`:
   - **Tiers 1 and 2:** a simple state machine.
   - **Tiers 3 to 5:** `UtilityBrain` scores a short list of actions: ENGAGE, KITE, ORBIT, FOCUS_DRONES,
     FOCUS_STRUCTURE, RETREAT_REGEN, FLEE and TACKLE. The inputs are shield and hull fractions, range,
     the target's value and nearby allies. The weights live in config per faction.
3. **`Steering`**, which runs every frame: seek, arrive, orbit, separate from allies, and avoid bodies
   using the existing `BodyClearance` and `OrbitClearance`.

**Deferred:** learning AI (player telemetry, bandit learning, counter-doctrine). It could become a stretch
phase 8, kept to one visible rule. For example, the Void sends interceptors more often if the player
escapes often. **(Q)**

---

## 5. The threat ramp

### 5.1 Two dials, kept apart

```
how smart     = AiProfile[systemTier]                  (fixed by location)
how many      = encounter budget (points)              (pressure: time × activity × wealth, capped per tier)
how often     = event interval[tier] ÷ (1 + heat/100)   (with a minimum gap)
```

*As built, "how often" ignores heat: the wait is random between `encounterLeastMinutes` and `encounterMinutes`
for the tier (see the phase 5 note above).*

### 5.2 Calm period, then first contact

- **Calm:** the first **40 minutes of unpaused play** (`combat.calmMinutes`) have **no hostiles anywhere
  in the core**. The HUD shows "SECTOR CALM".
- **Sightings (40 to 60 minutes):** lone scavenger skiffs pass through the core. They do not attack. They
  only hover near unguarded mining drones and fly off. This is flavour and a warning, with a status
  message: "SCAVENGER SIGHTED NEAR <body>. THEY PREY ON UNGUARDED DRONES".
- **First contact** happens only after the calm period **and** once the player has a fitted weapon or a
  combat drone, **or** after 90 minutes regardless. It is a deliberate small encounter: 2 skiffs harass a
  mining drone. The HUD shows tutorial prompts (Tab to target, orbit, weapons free). The reward is
  salvage worth roughly the cost of a pulse laser.
- **Frontier systems ignore the calm.** They are dangerous from the first visit, at their tier's base
  budget. They are **flagged clearly** on the galaxy map and on the jump confirmation, the way the one-way
  jump warning works today. This is the player's choice.

### 5.3 Pressure inputs

**Ramp (time)**. This term is small on purpose:
`ramp = smoothstep(0, 1, (playMinutes − calmMinutes) / (60 × rampHours))`, with `rampHours = 6`.

**Heat (activity, 0 to 100, per system):**

| Source | Heat |
|---|---|
| Ore mined in the system | +0.02 per unit (a busy 4-drone site adds about +5 per hour) |
| Each operational structure | raises the system's heat **floor**: station +10, factory +8, storage +5; capped at 40 |
| A factory line running | +0.5 per minute |
| Logistics drone deliveries | +0.1 each |
| Weapon batteries and shield arrays | **0.** Defence never draws attacks. |
| Killing hostiles | −3 per skiff, up to −15 per carrier (they learn to avoid the player) |
| Destroying an outpost | heat drops to the floor and stays there for 3 hours of play |
| Natural decay | −10 per hour of play toward the floor |

**Wealth (global, with diminishing returns).**
`netWorth = credits + 0.5 × (sell value of cargo, hangars, drones and mods) + 0.5 × structure material value`.
Then `wealthFactor = 1 + 0.25 × log10(1 + netWorth / 1,000,000)`, capped at 1.5. Structures count at 50%,
as in RimWorld, and the log keeps it from snowballing.

### 5.4 Encounter budget and cadence

```
budget = base[tier] × (0.6 + 0.4 × ramp) × (1 + heat/100) × wealthFactor × difficulty
budget = min(budget, cap[tier])
```

| Tier | base | cap | Mean interval between events | Minimum gap after a fight |
|---|---|---|---|---|
| 1 | 20 | 40 | 14 min | 6 min |
| 2 | 45 | 90 | 10 min | 4 min |
| 3 | 90 | 180 | 8 min | 3 min |
| 4 | 160 | 320 | 6 min | 2.5 min |
| 5 | 260 | 520 | 5 min | 2 min |

With these numbers, a tier 1 event late in the game is at most 4 skiffs, or a raider and 1 skiff.
Intervals have ±30% random jitter. *(As built: the wait after a fight is random between
`encounterLeastMinutes` [3, 3, 2.5, 2, 2] and `encounterMinutes` [10, 9, 8, 7, 6] by tier, and Sol has its own
20 to 60 minutes under `hostiles.systemWaits`. The table's means were not used.)* **Only one active event per system.** At tiers 1 and 2 nothing new
spawns while hostiles remain.

**Event types**, chosen by weight per tier:

| Event | Tiers | What happens |
|---|---|---|
| SIGHTING | 1 to 2 | A non-hostile pass. A warning. |
| HARASSMENT | 1 to 3 | Hostiles go after drones and steal cargo. No warning. Small budget. |
| RAID | 2 to 5 | **A 90 s warning**, with an arrival direction (the edge of the system or a gate), then a squad attacks structures or drones. |
| AMBUSH | 3 to 5 | Hostiles appear 60 to 80 km from the ship when it drops out of warp or arrives by jump. They tackle at tier 4 and above. |
| TRIBUTE DEMAND | 2 to 4, Syndicate | "Pay 5% of credits or face a raid": the player can pay, refuse, or fight. **(Q)** |
| PATROL | 3 to 5 | A roaming squad that does not target anything specific. It can be avoided. |

### 5.5 Ways the player lowers pressure

- Kills (heat −3 to −15).
- Destroying an outpost (heat to its floor for 3 hours).
- Paying tribute (no raid from that faction in that system for 60 minutes).
- **Federation patrol contracts:** in a core system, pay 20,000 credits to double patrol response speed
  there for 2 hours. This is a money sink.
- Leaving. Heat decays, and threats freeze when the player is away (section 7.5).

### 5.6 Difficulty setting

A new setting in `PlayerSettings` and the settings menu, which multiplies the budget and can stop events:

| Setting | Budget multiplier | Notes |
|---|---|---|
| PEACEFUL | 0 | No hostile events. Outposts are still there to attack. For pure builders (the Factorio lesson). |
| RELAXED | 0.5 | Calm period ×1.5. |
| STANDARD | 1.0 | |
| BRUTAL | 1.6 | Calm period ×0.5. Tier 1 skiffs attack the ship. |

---

## 6. How combat ties into the rest of the game

### 6.1 Mining

- Scavengers go after mining drones first. That gives combat drones and weapon batteries a job from the
  start.
- Mining drones **flee to the ship** on their own when a hostile is within 40 km. They resume their job
  when it is safe. This is a new `Drone.State.EVADING`.
- Wrecks are **mining targets**. Each wreck is a `TargetInfo` with deposits of a new ore,
  `ORE_SALVAGE` ("SALVAGED ALLOY"). It refines into FE, AL, TI and CU, with a chance of rarer elements
  from frontier hulls. Mining drones already know how to mine it, so no new drone type is needed.

### 6.2 Building, factories and logistics

- **WEAPON_BATTERY**: 3,000 hull. It gets **4 weapon slots** that the player fits from the hangar, using
  the same `FittingOverlay` panel generalised to structures. It fires on its own at hostiles in range,
  using the tier 3 accuracy profile (a well-made turret).
- **SHIELD_ARRAY**: a 6,000 HP shield that regenerates 40 per second. It covers every structure within
  60 km. Damage to anything inside goes to the array's shield first. The existing bubble render becomes
  real.
- Other structures have hull too: station 8,000, factory 5,000, storage 5,000.
- **Logistics:** factories can build the new combat items: REPAIR KIT, `ORE_SALVAGE` refining and
  (optionally) ammunition. This gives the production chains new demand.
- **New blueprints:** `BP_REPAIR_KIT` and blueprints for weapon and shield mods. Mk I mods can be bought
  at stations as today. **Mk II and Mk III blueprints drop only from tier 4 and 5 kills and outposts**,
  as in the crafting roadmap.

### 6.3 Economy and loot

| Source | Reward |
|---|---|
| Kill in core (Federation bounty) | Credits: skiff 400, raider 1,200, gunboat 2,000 |
| Any wreck | `ORE_SALVAGE` 10 to 120 units by hull. **Cargo stolen from the player is returned in full.** |
| Mod drop | 15% chance at tier 1, up to 40% at tier 5, of one of the hull's fitted mods |
| Blueprint drop | 1% from tier 4 kills, 3% from tier 5 kills, guaranteed from outposts and warlords |
| Outpost | Big salvage, credits, blueprint |

Loot within 15 km is **pulled to the ship automatically** (a tractor), with no clicking on each item. Salvage
still has to be mined, which ties combat back into mining.

**Ammunition?** Free energy weapons against kinetic and explosive weapons that use ammunition would create
factory demand, but it adds supply micromanagement. Recommendation: **no ammunition in the first
version.** Phase 7 can add missile and torpedo ammunition only, as a factory product. **(Q)**

### 6.4 HUD

- **Ship status:** shield and hull bars by the tank gauges. The bars flash red when hit and show a "REGEN"
  tick when the shield is recharging.
- **Target panel:** the locked target's name, faction, hull class, shield and hull bars, distance, and the
  hit chance per weapon (a small % next to each weapon icon). Showing hit chance makes tracking
  understandable.
- **Hostile markers:** red brackets in the world, and arrows at the screen edge for hostiles off-screen.
  Tier 3 and above squads show a role glyph (tackle, gunboat).
- **Threat banner** *(as built since 921cc1d: one status, CALM, HOSTILE ACTIVITY LIKELY or SYSTEM UNDER ATTACK, from
  `SystemAlert`; heat is not shown)* at the top of the screen: "SOL: SECURE • CALM", "TEIDE: LOW RISK • HEAT 34", then
  "RAID INBOUND 01:12 ▶ FROM <direction>" with a marker on the minimap and on the system edge.
- **Object list:** a new **HOSTILES** tab in `ObjectListTab`, sorted by distance.
- **Galaxy map:** each system is coloured by tier, with a heat bar. The jump dialog states the tier. *(As built: tier
  labels only, no heat bar since 921cc1d, and there is no jump dialog: a click jumps at once. See
  `docs/game-review-roadmap.md` phase 7.)*
- **Combat log:** short status lines ("RAIDER DESTROYED +1,200 CR", "DRONE #3 DISABLED").
- **Fitting panel:** the "(COMBAT SOON)" text is replaced by **DPS** and **EHP** (effective HP).

### 6.5 Rendering

All of this reuses `FxBatch` and the mining effects pipeline:
- **Lasers:** a ribbon from the turret to the target with a short fade (the pulse laser flashes; the beam
  laser is a sustained ribbon).
- **Autocannon:** tracer sprites. **Railgun:** a bright, thin ribbon and a muzzle flash.
- **Missiles and torpedoes:** small meshes with smoke trails (the `MiningParticle` smoke) and an explosion
  burst (sparks, smoke and debris, already written for mining).
- **Shield hits:** a hit ripple in `shield.frag` (new `uHitDir` and `uHitTime` uniforms). **Hull hits:**
  sparks.
- **Hostile meshes:** procedural, as in `DroneMeshFactory`: 7 hulls with faction colours (scavenger
  rust, syndicate crimson, void violet).
- Bloom (`BloomRenderer`) already gives the glow.

---

## 7. Losses, death and edge cases

### 7.1 The player's ship

Zero hull gives a new `Peril.DISABLED` state, using the existing rescue screen and tow:
- The **rescue fee is 25% of credits** (lower than the 50% for being stranded, because combat losses
  already hurt). Before company rank 2 it is **at most 5,000 CR**, and station repairs cost 2 CR a hull point
  instead of 5 (`survival.newcomer` in `items.yaml`, game review phase 7).
- **CALL FOR TOW**, on the ship card, is the tow you ask for before things go wrong: anywhere not under
  attack, for the stranded rescue's 50% of credits, but the cargo stays aboard and the hydrogen tank is filled.
  It asks for a second click within 10 seconds. Being towed this way does not give the system a grace
  period, because nothing went wrong there.
- **Where a tow goes** (every tow and rescue, game review phase 9, `ship.TowDestination`): the nearest
  working player base station in the system; else the nearest station there; from a system with neither,
  a player base station in another system; else Sol.
- Cargo that would be forfeited (ORE, ELEMENT, SUBCOMPONENT) is **left as the player's own wreck at the
  site**, recoverable for 60 minutes of play. It is marked on the map. In tier 1 and 2 systems hostiles do
  not loot it. At tier 3 and above they might.
- **Fitted mods are kept.** At tier 4 and 5, one random fitted mod is destroyed. **(Q)**
- Hull is repaired to 25% after the tow. Repairing the rest costs credits at the station.
- That system gets a **10-minute grace period** after a rescue, so a death cannot snowball (RimWorld's
  adaptation idea).

### 7.2 Drones

- Each drone has HP: mining 200, builder 250, logistics 400, combat 500 hull plus 200 shield.
- At **tiers 1 to 3 a drone at zero HP is DISABLED**: it drifts, can be recalled by flying within 5 km, and
  needs a repair (credits at a station, or a repair kit). At **tiers 4 and 5 it is destroyed**, and drones
  cost 64,000 to 140,000 credits (mining and builder drones 64,000 since game review phase 11), so that is
  the frontier's real risk. **(Q)**
- **Combat drones** get orders: GUARD SHIP (orbit the ship at 8 km and engage hostiles that attack it or
  the fleet), ATTACK MY TARGET, DEFEND STRUCTURE or MINING SITE, and STOP. They use the tier 3 profile.
  Combat drone DPS is about 30 (an internal autocannon at Mk I).

### 7.3 Structures

- At zero hull a structure goes **OFFLINE**: factories stop, batteries stop firing and storage stops
  accepting goods. It is **never deleted**. Raiders may take up to 20% of its inventory.
- **Repair:** assign builder drones to it. It needs **25% of its build materials** for a full repair, and
  `MaterialsPanel` already lists them. This reuses the proto-structure delivery flow, with `proto` replaced
  by a `repairRemaining` map.

### 7.4 Bounded penalties at a glance

| Lost | Tier 1 to 2 | Tier 3 | Tier 4 to 5 |
|---|---|---|---|
| Ship | 25% credits, cargo left in a wreck (safe) | Wreck may be looted | Plus 1 mod destroyed |
| Drone | Disabled, recoverable | Disabled | Destroyed |
| Structure | Offline, 25% materials to repair, up to 20% of inventory stolen | Same | Same |

### 7.5 Off-screen systems

Drones already freeze off-screen, so the plan matches that. **No events happen in systems the player is
not in.** Heat still decays there, and structures there cannot be harmed. A raid with a countdown running
**pauses** if the player jumps out, and resumes on return. Once the background simulation in
`roadmap-background-simulation.md` exists, a later phase can add distress calls: an off-screen raid gives
the player 3 minutes of play to respond, and with no response the defences are resolved on paper (battery
DPS against the raid's budget), with the same bounded penalties. **(Q)**

### 7.6 Edge cases (recommended rules)

- **Player inside a station menu** (market, refinery or factory window): the world keeps running, as it
  does today, but **no new event starts while a full-screen menu is open**, and a raid warning is shown
  on the menu.
- **Jumping out mid-fight:** allowed unless scrambled. Hostiles despawn. An unfinished raid comes back on
  return with its leftover budget.
- **Save and load mid-fight:** live hostiles, projectiles at rest, and wrecks are saved (9.2), so reloading
  is not a free escape.
- **Hostiles and bodies:** steering keeps them clear of planets and stars. Spawn points are checked against
  `BodyClearance`.
- **Hostiles near a station:** in core systems, NPC stations have their own guns (2 Mk I batteries). A
  station is a safe harbour, but only inside 25 km.
- **Gates:** hostiles cannot follow the player through a gate or jump.
- **Calm-period clock:** it counts only unpaused play, so it is not consumed at the title screen or in
  menus.
- **Old saves:** they start with `playSeconds = 0`, so they get the calm period too, which is fine. HP is
  saved as **damage** (0 = undamaged), so old saves load at full health.
- **Too many objects:** at most 24 hostiles and 256 projectiles per system, pooled. A budget that would go
  over the limit buys fewer, stronger hulls.
- **Friendly fire:** none. Turrets do not hit the player's own assets.
- **Peaceful difficulty:** outposts still exist (opt-in), and nothing ever attacks first.

---

## 8. Config (`items.yaml`)

All of this goes in `items.yaml`, as the project does today. If the file grows too long, the `combat:`
section could move to its own `combat.yaml`. **(Q)**

```yaml
# New fields on existing weapon mods (defaults keep old configs working):
mods:
  PULSE_LASER:   { ..., damageType: ENERGY,    tracking: 0.9 }
  BEAM_LASER:    { ..., damageType: ENERGY,    tracking: 0.5 }
  AUTOCANNON:    { ..., damageType: KINETIC,   tracking: 1.2 }
  RAILGUN:       { ..., damageType: KINETIC,   tracking: 0.25 }
  MISSILE_POD:   { ..., damageType: EXPLOSIVE, projectileSpeed: 60, blastRadius: 4 }
  TORPEDO_BAY:   { ..., damageType: EXPLOSIVE, projectileSpeed: 30, blastRadius: 12 }
  HULL_PLATING:  { ..., kineticResist: 0.15 }

combat:
  calmMinutes: 40
  firstContactMinutes: 90      # first contact happens by now even with no weapon fitted
  rampHours: 6
  shieldRegenDelay: 4.0        # seconds without damage before the shield recharges
  lockSeconds: 1.0
  massLockKm: 30
  tractorKm: 15
  repairCreditsPerHp: 5
  damage:                      # multiplier against [shield, hull]
    ENERGY:    [1.25, 0.80]
    KINETIC:   [0.80, 1.25]
    EXPLOSIVE: [1.00, 1.00]
  death:
    creditsShare: 0.25
    wreckMinutes: 60
    graceMinutes: 10
  heat:
    perOreUnit: 0.02
    factoryPerMinute: 0.5
    decayPerHour: 10
    floor: { PLAYER_STATION: 10, ORBITAL_FACTORY: 8, STORAGE_DEPOT: 5, WEAPON_BATTERY: 0, SHIELD_ARRAY: 0 }
    floorCap: 40
  difficulty: { PEACEFUL: 0, RELAXED: 0.5, STANDARD: 1.0, BRUTAL: 1.6 }
  tiers:
    1: { label: SECURE,     base: 20,  cap: 40,  intervalMin: 14, gapMin: 6,   ai: { reaction: 1.5, accuracy: 0.55, lead: 0.0, flee: 0.50, brain: FSM } }
    2: { label: LOW RISK,   base: 45,  cap: 90,  intervalMin: 10, gapMin: 4,   ai: { reaction: 1.1, accuracy: 0.65, lead: 0.3, flee: 0.35, brain: FSM } }
    3: { label: CONTESTED,  base: 90,  cap: 180, intervalMin: 8,  gapMin: 3,   ai: { reaction: 0.8, accuracy: 0.75, lead: 0.6, flee: 0.25, brain: UTILITY } }
    4: { label: DANGEROUS,  base: 160, cap: 320, intervalMin: 6,  gapMin: 2.5, ai: { reaction: 0.5, accuracy: 0.85, lead: 0.85, flee: 0.0, brain: SQUAD } }
    5: { label: LAWLESS,    base: 260, cap: 520, intervalMin: 5,  gapMin: 2,   ai: { reaction: 0.3, accuracy: 0.92, lead: 0.95, flee: 0.0, brain: SQUAD } }
  systemTiers: { SOL: 1, CENTAURI: 1, SIRIUS: 1, PROCYON: 1, TEIDE: 2, TAU_CETI: 2, VEGA: 2,
                 SIRIUS_B: 3, ALDEBARAN: 3, PROXIMA: 3, BETELGEUSE: 3, EPSILON: 4, RIGEL: 4,
                 ZETA_PUPPIS: 5, CRAB: 5, WR104: 5 }
  factions:
    SCAVENGERS: { name: "BELT SCAVENGERS",   tiers: [1, 3], color: [0.78, 0.46, 0.22], hulls: [SKIFF, RAIDER] }
    SYNDICATE:  { name: "CRIMSON SYNDICATE", tiers: [2, 4], color: [0.86, 0.16, 0.22], hulls: [RAIDER, GUNBOAT, BOMBER] }
    VOID:       { name: "VOID COLLECTIVE",   tiers: [4, 5], color: [0.62, 0.30, 0.96], hulls: [INTERCEPTOR, GUNBOAT, CARRIER, WARLORD] }
  hulls:
    SKIFF:  { cost: 10, signature: 2.0, shield: 0,   hull: 300, speed: 26, turn: 6.0, fit: [MOD_AUTOCANNON], bounty: 400, salvage: 10 }
    RAIDER: { cost: 25, signature: 3.0, shield: 200, hull: 600, speed: 22, turn: 5.0, fit: [MOD_AUTOCANNON, MOD_PULSE_LASER], bounty: 1200, salvage: 25 }
    # ... GUNBOAT, BOMBER, INTERCEPTOR, CARRIER, WARLORD as in section 3.2
  drones:                       # HP for the player's drones, by key
    MINING: 200
    BUILDER: 250
    LOGISTICS: 400
    COMBAT: { hull: 500, shield: 200, dps: 30, range: 30 }
  structures:                   # hull, and the extra slots for defence structures
    PLAYER_STATION: 8000
    ORBITAL_FACTORY: 5000
    STORAGE_DEPOT: 5000
    WEAPON_BATTERY: { hull: 3000, weaponSlots: 4 }
    SHIELD_ARRAY:   { hull: 2000, shield: 6000, regen: 40, radiusKm: 60 }
    repairShare: 0.25

ores:
  SALVAGE: { name: "SALVAGED ALLOY", code: "SAL", yields: [FE, AL, TI, CU] }

goods:
  REPAIR_KIT: { name: "HULL REPAIR KIT", code: "RPR-K", category: SUBCOMPONENT, massKg: 8, volumeM3: 1.5 }
```

Unit tests for `CombatConfigLoader` cover missing fields falling back to their defaults, unknown hull and
mod ids being rejected, and tier lookups.

---

## 9. Code structure and saves

### 9.1 New classes

These are small and single-purpose, to keep CodeScene at 9.0 or above.

| Class | Job | Tested? |
|---|---|---|
| `DamageType` (enum), `DamageModel` | Multipliers, resists, hit chance, explosive size scaling. Pure functions. | yes |
| `Hitpoints` | Shield and hull values, regen delay, `apply(damage, type)`, `repair` | yes |
| `WeaponMount` | Cooldown, plus the stats read from a `ModSpec` | yes |
| `Gunnery` | Fires mounts at a target, resolves hits, creates projectiles | yes |
| `Projectile`, `ProjectileField` | Homing, expiry, pooled storage | yes |
| `Hostile` | NPC ship state: hull template, faction, steering, `Hitpoints`, mounts | — |
| `HullTemplate`, `Faction`, `AiProfile`, `CombatRules` | Config records | loader tests |
| `AiBrain` (interface), `FsmBrain`, `UtilityBrain`, `SquadTactics` | Decisions | yes, on scripted situations |
| `Steering` | Seek, orbit, kite, separate, avoid | yes |
| `ThreatDirector`, `EncounterBudget`, `SystemHeat`, `PlayClock` | Pacing | **yes, the most important tests** |
| `CombatController` | Per-frame glue, called from `Simulation.updateWorld` after `DroneController` | — |
| `CombatDroneController`, drone `EVADING` | Drone orders | yes |
| `StructureDefense` | Batteries, shield array coverage, offline and repair | yes |
| `Wreck`, `WreckField` | Salvage targets, the player's own wreck, expiry | yes |
| `CombatFx` | Builds the `FxBatch` geometry for weapons and explosions | — |
| `HostileMeshFactory` | Procedural hostile hull meshes | — |
| `CombatHud`, `ThreatBanner`, `TargetPanel` | HUD pieces, kept out of `HudOverlay` (800 lines already) | — |

Existing classes that change: `Ship` (holds `Hitpoints` and mounts), `ShipFitting` (DPS and EHP helpers),
`ModSpec` (new stats), `Drone` (HP and `EVADING`), `PlayerStructure` (`Hitpoints`, an `EquipmentFitting`
for batteries, offline state), `Peril` (+DISABLED), `SurvivalController` (combat rescue), `GalaxyMap` or
`StarSystem` (tier lookup), `ObjectListTab` (+HOSTILES), `FittingOverlay` (DPS and EHP, structure
fitting), `SceneRenderer` (hostiles, shield ripple), `PlayerSettings` (difficulty), `Simulation` (one new
call).

### 9.2 Save changes (`save_game.proto`)

HP is stored as **damage taken**, so the protobuf default of 0 means "undamaged" and old saves load at full
health.

```proto
message SaveGame {
  ...
  CombatState combat = 15;
}
message CombatState {
  double play_seconds = 1;
  map<string, double> system_heat = 2;          // system id -> heat
  map<string, double> next_event_seconds = 3;   // system id -> play time of the next event
  map<string, double> grace_until = 4;
  PendingEvent pending = 5;                     // a raid whose countdown is running
  repeated HostileState hostiles = 6;           // the current system only
  repeated WreckState wrecks = 7;               // all systems (they expire)
  map<string, double> outpost_respawn_at = 8;
  bool first_contact_done = 9;
}
message HostileState {
  string hull = 1;
  string faction = 2;
  float x = 3;
  float z = 4;
  float yaw = 5;
  float shield_damage = 6;
  float hull_damage = 7;
  string state = 8;
  map<string, int32> stolen = 9;
}
message WreckState {
  string id = 1;
  string system_id = 2;
  float x = 3;
  float z = 4;
  int32 salvage_units = 5;
  InventoryState contents = 6;
  bool player_wreck = 7;
  double expires_at = 8;
}
message PendingEvent {
  string system_id = 1;
  string kind = 2;
  double fires_at = 3;
  float budget = 4;
  float dir_x = 5;
  float dir_z = 6;
}
// ShipState
float shield_damage = 7;
float hull_damage = 8;
// DeployedDroneState
float hull_damage = 29;
bool disabled = 30;
string combat_order = 31;
string guard_target_id = 32;
// PlayerStructureState
float hull_damage = 10;
float shield_damage = 11;
repeated FittedModState fitted_mods = 12;
bool offline = 13;
map<string, int32> repair_remaining = 14;
```

Difficulty is a player setting, in `PlayerSettings`, not in the save. **(Q)**

---

## 10. Phased delivery

Each phase can be shipped and played on its own. Every phase ends with unit tests written (not run, per
the project rules) and every touched class at CodeScene 9.0 or above.

| # | Phase | What the player gets | Main classes |
|---|---|---|---|
| **1** | **Foundations** | Shield and hull bars on the HUD. Station repair. DPS and EHP in fitting (replacing "COMBAT SOON"). System tiers shown on the galaxy map. Play clock. Saving damage and the clock. | `DamageModel`, `Hitpoints`, `PlayClock`, `CombatRules` and its loader, tier lookup, proto fields |
| **2** | **Guns and a target dummy** | Tab or click to lock. Weapons fire with full effects at a **derelict drone hulk** placed in Sol (a training target that drops salvage). Orbit and keep-at-range autopilot. Missiles and torpedoes. `ORE_SALVAGE`, and wrecks as mining targets. | `WeaponMount`, `Gunnery`, `Projectile*`, `CombatFx`, `Wreck*`, `Autopilot` orders |
| **3** | **First enemy: Belt Scavengers** | Skiffs and raiders (tier 1 and 2 state machine). Calm period, sightings and first contact. Federation bounty. `Peril.DISABLED`, the combat rescue and the player's wreck. A debug key to spawn hostiles. | `Hostile`, `FsmBrain`, `Steering`, `HostileMeshFactory`, `ThreatDirector` (simple timer only), `TargetPanel` |
| **4** | **Drones in combat** | Combat drone orders. Mining drones evade. Drone HP, disabled drones and repair. | `CombatDroneController`, `Drone` changes, `FleetOverlay` buttons |
| **5** | **The threat director** | Heat, wealth, budget, cadence and events (harassment, raid with countdown). Threat banner. Galaxy map heat (both replaced by the `SystemAlert` status in 921cc1d). Difficulty setting. Federation patrols in the core. | `ThreatDirector`, `EncounterBudget`, `SystemHeat`, `ThreatBanner`, `PlayerSettings` |
| **6** | **Defending structures** | Structure HP. Weapon battery fitting and auto-fire. Shield array coverage. Raids on structures. Offline state and builder repair. Repair kits. | `StructureDefense`, `PlayerStructure` changes, structure fitting UI, `BuilderDroneController` repair |
| **7** | **The frontier** | Syndicate and Void. Utility and squad AI. Interceptors that tackle. Carriers. Outposts and warlords. Ambush and tribute events. Mk II blueprint drops. | `UtilityBrain`, `SquadTactics`, outposts, drop tables |
| **8** | **Stretch** | Point defence. Ammunition hooks (switched off). Light distress calls settled on paper. One visible "adaptive" Void rule. Placeholder sound effects with distance falloff. | `PointDefence`, `Magazine`, `DistressCalls`, `PaperFight`, `SoundMixer`, `CombatSounds` |

Phases 1 to 3 (about 3 sessions) give the first fun, playable loop. Phase 5 is the one that delivers the
user's "calm, then a slow ramp" request, and it should get a dedicated tuning pass.

**Tuning checks to play through after phase 5:**
- In SOL with no weapons, nothing attacks the player for 40 minutes.
- A starter fit (pulse laser and `SHD-1`) beats a first-contact pair of skiffs while keeping more than 50%
  of its EHP.
- In tier 1 after 6 hours, events come about every 14 minutes and are never more than 4 skiffs. *(As built: every
  3 to 10 minutes after the last fight in tier 1, 20 to 60 minutes in Sol.)*
- A Mk I fit that jumps into a tier 5 system dies within 2 minutes, or escapes with the afterburner if
  it reacts quickly.

---

## 11. Risks

- **Tuning is the real work.** Every number lives in config, a debug overlay shows heat, budget and the
  next event time, and a debug key spawns events.
- **`HudOverlay` and `SceneRenderer` are already large.** Combat HUD and rendering go in new classes,
  not into those two.
- **Performance:** projectiles and hostiles are pooled, with the limits in 7.6. Hostiles reuse the
  instanced drawing that drones use.
- **Feeling punished for building:** defences add no heat, structures count at 50% in wealth, and there is
  a cap per tier, so building up never feels punished.

---

## 12. What this plan does not include

There is no multiplayer, no reputation system with NPC factions beyond tribute and bounties, no player
capital ships or new player hulls (the player keeps the one corvette), no manual aiming, no boarding,
and no learning AI (it is a stretch phase).

---

## 13. Open questions for the user

1. **Pause:** allow orders while paused (FTL-style tactical pause)? *Recommended: yes. It suits the
   isometric view and helps players who are not quick on the keys.*
2. **Calm length:** 40 minutes of calm, with first contact waiting for a fitted weapon or combat drone
   (or 90 minutes). Too long or too short?
3. **Drone losses:** disabled at tiers 1 to 3, destroyed at tiers 4 and 5? Drones cost 128,000, so
   destroyed drones in the frontier are a real risk. Alternatives: always disabled, or drone insurance.
4. **Death penalty:** 25% of credits, cargo left in a recoverable wreck, and one mod destroyed at tiers 4
   and 5. Harsher, softer, or the same as being stranded?
5. **Off-screen threats:** freeze threats off-screen (recommended for now, consistent with drones), or
   should structures in other systems be at risk before the background simulation exists?
6. **Ammunition:** none in the first version (recommended), or ammunition for kinetic and missile weapons
   as a factory product from the start?
7. **Tribute demands** from the Syndicate (pay or get raided): fun choice or annoying interruption?
8. **System tiers:** are the tier assignments in 4.1 right? Should any core system (for example PROCYON,
   on the edge) be tier 2?
9. **Config location:** one `combat:` section in `items.yaml`, or a separate `combat.yaml`?
10. **Federation patrols:** should the core have friendly patrols that answer raids (safer core, and they
    can steal kills), or should the player defend alone?
11. **Where to start:** begin phase 1 as soon as the plan is approved?
