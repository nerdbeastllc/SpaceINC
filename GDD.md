# SpaceINC — Game Design Document (Living Prototype)

> **Vision**: A 3rd-person 3D isometric space game blending **Open-World exploration**, **4X empire building**, and **EVE Online** logistics/economy—built in **Java 25 + LWJGL 3 (OpenGL 3.3 Core)** with procedural GPU shaders.

> **Status (2026-12-09)**: This is the original vision, kept for reference. What is built is described in `docs/`: `docs/combat-plan.md`, `docs/lore-features-roadmap.md`, `docs/roadmap-background-simulation.md`, `docs/logistics-drone-plan.md`, `docs/game-review.md` and `docs/game-review-roadmap.md`.
> This document does not cover most of what was built later: combat and hostile factions, five drone types (mining, combat, builder, logistics, repair), the story, the company with its contracts and ranks, settlements, the Choir and the Directive.

---

## 1. Core Pillars

1. **Tactile 3D Isometric Space**
   - Smooth 3D isometric/orbiting camera (`Right-Drag` / `Q`/`E` orbit, `Scroll` zoom from ship-scale `4.5` to system-scale `2800`).
   - Direct piloting (`WASD` + `Shift` afterburner) and EVE-style 3D object targeting (`Left-Click` on stars, planets, moons, asteroids, comets, and jump gates).
   - Windows on keys (`I` cargo, `F` fitting, `C` fleet, `B` build, `M` galaxy map, `H` contracts, `U` archive, `L` comms log, `N` factions; hold `V` to scan or survey). `Esc` closes one window at a time and opens the pause menu once none is open. The pause menu's Controls screen lists every key.
2. **Stellar & Planetary Fidelity**
   - **12 Milky Way Star Classes** (`O3V`, `B8Ia`, `A1V`, `F5V`, `G2V`, `K1V`, `M5V`, `M1Ia`, `L4`, `Wolf-Rayet`, `White Dwarf`, `Magnetar`) rendered with 3D cellular convection, swirling plasma, 3D animated prominence loops, and perspective-locked coronas.
   - **Multi-Biome Planets & Moons** (Terran with night city lights & Rayleigh atmosphere, Gas Giants with ring shadows, Ice Giants with axial tilts, Volcanic Io-style worlds, cratered moons, Asteroid Belts, and Oort Cloud comets).
3. **Ore → Element Refining Economy**
   - **25 Minable Ores / Deposits** refine into **45 representative elements** across every periodic table group (structural metals, conductors, precious metals, semiconductors, halogens, lanthanides, actinides, noble gases).
   - Every deposit has a **Purity / Grade (%)** that sets how fast it mines: each unit comes out at `0.5 + purity / 100` times the usual rate, so core ore mines at about 0.7× and frontier ore at about 1.3×. Drones, off-screen drones and outposts all go by it; wrecks, strip sites and wells do not. The target card shows the rate ("YIELD X1.3").
   - **Rare ores** (electrum, sperrylite, monazite, uraninite, wolframite) are mostly a frontier find: a core body draws one a fifth as often, and holds no more than 10% of it. Which ores bodies hold is set in `config/deposits.yaml`.
   - Refining is worth several times selling raw (hematite: 28 CR raw, about 178 refined). An NPC station runs up to 3 refinery nodes at once, and a player structure up to 8. The Sell page shows each raw ore's refined value, the status line says it after a raw sale, and LEDGER's refining tip and the induction teach it. An NPC station refines at 50% efficiency for a fee per cycle; the player's base station refines free at 60%, with the loss shown in the refinery window.
   - Structures are built from sub-components. A storage depot's four parts are sold at any trade exchange (about 55,000 CR); every other part is made in a factory, from blueprints, which make parts cheaper rather than being the way in.
4. **Core Federation vs. Frontier Loop**
   - **Core Federated Systems** (e.g., *Sol*, *Alpha Centauri*, *Sirius*): Safe, gate-linked starter systems where **all elements exist**, but at **weak, barely economic purity (`12%–26%`)**.
   - **Frontier Systems** (e.g., *Rigel Expanse*, *Betelgeuse Reach*): Unclaimed/contested systems with **high-purity deposits (`65%–95%`)** that reward scouting, claim-staking, and logistics.
5. **Hybrid Interstellar Travel**
   - **Early Game**: Federation **Jump Gates** connect nearby systems. (Natural wormholes were planned but are not in the game.)
   - **Mid Game**: The ship's **Jump Drive** burns a full tank of *Xenon* to jump freely on the Galaxy Map (`M`). There is no Helium-3 fuel.
   - **Survival**: oxygen drains all the time and hydrogen in motion, but neither drains while a station window is open and the ship is close enough to trade. A jump into a tier 3 or worse system asks for a second click (or key press). CALL FOR TOW on the ship card tows the ship to a station for half the credits, with the cargo kept, anywhere not under attack. Before rank 2, a disabled ship's tow costs at most 5,000 CR and repairs 2 CR a hull point. LEDGER warns of low oxygen, hydrogen and xenon, and of a hull under 30%.
   - **Late Game**: The company builds its own **Jump Gates** between wells (from company rank 5), linking frontier systems back to Federation markets.

---

## 2. Roadmap (Next Iterations)

- [x] **Prototype Scene**: 3D isometric engine, HDR bloom, 12 star classes, full Sol system + moons + Asteroid Belt + Oort Cloud.
- [x] **Gradle + `jlink` / `jpackage`**: Java 25 toolchain and self-contained `.app` bundle.
- [x] **3D Targeting & Ore Refining Model**: Left-click ray picking + HUD Target Info Card with 25 ores → 45 elements.
- [x] **Multi-System Travel & Purity Tiers**: Ore purity/grade, Jump Gates, and Galaxy Map (`M`). Purity sets mining speed, and rare ores are mostly found on the frontier.
- [x] **Ship & Station Inventories + Market**: Invisible-grid draggable cargo, Mass/Volume limits, stack splitting, NPC Market Stations with 1000x hangars. Within trade range (22 km) the SELL terminal lists the ship's hold after the hangar, and BUY delivers into the hold (a DELIVER switch on its title bar sends purchases to the hangar instead). DEPLOY sends a mining drone straight to the selected rock, or the nearest asteroid. Clicking cargo opens a second card for the item; the world target stays selected.
- [x] **Save / Load System (Backward-Compatible)**: Protocol Buffers saves (`saves/<name>.pb`, schema in `src/main/proto/save_game.proto`). These replaced the original versioned JSON saves. **Rule**: Every future addition to save data must remain backward-compatible so older save files always load cleanly with sensible defaults for new fields.
- [x] **Navigation & Autopilot**: Autopilot from the Target Card to fly to targeted bodies, and a warp drive (`X`).
- [x] **Mining & Refining Loop**: Ship mining lasers, cargo hold, and refining ores into elemental inventory. Built with mining drones rather than ship lasers, and refineries at docked stations.
- [x] **Player base station as a hub**: free refining at 60% efficiency (8 refineries), oxygen, hydrogen and xenon packs at core prices, and the place every tow and rescue goes when one is in the system.
- [ ] **Surface View & 4X Stations**: Dedicated planetary/moon surface view to construct mining stations, refineries, factories, and defense platforms. *Partial*: there is no surface view, but player stations, factories, storage depots, weapon batteries, shield arrays, surface mines and gas harvesters are built in orbit by builder drones.
- [x] **Factions & Territory**: Faction ownership, gate tolls, NPC patrols, and frontier skirmishes. Built as factions with standing, hostile raids and outposts, and Federation patrols. Gate tolls exist only as a campaign theme.
