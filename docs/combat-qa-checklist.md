# Combat QA checklist

A play-through checklist for the whole combat system (phases 1 to 8), to finish before `dev` is merged to
`main`. Tick each box as it passes. When something fails, note what you saw next to the box; it is the bug
report.

Each item says what to do and what should happen. "Status line" means the message under the HUD.

**Code check (2026-12-11).** Every item was checked against the code, config and tests; no box is ticked,
because that needs play. Items that described the game wrongly have been corrected below (the gauges, the shield
ripple, the railgun flash, sightings, tier 1 raids, the tow wreck, the LIKELY status, BRUTAL, the patrol
contract, structure cards, a disabled drone's repair, the bomber, squads, tribute, distress losses, the tow
grace, the adapting line, how far sound carries, the settings list and settlements). The LIKELY status, BRUTAL, the
bomber, the tow grace, the adapting line and sound distance were then fixed in the game. Items marked *(tested)* are
already proven by a test, so a quick look is enough. What no test covers, and play must: how each weapon and hit
looks and sounds, the alarms, the mix in a big fight, the settings screen, and all of section 13.

---

## 0. Setting up

To make QA faster, put these temporary changes in `src/main/resources/config/items.yaml`. Undo them before the
balance pass (section 13).

| To test | Change | Normal |
|---|---|---|
| Hostiles soon after starting | `hostiles.calmMinutes: 1` | 40 |
| Distress calls soon | `defence.distress.everyMinutes: 2` | 35 |
| Ammunition (section 12) | `defence.ammunition.enabled: true` and a round under `rounds:` | `false` |

Tools in the game:
- The console (`~`): `cheatMode`, then `raid`, brings a raid at once, in any system. F9 no longer does.
- **Settings → DIFFICULTY** steps through PEACEFUL, RELAXED, STANDARD and BRUTAL.
- Save and load from the pause menu. Every section ends with a save/load check, because most combat state is
  saved.

Before you start:
- [ ] The game starts and a new game loads in SOL with no errors in the console.
- [ ] An old save made before the combat work loads without errors. Its ship is at full shield and hull.

---

## 1. Foundations (phase 1)

- [ ] Shield and hull bars show just above the tank gauges, and they are full in a new game. *(tested)*
- [ ] The fitting panel shows **DPS** and **EHP**, and they change when you fit or remove a weapon or a shield
      generator. *(tested)*
- [ ] The galaxy map shows each system's tier, coloured by tier. *(tested)*
- [ ] Docked at a station with a damaged ship, station repair costs credits and restores the ship to full. *(tested)*
- [ ] Shields start recharging a few seconds after the last hit, not during a fight. *(tested)*
- [ ] **Save/load:** the ship's damage and the play clock are the same after loading. *(tested)*

## 2. Guns and targeting (phase 2)

Fly to the training hulk, 45 km beyond the Sol trade exchange.

- [ ] **T** locks the nearest target. Clicking a target also locks it. *(tested)*
- [ ] **G** holds the weapons, and pressing it again frees them. The HUD shows which. *(tested)*
- [ ] **O** orbits the locked target at about 0.9 of the shortest weapon's range. *(tested)*
- [ ] **K** keeps still at about 0.9 of the longest weapon's range. *(tested)*
- [ ] Each kind of weapon looks right when fired:
  - [ ] Pulse laser: a flashing ribbon.
  - [ ] Beam laser: a sustained ribbon.
  - [ ] Autocannon: tracers.
  - [ ] Railgun: a bright, thin ribbon. (Every weapon gets the same small muzzle burst; the railgun has no flash of its own.)
  - [ ] Missile pod and torpedo bay: projectiles with smoke trails, then an explosion.
- [ ] Shots miss more often against a small, fast-crossing target than a big, slow one. *(tested)*
- [ ] Shield hits give blue sparks and hull hits orange ones. (There is no shield ripple.)
- [ ] Destroying the hulk leaves a wreck with `ORE_SALVAGE`. Mining drones can mine it. *(tested)*
- [ ] The hulk comes back about 90 s after it is destroyed. *(tested)*
- [ ] **Save/load:** the wreck is still there with what is left in it. The hulk itself isn't saved, so it
      appears fresh. *(tested)*

## 3. First enemy: Belt Scavengers (phase 3)

Use a new game in SOL, with the shorter calm from section 0.

- [ ] Nothing hostile appears before the calm ends. *(tested)*
- [ ] After the calm, a lone skiff comes in for the drones: the status line reads "SCAVENGER INBOUND <bearing>
      FOR YOUR DRONE AT ...". It does attack the drones, and the ship if provoked or nothing else is left. In SOL
      only one comes before first contact, because each sighting holds off the next for 20 minutes. *(tested)*
- [ ] First contact follows, then harassment and more sightings, 20 to 60 minutes apart in SOL. Tier 1 never
      rolls a raid; use the console `raid` to test one. *(tested)*
- [ ] Skiffs and raiders patrol, chase, attack, flee when hurt, and leave. *(tested)*
- [ ] Kills in the core pay the Federation bounty (the status line shows the credits). *(tested)*
- [ ] **Ship disabled:** let the hull reach zero.
  - [ ] The rescue screen appears and takes 25% of credits. *(tested)*
  - [ ] The ship is towed with its hull repaired to 25%. *(tested)*
  - [ ] Ore, elements (but not oxygen or hydrogen) and sub-components are left in your wreck at the site. It is marked and can be
        recovered for 60 minutes of play. *(tested)*
  - [ ] Fitted mods are kept.
  - [ ] No encounters happen in that system for 10 minutes after the tow. *(tested)*
- [ ] **Before rank 2:** with over 20,000 CR, the disabled panel says "AT MOST 5000" and the tow takes 5,000.
      Station repair costs 2 CR a hull point (5 from rank 2). *(tested)*
- [ ] **CALL FOR TOW** (ship card): the first click names the price and asks again; a second click within
      10 s tows the ship to the nearest station, takes half the credits, keeps the cargo and fills the hydrogen.
      It is grey and refused while the system is under attack. *(tested, apart from the grey button)* Like a
      tow after the hull is lost, it leaves that system alone for 10 minutes and calls off a raid on it. *(tested)*
- [ ] **Tow to a base station:** with a finished base station in the system, every tow (CALL FOR TOW, a
      disabled tow, the stranded rescue) leaves the ship beside it, and the status line names PLAYER BASE
      STATION; an offline one is passed over for the nearest NPC station. From a system with no station,
      the tow jumps to a base station's system before Sol. *(tested)*
- [ ] **Jump confirmation:** clicking a tier 3+ star on the galaxy map, or pressing its number, shows
      "NAME - TIER 3 CONTESTED - JUMP? CLICK OR PRESS AGAIN" and does not jump; the second click or press jumps.
      Tier 1 and 2 stars still jump on one click, unless they are outside the core and there is no spare xenon
      to get back. *(tested)*
- [ ] **Save/load:** hostiles, the threat clock and your wreck all come back. *(tested)*

## 4. Drones in combat (phase 4)

- [ ] A hostile's hits damage a drone and steal a unit of its ore. Killing the thief puts the ore back in the ship's hold. *(tested)*
- [ ] Mining drones fall back to the ship when a raider comes within 40 km, and go back to work after about 3
      safe seconds. *(tested)*
- [ ] **Tiers 1 to 3:** a drone at zero hull is disabled. *(tested)*
  - [ ] It drifts, takes no orders, and can't be recalled. *(tested)*
  - [ ] Flying within 5 km takes it in tow. *(tested)*
  - [ ] Station repair mends it for credits once it is in tow. A disabled drone still drifting is not repaired. *(tested)*
- [ ] **Tiers 4 and 5:** a drone at zero hull is destroyed, along with its cargo. *(tested)*
- [ ] Combat drone orders in fleet command work:
  - [ ] GUARD SHIP (the default): circles the ship at about 8 km. *(tested)*
  - [ ] ATTACK TARGET: attacks the ship's locked target. *(tested)*
  - [ ] DEFEND MINERS: guards the middle of the working mining drones. *(tested)*
  - [ ] STOP. *(tested)*
- [ ] A combat drone shooting a hostile doesn't make that hostile turn on the ship. *(tested)*
- [ ] **Save/load:** drone damage and orders come back. *(tested)* An ATTACK TARGET order loads as GUARD SHIP.

## 5. The threat director (phase 5)

Heat is hidden from the player since 921cc1d. It still sets the size of each encounter, but there is no display
to check it with, so the heat checks are covered by unit tests (`SystemHeat`, `EncounterBudget`), not here.

- [ ] The top-left threat status shows one of three states:
  - [ ] **CALM** (green) during the core's opening calm, and between events when the next one is not due soon. *(tested)*
  - [ ] **HOSTILE ACTIVITY LIKELY** (yellow) while a roaming patrol is about but has not closed in on anything,
        while a raid, tribute demand or ambush is on its way, or when the next event is due within half the
        system's shortest wait (10 minutes in SOL, 90 s in the rest of the core). *(tested)* Raiders, including
        the sighting skiff, always show red.
  - [ ] Outside SOL the status is CALM for most of the time between events, and turns yellow only shortly
        before one. *(tested)*
  - [ ] **SYSTEM UNDER ATTACK** (red) while raiders are here, or a roaming patrol is closing in or attacking. *(tested)*
  - [ ] PEACEFUL difficulty always shows CALM. *(tested)*
- [ ] The galaxy map shows each system's tier label, and no heat bar. *(tested)*
- [ ] **Event timing:** after a fight ends, the next event comes 3 to 10 minutes later in tier 1 (`hostiles`
      `encounterLeastMinutes` / `encounterMinutes` by tier), and 20 to 60 minutes later in SOL (`systemWaits`). *(tested)*
- [ ] **SOL's floor after a jump:** fight in SOL, jump out, and jump back within a few minutes. No event comes
      until 20 minutes after the fight ended. *(tested)*
- [ ] **Heat warning:** mine hard in one system (no console command sets heat). Once its heat reaches 60 the status line
      reads "LEDGER: OUR WORK HERE IS DRAWING ATTENTION. EXPECT BIGGER RAIDS", and not again in that system
      within the hour. *(tested)*
- [ ] Each event works:
  - [ ] Sighting: one skiff comes in for the drones, and the status shows red.
  - [ ] Harassment: no warning, a smaller squad. *(tested)*
  - [ ] Raid: announced about 90 s ahead with a bearing, and counted down on the banner. *(tested)*
- [ ] A raid's countdown pauses while you are in another system, and resumes when you return. *(tested)*
- [ ] Being towed out of a system calls off the raid there. *(tested)*
- [ ] Only one event runs at a time in a system. *(tested)*
- [ ] Each difficulty works:
  - [ ] PEACEFUL: no events at all. *(tested)*
  - [ ] RELAXED: smaller squads and a longer calm. *(tested)*
  - [ ] BRUTAL: bigger squads (x1.6), and hostiles hunt the ship as if it had shot at them: in tiers 1 and 2
        they go straight for it, and from tier 3 they weigh it double (a bomber still prefers structures).
        *(tested)*
- [ ] **Federation patrol (core systems only):** after a raider shows up, two cutters arrive about 90 s later,
      hunt it, then leave. *(tested)*
- [ ] A patrol contract (20,000 CR, the PATROLS button on a core board in the CONTRACTS window, H) halves that
      wait for 2 hours. *(tested)*
- [ ] **Save/load:** raids on their way, the threat status and contracts come back. Patrol ships aren't saved. *(tested)*

## 6. Defending structures (phase 6)

Build a battery, an array, a depot and a factory in one system.

- [ ] Each structure card shows hull and status. A shield array also shows its shield, and a structure it covers
      says "SHIELDED BY AN ARRAY".
- [ ] **Weapon battery:**
  - [ ] With the ship within 22 km, dragging a weapon mod from the ship's cargo or the battery's storage onto
        a slot fits it. *(tested)*
  - [ ] Clicking a fitted gun takes it off. *(tested)*
  - [ ] It fires at raiders in reach. Its hits don't turn hostiles against the ship. *(tested)*
- [ ] **Shield array:** a structure within 60 km takes hits on the array's shield first. *(tested)* The bubble shows only
      while that shield is up.
- [ ] Raiders go after the nearest working structure. An announced raid heads for the structure nearest the
      ship. *(tested)*
- [ ] **Offline:** a structure at zero hull turns dark red.
  - [ ] It stops refining, building and serving logistics, and isn't hunted any more. *(tested)*
  - [ ] It is never destroyed.
  - [ ] The raider that knocked it out takes 20% of each stack. Killing that raider gives it back. *(tested)*
- [ ] REPAIR WITH BUILDERS sends builders for 25% of the build materials. The last delivery brings it back
      online. *(tested)*
- [ ] **HULL REPAIR KIT:**
  - [ ] Stations sell it for 900 CR, and factories can build it.
  - [ ] **R** repairs 150 hull over 10 s on the ship. *(tested)*
  - [ ] With the ship at full hull, **R** repairs a drone in tow instead. *(tested)*
- [ ] **Save/load:** structure damage, guns, offline state, repair progress and stolen goods come back. *(tested)*

## 7. Factions and smarter hostiles (phase 7)

Go to systems of each tier. RIGEL and EPSILON are tier 4.

- [ ] Each faction flies its own tiers, with its own colours and name prefix:
  - [ ] Scavengers: tiers 1 to 3.
  - [ ] Syndicate: tiers 2 to 4.
  - [ ] Void: tiers 4 and 5.
- [ ] Each role behaves as described:
  - [ ] **Gunboat:** circles at the edge of its range. *(tested)*
  - [ ] **Bomber:** goes for structures. In tier 2 it takes the nearest working structure whenever there is one;
        from tier 3 it is a strong preference weighed against distance. *(tested)*
  - [ ] **Interceptor:** goes for the ship. Within 30 km it scrambles the drives: no warp, gate or jump, warp
        drops, and the banner says so. *(tested)*
  - [ ] **Carrier:** launches 5 swarm drones when its prey is within 90 km. *(tested)*
- [ ] From tier 3, hostiles pull back to recharge below 25% shield and rejoin at 80%. *(tested)*
- [ ] In tiers 4 and 5, squads fire on their leader's target; bombers and interceptors keep their own. *(tested)*
- [ ] In tier 5, a squad that loses half its ships calls one wave of reinforcements. *(tested)*
- [ ] **Ambush:** a squad drops in 60 to 80 km from the ship.
  - [ ] It waits until the ship is out of warp. *(tested)*
  - [ ] Jumping into tier 3 or higher sometimes springs one about 4 s after arrival.
  - [ ] From tier 4 it brings an interceptor. *(tested)*
- [ ] **Tribute (Syndicate):** it demands 5% of credits (at least 1,000), less if the Syndicate likes you (three
      quarters at FRIENDLY, half at ALLIED). *(tested)*
  - [ ] An alarm sounds when it does.
  - [ ] **P** pays, and the Syndicate stays out of that system for 60 minutes. *(tested)*
  - [ ] If you don't pay within 60 s, it raids at once. *(tested)*
- [ ] **Patrol:** a squad roams round the drones for about 180 s and only fights what comes within 50 km. *(tested)*
- [ ] **Outpost (tier 3 and up):**
  - [ ] It stands about 220 km from the star, and it shoots at the ship or the nearest drone.
  - [ ] Its warlord comes out when the ship is within 120 km. *(tested)*
  - [ ] Destroying it pays 30,000 CR and leaves salvage and a Mk II blueprint. *(tested)*
  - [ ] It is rebuilt 3 to 6 hours later. *(tested)*
- [ ] Kills sometimes drop a mod (Mk II only from tier 4), or occasionally a Mk II blueprint, straight into the
      hold. *(tested)*
- [ ] Mk II mods can be built from their blueprints and sold at stations, but stations never sell them. *(tested)*
- [ ] **Save/load:** factions, squads, carriers that have launched, tribute demands and payments, and
      outposts all come back. Squads in a loaded game don't call reinforcements; that is expected. *(tested)*

## 8. Point defence (phase 8)

- [ ] A station sells the POINT DEFENCE TURRET for 6,500 CR, and it fits a utility slot.
- [ ] With one turret, about a third of incoming missiles and torpedoes are shot down. Each one shows a small
      burst, makes an intercept sound, and does no damage. *(tested)*
- [ ] With two turrets, most of them are shot down (70%). *(tested)*
- [ ] Lasers, cannons and railguns are never shot down. *(tested)*
- [ ] Your missiles fired at a carrier or a warlord are sometimes shot down. Missiles fired at a skiff never are.

## 9. Distress calls (phase 8)

Use the shorter `everyMinutes` from section 0. You need working structures in a system other than the one
you are in, and first contact must have happened.

- [ ] A call comes in.
  - [ ] The status line and banner show "DISTRESS: <SYSTEM> STRUCTURES UNDER ATTACK m:ss", with the
        countdown starting at 3:00. *(tested)*
  - [ ] An alarm sounds.
- [ ] **Answered:** jump there within 3 minutes. The status line says "YOU ANSWERED THE DISTRESS CALL", and a
      raid is announced about 20 s out. Fight it as usual. *(tested)*
- [ ] **Not answered, with no batteries:** let the timer run out. The status line says the system was
      raided, with how many structures went offline and how many items were lost. Check there:
  - [ ] The structures whose hull ran out are offline. A small raid against tough structures may leave some online.
  - [ ] Their storage is short by about 20% of each stack. *(tested)*
  - [ ] Nothing is destroyed.
- [ ] **Not answered, with well-armed batteries:** the status line says "DEFENCES HELD". (The system's heat goes
      down too, but heat is no longer shown.)
- [ ] No call ever comes from:
  - [ ] The system you are in. *(tested)*
  - [ ] A system with no working structures.
  - [ ] A system you were towed out of (either kind of tow) less than 10 minutes ago. *(tested)*
- [ ] No calls come on PEACEFUL, and switching to PEACEFUL clears a call that is under way.
- [ ] **Save/load:** a call under way comes back with the same system and time left. *(tested)*

## 10. Adaptive Void (phase 8)

Use a tier 4 or 5 system with Void ships.

- [ ] Jump out while Void ships are hunting you; do it twice. *(tested)*
- [ ] On arrival after an escape that earns an interceptor, the status line reads "VOID COLLECTIVE ADAPTING: +1
      INTERCEPTOR" (then +2, +3). LEDGER's comms may also mention it (the `VOID_ADAPTING` line). *(tested)*
- [ ] Void squads (raids, ambushes, patrols) bring that many extra interceptors. *(tested)*
- [ ] It never goes past +3. *(tested)*
- [ ] It drops by one interceptor for about every 2 hours of play without escapes. *(tested)*
- [ ] Escaping from Syndicate or Scavenger ships doesn't count. *(tested)*
- [ ] No adapting comms line comes in tiers where the Void doesn't fly. Escaping into a tier 3 neighbour keeps
      the line until you are back among the Void (the status news still comes on arrival). *(tested)*
- [ ] **Save/load:** the escape count comes back. *(tested)*

## 11. Sound (phase 8)

- [ ] Every weapon makes a sound when it fires:
  - [ ] Laser.
  - [ ] Cannon.
  - [ ] Railgun.
  - [ ] Missile launch.
- [ ] Shield hits, hull hits, explosions and point defence intercepts each have a sound.
- [ ] Alarms sound for a raid warning, a tribute demand and a distress call.
- [ ] Sounds near the ship are loud. A fight about 100 km away is faint, and nothing is heard past about
      220 km (the fade reaches zero at 260 km, but the quietest sounds are dropped before that). *(tested: the falloff)*
- [ ] A big fight is busy but not a wall of noise, and doesn't crackle or clip.
- [ ] **Settings → EFFECTS VOLUME:**
  - [ ] It changes effect volume as you drag it. It also sets the comms voice volume.
  - [ ] 0% is silent.
  - [ ] It is remembered after restarting the game. *(tested)*
- [ ] MUSIC VOLUME still works on its own. *(tested)*
- [ ] The settings screen is laid out cleanly, with no overlap. Every control in it still works:
  - [ ] Both volume sliders.
  - [ ] The system scale slider and APPLY.
  - [ ] DIFFICULTY.
  - [ ] LEDGER TIPS.
  - [ ] BACK.
- [ ] On a machine with no audio device, the game runs silently with no crash.
- [ ] Replacing a file in `src/main/resources/audio/sfx/` with your own `.wav` (any rate, mono or stereo)
      plays the new sound. *(tested: the conversion; a rebuild is needed)*

## 12. Ammunition switched on (optional, phase 8)

This checks that ammunition can be turned on later. Switch it off again afterwards.

- [ ] With `ammunition.enabled: false` (the default), every gun fires without needing anything. *(tested)*
- [ ] With it set to `true` and a round named for a weapon:
  - [ ] Each shot uses one unit from the hold. *(tested)*
  - [ ] When the hold runs out, that gun stops firing, and the other guns keep firing.
  - [ ] A weapon battery's guns use rounds from the battery's own storage.
- [ ] A round that isn't an item, or a weapon that doesn't exist, stops the game at startup with a clear error. *(tested)*

## 13. Balance pass

Undo the section 0 changes for this section.

- [ ] In SOL with no weapons, nothing attacks for the first 40 minutes. *(tested)*
- [ ] A starter fit (pulse laser and `SHD-1`) beats a first-contact pair of skiffs and keeps more than half its
      EHP.
- [ ] In tier 1 after about 6 hours of play, events come 3 to 10 minutes after the last one ended and are never
      more than 4 skiffs. In SOL they come 20 to 60 minutes apart. *(tested)*
- [ ] A Mk I fit that jumps into a tier 5 system dies within about 2 minutes, or escapes if it reacts quickly
      with the afterburner.
- [ ] Distress calls every 35 minutes feel occasional, not like a chore.
- [ ] Losses from a fight you weren't at feel bounded and recoverable.
- [ ] Two point defence turrets (70%) make missile users weaker without making them useless.

## 14. Across the whole system

- [ ] A long session (2 hours or more) runs without a slowdown, a growing memory footprint or stuck sounds.
- [ ] Jumping systems in the middle of a fight leaves nothing behind: no stuck effects, sounds, banners or
      locks. *(tested)*
- [ ] Saving in the middle of a fight and loading it puts every hostile back where it was. *(tested)*
- [ ] Gunfire from your weapon batteries and combat drones never makes hostiles turn on the ship. *(tested)*
- [ ] Combat never destroys a structure; it only knocks it offline. (A settlement whose mood reaches 0 is
      abandoned and removed, and raids lower its mood.)
- [ ] All existing non-combat features (mining, refining, factories, logistics, markets) still work in a game
      where combat is happening.
