# LEDGER's Tips and Alerts: Plan

Status: built so far are the hostile, oxygen and hydrogen alerts (step 1 below), the idle-drone alerts, the tips engine with the *LEDGER tips* setting (step 2), the two-drone lesson (step 3), and every ★ tip: recycler, second mining drone, ore scanner, cargo pod, salvaging, drop-off point and jump gates (step 4), and the refining tip (game review phase 5). The xenon and hull alerts came with game review phase 7: xenon under 2 units in a system with no jump gate, and the hull under 30%, each said once each time it falls under (`SupplyWatch`). Not built yet: the *Spoken alerts* setting and the unstarred tips. This adds short, unprompted monologues from LEDGER. They come at moments when one piece of advice is worth giving. It also adds spoken alerts for hostiles and low fuel.

There are two kinds:

- **Tips**: said once a game, when the player could do something useful they may not know about, such as buying the atmospheric recycler. Some tips lead into a **lesson**: a short tour on the existing tour engine (`story.Tours`) that walks through a skill step by step.
- **Alerts**: said every time something dangerous happens, with a cooldown so they don't nag, such as hostiles entering the system or low oxygen.

## What LEDGER says today, and the gaps

| Situation | Today | Gap |
|---|---|---|
| First scavenger contact | LEDGER line (`FIRST_CONTACT`) | none |
| Lone skiff after a drone | LEDGER line (`SCAVENGERS_SIGHTED`, 10 min cooldown) | none |
| Raid warning (countdown) | LEDGER line (`RAID_INCOMING`) and alarm | none |
| Raid squad arrives | status text only | **silent** |
| Harassment squad inbound | status text only | **silent** |
| Frontier ambush round the ship | status text only | **silent** |
| Hostile patrol roaming the system | status text only | **silent** |
| Oxygen in the hold under 7 units | red HUD banner | **no voice** |
| Hydrogen running low | nothing until the ship is stranded | **no warning at all** |
| Xenon running low under warp | nothing | **no warning at all** |

So hostiles are only partly covered, oxygen has a banner but no voice, and hydrogen and xenon have no warning.

## Rules for when LEDGER speaks

LEDGER talking too often is worse than LEDGER never talking. These rules apply to all tips:

1. **One tip at a time, and a gap between them.** At least 4 minutes of play between tips (config `tips.gapMinutes`). Alerts ignore the gap, because they are about danger.
2. **Never during a tour.** While a tour is on offer or under way, tips wait. Alerts still speak.
3. **Never in danger.** No tips while hostiles are in the system, the ship is disabled or stranded, under warp, or with the pause menu or galaxy map open.
4. **Once a game.** A tip that has been said is saved and never repeated. Lessons are saved like tours.
5. **Check again just before speaking.** A tip is queued when its condition becomes true, then checked once more before it plays. If the player has already bought the recycler, the tip is dropped.
6. **The player can turn tips off.** A setting, *LEDGER tips: on/off*, in the settings menu. Alerts have their own setting, *Spoken alerts*, because some players want the warnings but not the advice.
7. **Not in the first minutes.** No tips until the induction is over or skipped, so a new player isn't buried in advice.

When two tips are due at once, the one listed first in config wins and the other waits for the gap.

## The two examples asked for

### Atmospheric recycler at 4,000 credits

- **When:** credits reach 4,000, no `MOD_ATMOSPHERIC_RECYCLER` is fitted or held anywhere, and the ship isn't docked in a fight.
- **What it does:** a utility mod that halves oxygen use, so each oxygen unit lasts two minutes instead of one.
- **Where:** the BUY terminal of every system's trade exchange (e.g. SOL TRADE EXCHANGE), for 4,000 credits. Fit it in the fitting window.
- **Draft line:** *"We've reached four thousand credits. That's enough for an atmospheric recycler, which halves how much oxygen you breathe. Every trade exchange sells one. Fit it in a utility slot, and I'll stop doing the maths on how long you've got."*

### A second mining drone, then splitting the drones

**Tip:**
- **When:** the company owns exactly one mining drone (deployed or in a hangar), and credits reach 64,000 (128,000 before game review phase 11), a mining drone's price.
- **Where:** any trade exchange's BUY terminal. The drone goes into that station's hangar, then into the ship's hold to deploy.
- **Draft line:** *"We can afford a second mining drone. Two drones mine twice as much ore, which is how growth works, according to the brochure. Trade exchanges sell them."*

**Lesson** (a short tour, *Running two drones*):
- **When it's offered:** two or more mining drones are deployed in the same system.
- **Why it's needed:** fleet orders go to the *selected* drones, or to every drone if none is selected (`FleetCommand.ordered`). A player who never selects one sends every drone to the same rock.

| Step | Goal | What LEDGER says, roughly |
|---|---|---|
| 1. Open the fleet window | `WINDOW_OPEN FLEET` | Open the fleet window. It lists every drone we own here. |
| 2. Select one drone | new `DRONES_SELECTED 1` | Click one drone on the roster to select it. Orders now go to it alone. |
| 3. Lock an asteroid | `TARGET_LOCKED` (an asteroid) | Lock onto an asteroid with ore. |
| 4. Assign it | new `MINERS_SPLIT` partly done | On the targets page, pick the locked asteroid. Only the selected drone goes. |
| 5. Select the other drone | `DRONES_SELECTED 1`, a different one | Now select the other drone, and deselect the first. |
| 6. Send it elsewhere | new `MINERS_SPLIT` (miners on 2+ different targets) | Pick a different asteroid, or a planet's ore. Two drones, two sources. |

New goal kinds needed: `DRONES_SELECTED` (how many drones are selected in the fleet window) and `MINERS_SPLIT` (mining drones assigned to at least N different targets).

## Alerts to add

All alerts go out through comms as LEDGER, with a cooldown, and also appear in the comms log.

| Alert | When | Cooldown | Notes |
|---|---|---|---|
| **Hostiles inbound** | Any squad enters the system: harassment, raid launch, ambush, patrol. New `HOSTILES_INBOUND` event, raised next to each `s.setStatus(... INBOUND ...)` | 3 min, shared with `RAID_INCOMING` | Lines by kind: a squad, a raid arriving, an ambush ("they were waiting for us"), a patrol ("they're not after us yet, keep clear"). |
| **Oxygen low** | Hold oxygen falls under `lowOxygenUnits` (7), when the HUD banner appears | Once each time it drops under; again under 3 units | Second level: *"Oxygen critical"*. Tells you where to buy oxygen (EL_O, 12 credits at any trade exchange). |
| **Hydrogen low** | Tank plus hold hydrogen under a new `lowHydrogenSeconds` of motion, e.g. 25% of a tank | Once each time it drops under | Also needs a HUD banner like oxygen's, since nothing shows it today. Buy EL_H at any trade exchange. |
| **Xenon low** | Warp drive on, with under about 2 systems' worth of xenon | 5 min | *"Xenon's low. If the warp drive stops halfway, it's a long drift home."* |
| **Hull low** | Hull under 30% while hostiles are in the system | 2 min | Suggests breaking off; repair at a station, or with repair kits. |
| **Drone under attack** | A drone takes damage and no alert in the last 2 min | 2 min | Recall it, or send combat drones. Existing `DRONE_DESTROYED` covers a lost drone. |

The raid-arrival case and the warning case share a cooldown, so a raid gets the warning and then one arrival line, not a pile of lines.

## Tips catalogue

These are candidates, grouped by area and ordered roughly by how early a player meets them. **★** marks the suggested first batch: they teach things players may miss and fit existing systems. Each is said once a game.

### Upgrades and purchases

| Tip | When | What LEDGER points out |
|---|---|---|
| ★ Atmospheric recycler | 4,000 credits, none owned | See above |
| ★ Second mining drone | One miner, 64,000 credits | See above, then the lesson |
| ★ Ore scanner | Two or more miners deployed, 2,800 credits, none fitted | +25% ore from every drone trip; trade exchanges sell it |
| Drone telemetry link | Three or more drones, 3,200 credits | Drones fly 25% faster, so more trips an hour |
| ★ Cargo expander | Hold over 90% full for the first time | A bigger hold; or drop ore off at a station hangar instead |
| Shield booster or hull plating | First time the shield is knocked out in a fight | Ways to last longer in a fight |
| Point-defence turret | First time a missile or torpedo hits the ship | Shoots down incoming missiles |
| Repair kits | First time the hull is under 50%, away from a station | Sold at trade exchanges (900 credits); a factory can make them too |
| Refinery mods | First refinery built | Speed, yield and cost mods for refineries |
| Mk II loot | A Mk II mod enters the hold for the first time | Better than the store version and never sold in shops; fit it or sell it high |

### Drones and fleet

| Tip | When | What LEDGER points out |
|---|---|---|
| ★ Salvaging | First wrecks in the system with a miner deployed | Mining drones can salvage wrecks for parts (SALVAGE WRECKS on the targets page) |
| ★ Drop-off point | A miner has been delivering to the ship and the hold is full | Set the drop-off to a station hangar on the DROPOFFS page |
| Combat drones | Third raid or harassment against drones | Combat drones defend the mining drones |
| Logistics drones | A factory has been idle for lack of materials for 5 minutes | A logistics drone keeps it supplied from the hangar |
| Repair drones | A drone is damaged and not repaired for 5 minutes | Repair drones mend drones and structures |
| Recalling drones | Leaving a system with drones deployed, the first time | Drones stay behind and keep working, but can't be ordered from elsewhere |

### Industry

| Tip | When | What LEDGER points out |
|---|---|---|
| ★ Refining | The first sale of raw ore (built in game review phase 5) | Refined ore is worth several times raw; the status line and the Sell page give the real numbers; a station runs up to three refineries |
| Factory idle | An assembler has a blueprint set but no inputs for 3 minutes | What's missing, and that the hangar supplies it |
| Second blueprint | First 100 jobs from one factory | Longer production chains pay more per item |
| Storage depot | First structure finished | Structures can store goods away from stations |

### Travel and exploration

| Tip | When | What LEDGER points out |
|---|---|---|
| ★ Jump gates | First time a jump gate is selected | J to jump; within 30 km of the gate |
| Warp drive | First xenon in the hold, or a warp drive fitted | X toggles warp; it burns xenon |
| Galaxy map | First time the galaxy map is opened | What the colours and tiers mean |
| Frontier prices | First sale in a frontier system | Frontier prices are higher, and so are the risks |

### Factions and threats

| Tip | When | What LEDGER points out |
|---|---|---|
| Factions window | First time a faction's standing band changes | Where to see standing, and what it changes |
| Tribute | First tribute demand, after the Comptroller's line | What paying and refusing each cost |
| Patrol contracts | First Federation patrol contract offered | What a contract does and costs |
| Weapons on hold | Hostiles firing on the ship while weapons are on hold | Weapons are on hold; toggle with the weapons key |

## How it would be built

### Config: `config/tips.yaml`

```yaml
tips:
  gapMinutes: 4
  list:
    - id: recycler
      when: { goal: CREDITS, amount: 4000 }
      unless: { goal: ITEM_OWNED, target: MOD_ATMOSPHERIC_RECYCLER }
      line: { file: vo_ledger_tip_recycler_01, text: "We've reached four thousand credits..." }
    - id: second_miner
      when: { goal: CREDITS, amount: 128000 }
      also: { goal: DRONES_OWNED, target: MINING, amount: 1, exactly: true }
      line: { file: vo_ledger_tip_second_miner_01, text: "We can afford a second mining drone..." }
      lesson: two_miners        # offered later, on its own condition, as a tour in config/tours/
```

Tip conditions reuse `GoalKind`, the same checks the tours use, so the engine and its tests carry over. New goal kinds are only added where nothing fits: `ITEM_OWNED`, `DRONES_OWNED`, `DRONES_SELECTED`, `MINERS_SPLIT`, `HOLD_FULL`, `HULL_BELOW`.

### Code

- **`story.Tips`**: checks conditions every second or so, not every frame. Keeps the said set and the gap timer, applies the rules above, and speaks through `Comms`. It lives in `Story` next to `Tours`.
- **Lessons**: extra tours in `config/tours/`. `Tours` already handles offering one when it is due. A lesson's `offerWhen` would name the tip that comes before it, instead of `after: <tour>`.
- **Alerts**:
  - New `StoryEvent`s (`HOSTILES_INBOUND`, `OXYGEN_LOW`, `OXYGEN_CRITICAL`, `HYDROGEN_LOW`, `XENON_LOW`, `HULL_LOW`, `DRONE_ATTACKED`), with lines in `story.yaml` under `comms.events`. Cooldowns use the pool `cooldownMinutes` that already exists, so the comms system needs no change.
  - Low fuel is watched in a small `story.SupplyWatch`, which raises an event once each time a level crosses its threshold, like `StoryWatch` does for fights.
  - The hydrogen banner joins `SurvivalOverlay`.
- **Save**: the said tips and lesson progress go into the save alongside the tours.
- **Settings**: two toggles, *LEDGER tips* and *Spoken alerts*.
- **Dev console**: `tip <id>` says a tip now, and `resetTips` forgets which were said, for play testing.

### Voice

Every line is recorded in LEDGER's voice, as for the tours, and added to `docs/voice-script.md`. Rough count:
- alerts: about 25 lines (two or three variants each)
- the ★ first batch of 8 tips: 8 lines
- the two-drone lesson: about 15 lines (start, nudge and done lines for 6 steps)
- the remaining catalogue: about 30 more, if all are built

### Tests

- One test per tip condition and its `unless`.
- A test for each rule: the gap, no tips during a tour, no tips in danger, once a game, saved and restored.
- Alert thresholds fire once each time a level drops under, and not again until it rises above.
- The lesson's goals, on the test games, as `TourGoalsTest` does.

## Suggested order

1. **Alerts:** hostiles inbound, oxygen and hydrogen (plus the hydrogen banner). These cover gaps that can kill the player, and they use only the existing event system.
2. **The tips engine** with the recycler and second-drone tips, the two settings and the console commands.
3. **The two-drone lesson.**
4. The rest of the ★ batch, then the catalogue as play testing shows where players get stuck.

## Open questions

- Should a tip also show a line on the objective panel, like the tours do, or only play on comms?
- Should the tips setting default to off on Normal or Hard difficulty?
- Should LEDGER mention the price in tips (*"fifty thousand credits"*), knowing prices may change in balancing and the recordings would then be out of date? An alternative is to say *"we can afford"* without a number.
