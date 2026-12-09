# SpaceINC Roadmap: Hostile NPC & Faction AI

This document outlines the AI architecture for hostile NPCs and factions, scaling from simple, predictable enemies in Core/base systems to coordinated, tactical fleets in advanced frontier systems.

**Status (2026-12-09, commit 921cc1d): superseded by `docs/combat-plan.md`, which is what was built. The rest of this document is the original design.**

What was built, and where it differs from this design:
- **Brains.** FSM, utility and squad brains, steering, and tactics are in `combat.hostiles`: `Hostile`, `HostileBrain`, `HostileSteering`, `HostileTactics`, `HostileGuns`. They take the place of `FactionDirector`, `AiBrain`, `NpcShip` and `AiPilot`. The tier profiles are `HostileRules.AiProfile`, set by `hostiles.profiles` in `items.yaml`.
- **Director.** `combat.threat.ThreatDirector` paces the encounters.
- **Factions** live in `items.yaml` `hostiles.factions` (SCAVENGERS, SYNDICATE, VOID), not in a `factions.yaml`. The Federation is not a hostile faction; it answers raids as `FederationPatrol`. The FRIENDLY, NEUTRAL and HOSTILE stances are not used. Standing with factions is the story layer's reputation (`story.yaml`).
- **Section 4 (adaptive AI) is not built as written.** There is no `PlayerCombatProfile`, no `FactionIntelState`, and no UCB1 or EMA. What exists is one rule (`defence.adaptive` in `items.yaml`): each time the player jumps away from Void ships counts as an escape, and Void squads bring an extra interceptor for every 2 escapes, up to 3.
- **§4.3 player feedback.** The "ADAPTING" threat line was removed in 921cc1d, along with the heat display. It is back as a status line on arrival when an escape earns the Void another interceptor ("VOID COLLECTIVE ADAPTING: +N INTERCEPTORS", `ThreatDirector.noteDeparture`). The `VOID_ADAPTING` story event (`story.StoryWatch`) still raises an occasional comms line.

---

## 1. Recommended AI Architecture (Pure Java, Data-Driven)

Rather than heavy external ML frameworks, SpaceINC is best served by a **3-layer hybrid of Finite State Machines / Behavior Trees + Utility Scoring + Steering Behaviors**, parameterized by YAML configs:

1. **Layer 1 — Faction & System Director (`FactionDirector`)**
   - Runs at the star-system level using `GalaxyMap.SystemNode` (`isCoreFederation`, `threatLevel` 1–5).
   - Spawns patrols, ambient traffic, or ambush waves, manages faction reputation/aggro, and handles backup calls.
2. **Layer 2 — Tactical Brain (`AiBrain`)**
   - Evaluates what the ship should do next on a configurable tick (`reactionSec`):
     - **Low-tier ships** use a simple **Finite State Machine** (`PATROL -> CHASE -> FIRE -> FLEE`).
     - **High-tier ships** use a **Utility Scorer** (or Behavior Tree) that scores actions (`ORBIT_STRAFE`, `KITE_MAX_RANGE`, `FLANK`, `FOCUS_WEAKEST`, `RETREAT_RECHARGE`, `CALL_BACKUP`) based on shield %, hull %, weapon range, and squad role.
3. **Layer 3 — Steering & Gunnery (`AiPilot` / `AiGunnery`)**
   - Reuses the same physics/flight model as `Ship` (`seek`, `arrive`, `orbit`, `evade`, `separate` from allies, `avoid` planets/stations).
   - Predictive lead aiming (`leadAccuracy` from `0.0` to `1.0`) and weapon-range management.

---

## 2. Scaling AI From Base Systems to Advanced Systems

All NPCs share the same `NpcShip` + `EquipmentFitting` + `AiBrain` classes, but their behavior is driven by an **`AiProfile`** (Tier 1–5):

### Tier 1 — Base / Core Systems (*Simple & "Dumb" Scavengers*)
- **Brain:** Basic FSM (`PATROL -> CHASE -> FIRE`).
- **Aiming:** `leadAccuracy = 0.0` (shoots at current position, so moving/boosting ships easily dodge).
- **Flight:** Flies straight at target ("jousting") or parks at fixed range without strafing.
- **Awareness:** Slow reaction (`1.0–1.5s`), tunnel vision on first target, ignores incoming fire, never retreats to recharge shields, no squad coordination.

### Tier 2–3 — Contested Systems (*Corsairs & Mercenaries*)
- **Brain:** Utility scoring with basic self-preservation.
- **Aiming:** Partial predictive lead (`leadAccuracy = 0.45–0.70`).
- **Flight:** Orbits target at preferred weapon range instead of sitting still.
- **Awareness:** Evaluates whether to engage drones, player ship, or unguarded structures; breaks off to regen shields below `20%` HP.

### Tier 4–5 — Advanced Frontier Systems (*Elite Syndicate / Faction Fleets*)
- **Brain:** Full Utility AI + Squad Coordination.
- **Aiming:** High-precision lead aiming (`leadAccuracy = 0.90–0.98`) + target switching to punish low-shield targets.
- **Flight:** Evasive jinking when targeted, flanking offsets (avoiding clumping via separation steering), and kiting for long-range railgun/missile ships.
- **Squad Roles:**
  - **Interceptor:** High-speed afterburner tackle/orbiting close.
  - **Brawler:** Heavy shield generator + booster (renders the shield bubble shader), draws fire.
  - **Artillery:** Railguns/torpedoes, kites at max range.
  - **Carrier:** Deploys hostile Combat Drones.
- **Tactics:** Calls nearby patrols for reinforcement and retreats out of weapon range to recharge shields before re-engaging.

---

## 3. Factions & Shared Ship Fitting (planned as `config/factions.yaml`; built in `items.yaml` `hostiles.factions`)
- Define factions (`CORE_FEDERATION`, `BELT_SCAVENGERS`, `CRIMSON_SYNDICATE`, `VOID_COLLECTIVE`) with:
  - Default stance (`FRIENDLY`, `NEUTRAL`, `HOSTILE`) and player reputation thresholds.
  - Patrol system tiers and ship hull templates.
- **Shared `EquipmentFitting`:** NPC ships use the same `ModSpec` items from `items.yaml` (weapons, shields with the shield bubble shader, propulsion, utility), making enemy capabilities transparent and consistent with player gear.

---

## 4. Adaptive & Learning AI (Advanced Systems)

In Tier 4–5 frontier systems, advanced factions go beyond static utility weights by tracking player habits and adapting both **mid-fight** and **across encounters**.

### 4.1 Player Strategy Telemetry (`PlayerCombatProfile`)
Each advanced faction maintains an exponential moving average (EMA) profile of how the player fights:
- **Range & Mobility:** Preferred combat distance, average speed, afterburner usage frequency.
- **Fitting & Defense Bias:** Shield vs. hull emphasis, dominant weapon types (energy vs. kinetic vs. missiles).
- **Force Multipliers:** Combat drone usage rate, reliance on station/turret cover, and retreat thresholds.

### 4.2 Two-Speed Adaptation Loops
1. **Fast Loop — In-Encounter Tactical Adaptation (Bandit / Reward Feedback):**
   - Squads track damage dealt vs. damage taken per tactic (`FLANK`, `RUSH_TACKLE`, `KITE_MAX_RANGE`, `FOCUS_DRONES`).
   - Using lightweight **UCB1 / EMA reward updates**, squads shift utility weights mid-battle — e.g., abandoning close-range rushes if the player out-kites them, or switching to anti-drone focus if drones are dealing most of the damage.
2. **Slow Loop — Faction Counter-Doctrine & Loadout Adaptation (Across Encounters):**
   - Persisted in `SaveGame` (`FactionIntelState`) so advanced factions remember your tactics across sessions.
   - Between encounters, the `FactionDirector` adjusts spawned squad compositions and `EquipmentFitting` loadouts:
     - **Long-range kiter:** Spawns faster `MOD_AFTERBURNER` / `MOD_RCS_GYROS` interceptors and long-range `MOD_RAILGUN` escorts.
     - **Heavy shield tank:** Emphasizes high-burst alpha weapons and coordinated focus fire.
     - **Drone swarm:** Adds rapid-tracking `MOD_PULSE_LASER` / `MOD_AUTOCANNON` screeners prioritized against drones.
     - **Turret/station camper:** Sends long-range siege ships or raids unguarded mining belts instead of assaulting turrets head-on.

### 4.3 Design Guardrails
- **EMA Decay:** If the player refits and changes strategy, old faction intel gradually decays so counter-play stays rewarding rather than permanent hard-counters.
- **Player Feedback:** Surface subtle status/intel messages (e.g. `SYNDICATE ADAPTING: INTERCEPTOR WING DISPATCHED`) so the player can see the AI reacting to their playstyle.
