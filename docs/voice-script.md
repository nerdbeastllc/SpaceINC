# Voice Script: All Voiced Lines

The recording script for every voiced line in the game: the comms lines of lore phases 1 to 9 in
`docs/lore-features-roadmap.md`, the tours (the induction, combat training, the fabrication course and the
two-drone lesson), the tips, and story passes 1 to 4. Each line has a fixed file name. The game finds a
line's audio by that name, and shows the same words on the comms card. The characters and their voices
come from `docs/universe-bible.md`.

A spreadsheet copy of every line is in `docs/voice-script.csv` (one row per file), for working through
the recordings in order.

To check that this script, the csv, the config and the mp3 files all agree, run
`python3 tools/check_voice_script.py` from the repo root.

---

## 1. Files

| Rule | Value |
|---|---|
| Format | **MP3, 44.1 kHz, 128 kbps or higher** (ElevenLabs' default `mp3_44100_128` is fine). The game already decodes MP3 with JLayer for the soundtrack. |
| Folder | `src/main/resources/audio/voice/<speaker>/`, e.g. `audio/voice/ledger/` |
| File name | `vo_<speaker>_<event>_<nn>.mp3`, all lower case, e.g. `vo_ledger_drone_destroyed_01.mp3` |
| Line id | The file name without `.mp3`. The config files refer to lines by this id: `story.yaml`, `missions.yaml`, `directive.yaml`, `tips.yaml` and `tours/*.yaml` in `src/main/resources/config/`. |
| Numbering | Two digits from `01`. **Never renumber.** A retired line keeps its number unused; new variants take the next number. |
| Loudness | Aim for about −16 LUFS per file and trim silence to under 0.2 s at each end. The game will add the radio effect itself, so record clean. |

**Spoken words must match the script exactly.** The comms card shows the scripted text while the line
plays. Details that change (system names, amounts, ship names) are never spoken; the game shows them on
the status line instead.

---

## 2. The cast

Create each voice once in ElevenLabs **Voice Design** from the prompt below, save it to My Voices with
the name in the **Voice name** column, and use it for every line of that speaker. The settings are a
starting point; adjust them by ear on the first few lines, then keep them fixed so each character
sounds the same in every file.

Suggested model: **Eleven v3** for its expressiveness (it accepts audio tags such as `[sighs]`; see
section 5). Use **Multilingual v2** instead if v3 drifts between takes.

### 2.1 Voices recorded in phase 1

#### LEDGER (`ledger`)

- **Who:** your Halcyon assistant AI, woken from Lot 7. The game's narrator and the most-heard voice.
- **Voice name:** `SpaceINC - LEDGER`
- **Voice ID:** `0TIoZLXzkOFgGmYQ4JZA` (designed 2026-12-03, preview 1 of the first round)
- **Recorded:** all 47 phase 1 lines and the 55 phase 2 induction lines on 2026-12-03 with Eleven v3, one take each, generated through
  the ElevenLabs connector (flow "SpaceINC - LEDGER phase 1 lines"). "SpaceINC" was sent as "Space Ink".
- **Voice Design prompt:**
  > A calm, precise, mid-pitched voice of an artificial intelligence assistant, gender-neutral leaning
  > slightly male, crisp British received pronunciation. Dry, deadpan and understated, with quiet
  > warmth underneath. Measured pace, perfectly clear diction, clean studio recording.
- **Settings:** stability 60%, similarity 80%, style 15%, speaker boost on.
- **Direction:** never excited and never panicked. Jokes are delivered flat, as if reading a report.
  Bad news gets the same tone as good news; that is the joke.

#### Officer Dalia Okafor (`okafor`)

- **Who:** Federation liaison at the Bureau of Frontier Affairs. Overworked, sincere, buried in forms.
- **Voice name:** `SpaceINC - Okafor`
- **Voice ID:** `uAVzplbAU2uQK84vJ0NZ` (designed 2026-12-03, preview 2 of the first round)
- **Recorded:** all 11 phase 1 lines on 2026-12-03 with Eleven v3, one take each (flow "SpaceINC -
  Okafor phase 1 lines"). "SpaceINC" was sent as "Space Ink".
- **Voice Design prompt:**
  > A woman in her early forties with a warm Nigerian-British accent. A busy government officer
  > speaking over a radio: professional, slightly hurried and tired, but sincere and kind. Mid-low
  > pitch, clear diction, clean studio recording.
- **Settings:** stability 50%, similarity 80%, style 25%, speaker boost on.
- **Direction:** she's on her fifth call of the hour. Friendly, efficient, a little weary. Her humour
  is gentle exasperation, never sarcasm.

#### The Comptroller (`comptroller`)

- **Who:** the never-seen head of the Crimson Syndicate. Speaks only in the language of invoices.
- **Voice name:** `SpaceINC - Comptroller`
- **Voice ID:** `Zxl6g6cpjGrozbXWjw1A` (designed 2026-12-03, preview 1 of the first round)
- **Recorded:** all 12 phase 1 lines on 2026-12-03 with Eleven v3, one take each (flow "SpaceINC -
  Comptroller phase 1 lines").
- **Voice Design prompt:**
  > A middle-aged man with a smooth, cultured, mid-Atlantic accent. Soft-spoken, unhurried and
  > extremely polite, like a private banker reading a client's statement. Low pitch, warm tone, menace
  > only ever implied. Clean studio recording.
- **Settings:** stability 70%, similarity 80%, style 20%, speaker boost on.
- **Direction:** courteous to the point of being unsettling. Never raises his voice. The threat is in
  the pauses, not the volume.

#### Rattle (`rattle`)

- **Who:** a Driftborn scavenger who keeps turning up. Loud, superstitious, more right than anyone thinks.
- **Voice name:** `SpaceINC - Rattle`
- **Voice ID:** `5yzBKubweOvmnL4FR0G4` (designed 2026-12-03, preview 2 of the first round)
- **Recorded:** all 10 phase 1 lines on 2026-12-03 with Eleven v3, one take each (flow "SpaceINC -
  Rattle phase 1 lines").
- **Voice Design prompt:**
  > A wiry man in his thirties with a rough, fast-talking working-class northern English accent.
  > Gravelly, loud and excitable, a scavenger shouting over a noisy cockpit radio. Cheeky and
  > superstitious. Clean studio recording.
- **Settings:** stability 35%, similarity 75%, style 45%, speaker boost on.
- **Direction:** energetic and a bit chaotic. Lower stability is deliberate: he should sound slightly
  different every time.

### 2.2 Voices added in later phases

These voices were designed with the rest of the cast but had no phase 1 lines. Both are now recorded: their
lines are in the story pass sections below (`audio/voice/vance/` and `audio/voice/sorensen/`).

#### Margit Vance (`vance`)

- **Who:** CEO of Kessler-Vance Heavy Industries. Courteous and cold. Every message is a proposal.
- **Voice name:** `SpaceINC - Vance`
- **Voice Design prompt:**
  > A woman in her mid-fifties with a cool, precise Scandinavian accent in English. Composed, polished
  > executive, never raises her voice, every word chosen carefully. Mid pitch. Clean studio recording.
- **Settings:** stability 70%, similarity 80%, style 15%.

#### Mother Abeke Sorensen (`sorensen`)

- **Who:** elder of the Tau Ceti Holdouts. Blunt, warm and grudging.
- **Voice name:** `SpaceINC - Sorensen`
- **Voice Design prompt:**
  > An elderly woman in her late sixties with a weathered, low, warm voice and a hard-to-place mixed
  > accent, as if from a remote colony. Blunt, grounded and slow, with dry humour and deep authority.
  > Clean studio recording.
- **Settings:** stability 55%, similarity 80%, style 25%.

#### FOREMAN (`foreman`)

- **Who:** the Halcyon seed-fleet intelligence behind the Void Collective.
- **Voice name:** `SpaceINC - FOREMAN`
- **Voice Design prompt:**
  > A flat, synthetic, perfectly even corporate announcement voice, genderless, like an old industrial
  > facility's public address system. Slow, emotionless, every syllable the same weight. Clean studio
  > recording.
- **Settings:** stability 90%, similarity 80%, style 0%.
- **Note:** the game will add its own distortion. Do not process it in ElevenLabs.

#### Colony warden (`warden`)

- **Who:** the elected warden of each Holdout settlement and colony (phase 7). Gruff, warm, plain-spoken.
- **Voice name:** `SpaceINC - Warden`
- **Voice:** the ElevenLabs library voice "John North - Warm Northerner" (id `7rQX8r6PVq3gfJ8rZzyE`), used
  as is. Replace it with a designed voice later if the warden should sound more like the Holdouts.
- **Settings:** Eleven v3 defaults.

---

## 3. Pronunciation

Add these to an ElevenLabs pronunciation dictionary, or spell them phonetically in the text you
generate from (keep the file name and on-screen text as written).

| Word | Say it | Phonetic spelling to type |
|---|---|---|
| LEDGER | LEDGE-er | Ledger |
| Okafor | oh-KAH-for | Oh-kah-for |
| Halcyon | HAL-see-on | Hal-see-on |
| Syndicate | SIN-dih-kut | Sin-dih-kut |
| Teide | TAY-deh | Tay-deh |
| Driftborn | DRIFT-born | Drift-born |
| SpaceINC | space-INK | Space Ink |

---

## 4. The lines

Columns: **File** is the name to save as (without `.mp3`, add it when saving). **Plays when** is the
game event. **Line** is the exact text. **Direction** is how to read it.

"Once" in **Plays when** means the line plays a single time per save. Every other event picks one of
its lines at random, with a cooldown so lines don't repeat back to back.

### 4.1 LEDGER (47 lines)

#### Game start and returning

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_new_game_01 | Prologue, card 2 (THE CRATE), STORY only | Good morning. According to my records, it is FC 263 and you are not authorised personnel. I'll assume one of those is wrong. | Booting up. Slight pause after "Good morning." |
| vo_ledger_new_game_02 | New game (once) | Hello. I've been in storage since Halcyon folded. You're the first person to switch me on, which makes you my favourite person by default. | Warm, faintly flattered. |
| vo_ledger_new_game_03 | New game (once) | Welcome aboard. The previous owner left you a ship, an empty hold and me. I'd start with me. I'm the only one that talks back. | Dry. Slight pause before "I'd start with me." |
| vo_ledger_new_game_04 | New game (once) | Boot sequence complete. Welcome, Captain. I prepared a welcome speech, but it was mostly figures, so I'll just say hello. | Flat, as if shelving a report. |
| vo_ledger_new_game_05 | New game (once) | Ah, a new contractor. Welcome to the company. Benefits include a ship, a great deal of open space and a very attentive accountant. That would be me. | Deadpan sales pitch. Small pause before "That would be me." |
| vo_ledger_load_game_01 | A save is loaded | Welcome back. Nothing has exploded since you left. That I know of. | Flat. Tiny pause before "That I know of." |
| vo_ledger_load_game_02 | A save is loaded | Systems online. The company is still solvent, which surprised me too. | Dry. |
| vo_ledger_load_game_03 | A save is loaded | You're back. I kept the books. They didn't keep themselves, despite my requests. | Mildly put-upon. |
| vo_ledger_load_game_04 | A save is loaded | Welcome back. I reconciled the accounts while you were away. Twice. It's been quiet. | Flat. Pause before "Twice." |
| vo_ledger_load_game_05 | A save is loaded | Ah, there you are. I was about to file you as a missing asset. | Dry, mildly relieved. |
| vo_ledger_load_game_06 | A save is loaded | Welcome back, Captain. The ship is exactly where you left it. I checked. Repeatedly. | Deadpan. Pause before "Repeatedly." |
| vo_ledger_load_game_07 | A save is loaded | Hello again. I kept your seat warm. Metaphorically. Heating is a separate line item. | Dry. Pauses around "Metaphorically." |
| vo_ledger_load_game_08 | A save is loaded | You've returned. I'll mark today as a good day in the ledger. It's a very short column. | Flat. Tiny pause before the last sentence. |
| vo_ledger_load_game_09 | A save is loaded | Welcome back. While you were gone, absolutely nothing happened, and I documented all of it. | Precise, quietly proud. |
| vo_ledger_load_game_10 | A save is loaded | Systems restored. Coffee unavailable. Optimism cautiously in stock. | Clipped, like a status readout. |
| vo_ledger_load_game_11 | A save is loaded | Good to see you. Your absence has been logged, audited and, on balance, forgiven. | Measured, like reading an audit finding. |
| vo_ledger_load_game_12 | A save is loaded | Welcome back. The stars haven't moved. Well, they have, but not in any way you'd notice. | Dry. Self-correcting on "Well, they have". |
| vo_ledger_load_game_13 | A save is loaded | Captain on deck. I'd salute, but I'm a spreadsheet with ambitions. | Flat, faintly wistful on "ambitions". |
| vo_ledger_load_game_14 | A save is loaded | Back already? Splendid. Profit doesn't make itself. I've checked the paperwork on that. | Brisk, then dry on the last sentence. |
| vo_ledger_load_game_15 | A save is loaded | Welcome back. I counted every rivet on the hull while you were away. They're all there. You're welcome. | Deadpan, mildly pleased with itself. |

#### Drones

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_drone_destroyed_01 | A drone is destroyed | Drone lost. I've filed it under unplanned depreciation. | Deadpan report. |
| vo_ledger_drone_destroyed_02 | A drone is destroyed | We've lost a drone. On the bright side, it no longer needs maintenance. | Looking for the positive, unconvincingly. |
| vo_ledger_drone_destroyed_03 | A drone is destroyed | Drone destroyed. I'll add it to the list of things that seemed like a good idea. | Weary. |
| vo_ledger_drone_destroyed_04 | A drone is destroyed | That drone has left the company. Not voluntarily. | Beat before "Not voluntarily." |
| vo_ledger_drone_destroyed_05 | A drone is destroyed | Another drone gone. At this rate we're in the debris business. | Dry. |
| vo_ledger_drone_destroyed_06 | A drone is destroyed | Drone down. I'd recommend we stop parking them next to people with guns. | Advisory, faintly pointed. |
| vo_ledger_drone_idle_mining_01 | A working mining drone goes idle | A mining drone has gone idle. It's waiting for a new rock, and billing us for the wait. | Dry, faintly put-upon. |
| vo_ledger_drone_idle_mining_02 | A working mining drone goes idle | One of our mining drones has nothing to mine. Lock an asteroid and give it something to do. | Practical nudge. |
| vo_ledger_drone_idle_builder_01 | A working builder drone goes idle | A builder drone is idle. Either the job's done, or it's run out of parts. | Matter-of-fact. |
| vo_ledger_drone_idle_builder_02 | A working builder drone goes idle | Builder drone standing by. It would like a structure, or at least a reason. | Deadpan. |
| vo_ledger_drone_idle_logistics_01 | A working logistics drone goes idle | A logistics drone has gone idle. Nothing to haul, or nowhere to haul it. | Neutral report. |
| vo_ledger_drone_idle_logistics_02 | A working logistics drone goes idle | Our logistics drone is idle. Someone should give it a delivery. Ideally you. | Beat before "Ideally you." |

#### Alerts

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_hostiles_squad_01 | Hostile ships come after the drones | Hostile ships entering the system. They're heading for our drones. | Alert, clipped. |
| vo_ledger_hostiles_squad_02 | Hostile ships come after the drones | Contacts inbound. Several, armed, and not here to trade. | Dry but quick. |
| vo_ledger_hostiles_raid_01 | An announced raid arrives | The raiders are here. Everything we own is now a target. | Grim. |
| vo_ledger_hostiles_raid_02 | An announced raid arrives | Raid arriving. I'd defend the drones, or start drafting the insurance claim. | Urgent, a little sardonic. |
| vo_ledger_hostiles_ambush_01 | An ambush drops in round the ship | Contacts, right on top of us. They were waiting. | Startled, then flat. |
| vo_ledger_hostiles_ambush_02 | An ambush drops in round the ship | Ambush. They knew we'd come this way. I didn't. | Beat before "I didn't." |
| vo_ledger_hostiles_patrol_01 | A hostile patrol roams the system | A hostile patrol has entered the system. Keep clear, and they may ignore us. | Cautious, low. |
| vo_ledger_hostiles_patrol_02 | A hostile patrol roams the system | Armed patrol in the system. They're not after us yet. Let's keep it that way. | Measured. |
| vo_ledger_oxygen_low_01 | Oxygen in the hold runs low | Oxygen's running low. Any trade exchange sells it, and I'd recommend breathing. | Concerned, dry. |
| vo_ledger_oxygen_low_02 | Oxygen in the hold runs low | Our oxygen reserves are low. Restock soon, or start holding your breath. | Advisory. |
| vo_ledger_oxygen_critical_01 | Oxygen in the hold nearly gone | Oxygen critical. Get to a station now. I can't file a claim on your behalf. | Urgent, no jokes until the last clause. |
| vo_ledger_oxygen_critical_02 | Oxygen in the hold nearly gone | We're nearly out of air. This is not a drill. I'd know; I schedule the drills. | Urgent. |
| vo_ledger_hydrogen_low_01 | Hydrogen in the hold runs low | Hydrogen's running low. Without it the engines stop, and so do we. | Matter-of-fact warning. |
| vo_ledger_hydrogen_low_02 | Hydrogen in the hold runs low | Fuel reserves are low. Buy hydrogen at a trade exchange before we're drifting. | Practical. |
| vo_ledger_xenon_low_01 | Xenon in the hold runs low, in a system with no jump gate | Xenon's low, and there's no gate in this system. The jump drive is our only way home. I'd rather not walk. | Concerned, then dry on the last sentence. |
| vo_ledger_hull_low_01 | The hull falls under 30% | Hull's under thirty percent. Break off, and get her patched at a station, or use a repair kit. Wrecks don't pay dividends. | Firm and quick; the joke is flat. |

#### Tips

Said once a game, only when the game is calm (config/tips.yaml).

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_tip_refining_01 | The first sale of raw ore (a tip, once a game) | We just sold ore raw. Refined, it's worth several times as much. The status line says how much, and the Sell page shows it beside every ore. Each station runs up to three refineries, so open the refinery, click plus Refinery, wire it up, and keep it fed. | Helpful, a little pointed: we've been leaving money on the table. |
| vo_ledger_tip_recycler_01 | 4,000 CR and no atmospheric recycler owned (a tip, once a game) | We've reached four thousand credits. That's enough for an atmospheric recycler. It cleans the cabin air, so we breathe half as much oxygen, and every unit lasts twice as long. Any trade exchange sells one, on its Buy page. Fit it in a utility slot, and I'll stop doing the maths on how long you've got. | Helpful, dry on the last clause. |
| vo_ledger_tip_second_miner_01 | 128,000 CR and only one mining drone owned (a tip, once a game) | We can afford a second mining drone. Two drones bring in twice the ore, which is how growth works, according to the brochure. Any trade exchange sells them, on its Buy page. It goes into the station's hangar. Move it to the cargo hold, and deploy it like the first one. | Brisk, a little salesy on "according to the brochure." |
| vo_ledger_tip_ore_scanner_01 | Two mining drones out, 2,800 CR, no ore scanner owned (a tip, once a game) | With two drones mining, a deep-core ore scanner would pay for itself. It guides the drones to richer veins, for a quarter more ore every trip. Any trade exchange sells one, on its Buy page. It fits in a utility slot. | Practical, a little enthusiastic. |
| vo_ledger_tip_salvaging_01 | Wrecks in the system with a mining drone out and not salvaging (a tip, once a game) | There are wrecks out there, and mining drones can salvage them. Left click a wreck, and click Salvage all wrecks on its card. Or press C for fleet command, click Set target, then Salvage wrecks. Waste not. | Helpful. Dry on "Waste not." |
| vo_ledger_tip_dropoff_01 | Miners deliver to the ship and the hold is 95% full (a tip, once a game) | Our hold is full, and the drones are still bringing ore to us. They can deliver to a station's hangar instead. Click Drone dropoff on a station's card. Or press C for fleet command, click Set dropoff, and choose the station. | Clear and practical. |
| vo_ledger_tip_cargo_expander_01 | The hold is 90% full and no cargo pod is owned (a tip, once a game) | The hold's nearly full. A modular cargo pod adds four thousand kilos of space, and any trade exchange sells one, on its Buy page. It fits in a utility slot. Or sell what we're carrying. That also works. | Helpful, deadpan on the last two sentences. |
| vo_ledger_tip_jump_gates_01 | A jump gate is selected for the first time (a tip, once a game) | That's a jump gate. Click Go to on its card, and when we're close, press J. We'll come out at the matching gate in the next system. Gates are free. The xenon drive isn't. | Clear. Beat before "The xenon drive isn't." |

#### Building

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_first_structure_01 | First structure finished (once) | Construction complete. Our first structure. I'd frame the invoice, but we can't afford a frame. | A hint of pride under the dryness. |
| vo_ledger_structure_complete_01 | A structure is finished | Construction complete. Another permanent address for our assets. | Neutral report. |
| vo_ledger_structure_complete_02 | A structure is finished | The structure is finished and, for now, still in one piece. | Slight emphasis on "for now". |
| vo_ledger_structure_complete_03 | A structure is finished | Build complete. The builder drones have asked for a raise. I said no. | Deadpan. |

#### Threats and combat

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_scavenger_sighted_01 | Scavengers seen near your drones | Scavengers near our drones. They're just looking. For now. | Calm, watchful. |
| vo_ledger_scavenger_sighted_02 | Scavengers seen near your drones | We have sightseers. The kind that steal the sights. | Dry. |
| vo_ledger_first_contact_01 | First hostile encounter (once) | Scavenger skiffs on approach. They usually run if you look at them firmly. | Calm, faintly amused. |
| vo_ledger_raid_incoming_01 | A raid is on its way | Hostile contacts inbound. I suggest we be somewhere else, or be ready. | Alert but level. |
| vo_ledger_raid_incoming_02 | A raid is on its way | Raiders on approach. They've come for our things. | Flat. |
| vo_ledger_raid_incoming_03 | A raid is on its way | Incoming hostiles. This would be a good time to check the shields. | Brisk. |
| vo_ledger_raid_incoming_04 | A raid is on its way | We have company. The uninvited kind. | Dry. |
| vo_ledger_raid_incoming_05 | A raid is on its way | Raid incoming. I've prepared a list of what we stand to lose. It's long. | Deadpan, beat before "It's long." |
| vo_ledger_outpost_destroyed_01 | You destroy an enemy outpost | The outpost is gone. The neighbourhood just got quieter. | Satisfied, understated. |
| vo_ledger_outpost_destroyed_02 | You destroy an enemy outpost | Target destroyed. Their operation is now our salvage. | Brisk. |
| vo_ledger_outpost_destroyed_03 | You destroy an enemy outpost | Outpost down. I expect they'll take that personally. | Dry. |
| vo_ledger_distress_call_01 | A distress call starts | Distress call on the open band. Someone out there is having a worse day than us. | Neutral. |
| vo_ledger_distress_call_02 | A distress call starts | Distress signal detected. Answering it would be good for our reputation. And possibly theirs. | Beat before "And possibly theirs." |
| vo_ledger_distress_call_03 | A distress call starts | Distress beacon on the scope. I'm obliged to tell you. I'm not obliged to say it's safe. | Measured. |
| vo_ledger_ship_disabled_01 | The ship is disabled | Hull critical. Systems failing. I'd like to register a complaint. | Steady despite the situation. |
| vo_ledger_ship_disabled_02 | The ship is disabled | We're dead in the water. Metaphorically. Space has no water. Or help. | Slight pauses between sentences. |
| vo_ledger_ship_disabled_03 | The ship is disabled | Ship disabled. I'll keep the lights on as long as I can. | Quiet, the most sincere LEDGER gets. |
| vo_ledger_void_adapting_01 | The Void adds interceptors | The Void has changed its fleet. It's running a cost-benefit analysis on us. We're losing. | Thoughtful, a little uneasy. |
| vo_ledger_void_adapting_02 | The Void adds interceptors | They've adapted. Whatever is running those ships, it's learning. | Uneasy. This one is a story hint. |

#### Tribute (LEDGER's reaction)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_tribute_paid_01 | You pay tribute | Payment sent. I've categorised it as a business expense. | Resigned. |
| vo_ledger_tribute_paid_02 | You pay tribute | Tribute paid. We are now a valued customer of organised crime. | Deadpan. |
| vo_ledger_tribute_refused_01 | You refuse tribute | We've declined their invoice. I expect they'll send a collections team. | Calm, bracing. |
| vo_ledger_tribute_refused_02 | You refuse tribute | Invoice rejected. Bold. I'll start a separate ledger for repairs. | Dry. |

#### Travel

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_first_visit_01 | First arrival in a core system | New system logged. Nobody's charged us for it yet. | Dry. |
| vo_ledger_first_visit_02 | First arrival in a core system | Arrival confirmed. Charts updated. Expectations lowered. | Three even beats. |
| vo_ledger_first_visit_03 | First arrival in a core system | We are the first SpaceINC vessel to visit this system. Also the only one. | Beat before "Also the only one." |
| vo_ledger_first_frontier_01 | First arrival in any frontier system (once) | We're in the frontier now. No gates, no patrols, no refunds. | Serious, with a trace of humour. |
| vo_ledger_first_visit_frontier_01 | First arrival in a frontier system | Frontier space. The ore is richer out here. So are the ways to die. | Low, careful. |
| vo_ledger_first_visit_frontier_02 | First arrival in a frontier system | New frontier system. I'd say make yourself at home, but nobody here does. | Dry. |

#### Money

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_big_sale_01 | A single sale over the big-sale amount | Sale complete. For a moment there, we were almost profitable. | Dry. |
| vo_ledger_big_sale_02 | A single sale over the big-sale amount | Payment received. The books look slightly less tragic. | Faint approval. |
| vo_ledger_big_sale_03 | A single sale over the big-sale amount | A good trade. Let's not get used to it. | Understated. |
| vo_ledger_big_sale_04 | A single sale over the big-sale amount | Credits in. I've resisted the urge to spend them on myself. | Deadpan. |

### 4.2 Officer Okafor (11 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_okafor_prologue_lot7_01 | Prologue, card 1 (LOT 7), STORY only | Lot 7. One survey ship, one mining licence near Sol, one crate of sundries. Sold, to the only bidder. | Tired, official: an auctioneer at the end of a long day. |
| vo_okafor_first_contact_01 | First time the Federation talks to you (once) | This is Officer Dalia Okafor, Bureau of Frontier Affairs. Welcome to the registry, SpaceINC. Do try to stay in it. | Friendly, official. |
| vo_okafor_patrol_response_01 | A Federation patrol answers a raid | Okafor here. A patrol is on its way to you. Hold on, and keep your paperwork handy. | Hurried, reassuring. |
| vo_okafor_patrol_response_02 | A Federation patrol answers a raid | Bureau of Frontier Affairs. Patrol dispatched. Please try to be alive when they get there. | Brisk, genuinely concerned. |
| vo_okafor_patrol_response_03 | A Federation patrol answers a raid | We've got your raid report. Patrol inbound. I'll do the forms while you do the shooting. | Busy. |
| vo_okafor_patrol_contract_01 | You buy a patrol contract | Your patrol contract has been processed. A reference number will follow. Eventually. | Apologetic. |
| vo_okafor_patrol_contract_02 | You buy a patrol contract | Contract approved. Patrols will answer you faster in this system. Thank you for funding public safety. | Bright, official. |
| vo_okafor_bounty_01 | The Federation pays a bounty | Bounty approved. The Bureau thanks you, in writing, in triplicate. | Warm, tired humour. |
| vo_okafor_bounty_02 | The Federation pays a bounty | Your bounty's been paid. Nice work out there. Off the record, of course. | Quiet, friendly. |
| vo_okafor_standing_friendly_01 | Federation standing reaches FRIENDLY | Your standing with the Bureau is up. Honestly, it's nice to deal with someone who answers distress calls. | Sincere. |
| vo_okafor_standing_allied_01 | Federation standing reaches ALLIED | SpaceINC is now a trusted Federation partner. Don't tell anyone, but you're my favourite file. | Warm, conspiratorial. |
| vo_okafor_standing_unfriendly_01 | Federation standing falls to UNFRIENDLY | I've had complaints about your company. Several. Please give me fewer forms to file. | Firm, disappointed. |

### 4.3 The Comptroller (12 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_comptroller_tribute_demand_01 | The Syndicate demands tribute | Good day. Our records show an outstanding balance for safe passage in this system. Payment terms are on the invoice. | Smooth, courteous. |
| vo_comptroller_tribute_demand_02 | The Syndicate demands tribute | A courtesy reminder from the Crimson Syndicate. Your protection fee is now due. | Pleasant. |
| vo_comptroller_tribute_demand_03 | The Syndicate demands tribute | Your statement of account is attached. We recommend prompt payment. Our collections process is... thorough. | Pause before "thorough". |
| vo_comptroller_tribute_demand_04 | The Syndicate demands tribute | Congratulations. You've been enrolled in our premium protection plan. There is no opt-out. | Warm, salesman-smooth. |
| vo_comptroller_tribute_paid_01 | You pay tribute | Payment received. Thank you for your business. | Gracious. |
| vo_comptroller_tribute_paid_02 | You pay tribute | Your account is in good standing. Enjoy your safety. | Light emphasis on "your safety". |
| vo_comptroller_tribute_paid_03 | You pay tribute | Paid in full. It is always a pleasure. | Silky. |
| vo_comptroller_tribute_refused_01 | You refuse tribute | Your account is overdue. A collections team has been dispatched. | Unchanged politeness. |
| vo_comptroller_tribute_refused_02 | You refuse tribute | We note your refusal. Late fees will be collected in person. | Soft, slow. |
| vo_comptroller_outpost_destroyed_01 | You destroy a Syndicate outpost | You've damaged company property. It will appear on your next statement. | Cool, not angry. |
| vo_comptroller_standing_friendly_01 | Syndicate standing reaches FRIENDLY | A reliable customer. We value those. Our rates will reflect it. | Approving. |
| vo_comptroller_standing_hostile_01 | Syndicate standing falls to HOSTILE | Your account has been closed. Permanently. | Quiet, final. |

### 4.4 Rattle (10 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_rattle_first_contact_01 | Just after the first hostile encounter ends (once) | No hard feelings, eh? Business is business. Here, you've got Halcyon gear on that ship, you know that? | Cheeky, then curious. |
| vo_rattle_scavenger_killed_01 | You destroy a scavenger ship | Oi! That was my cousin's skiff! | Outraged shout. |
| vo_rattle_scavenger_killed_02 | You destroy a scavenger ship | Easy with the guns! We were only looking! | Panicked. |
| vo_rattle_scavenger_killed_03 | You destroy a scavenger ship | Fine, fine, we're going! Bloody corporates. | Grumbling retreat. |
| vo_rattle_standing_friendly_01 | Scavenger standing reaches FRIENDLY | Alright, alright, you're good people. We'll leave your drones alone. Mostly. | Grudging, grinning. |
| vo_rattle_standing_friendly_02 | Scavenger standing reaches FRIENDLY | Word's gone round the Drift. You're alright. Don't let it go to your head. | Friendly. |
| vo_rattle_standing_hostile_01 | Scavenger standing falls to HOSTILE | You've made enemies in the Drift, friend. We don't forget. | Low, unusually serious. |
| vo_rattle_rumour_01 | Now and then, while scavenger standing is NEUTRAL or better | You hear it too, out near the big gas giants? The singing? No? Never mind. | Hushed, then embarrassed. |
| vo_rattle_rumour_02 | Now and then, while scavenger standing is NEUTRAL or better | My gran said the gates were never ours. Said we just borrowed the holes. Mad old bat. Probably. | Storytelling, uneasy on "Probably." |
| vo_rattle_rumour_03 | Now and then, while scavenger standing is NEUTRAL or better | Halcyon wrecks out at the white dwarf. Nobody salvages them. Nobody comes back the same. | Spooky campfire tone. |

### 4.5 LEDGER: the induction (phase 2, 124 lines)

The guided tutorial from phase 2 of the roadmap: 39 steps in 10 modules. Each step has a start, a nudge
(once, if the player is stuck) and a done line. The lines assume the player knows nothing: each one names
the exact key or button, says where on the screen it is, and gives every other way to do the same thing.
The HUD objective repeats the instruction in short. If a control changes, the line that names it must be
re-recorded.

**Recorded:** the first 55 lines on 2026-12-03 (flow "SpaceINC - LEDGER induction lines"). Re-scripted and
re-recorded on 2026-12-03 to walk the player through every key and button: 109 new lines with Eleven v3 and
the LEDGER voice, one take each (flow "SpaceINC - LEDGER induction v2 lines"); 12 lines kept from the first
recording (skip, resume, the two already lines, the air reserve, and 7 done or nudge lines whose words
did not change). After the next QA pass, the same day, the drone drop-off step (3 lines) was added and the
graduation line re-recorded to point at the CLOSE button, in the same flow.

#### Offer, skipping, resuming and graduating

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_offer_01 | New game, with the TAKE THE INDUCTION / NO THANKS panel (once) | Halcyon policy requires every new contractor to complete the induction. Halcyon no longer exists, so the policy is unenforceable. I'd still recommend it. To begin, click the green button on the panel at the top left that says, Take the induction. To decline, click No thanks. I won't take it personally. I'll just take it down in writing. | Reading a regulation, then helpful. Dry on the last sentence. |
| vo_ledger_induction_skip_01 | The player skips the induction | Induction skipped. I've noted that you are either very experienced or very confident. We'll find out which. | Flat, faintly ominous on the last sentence. |
| vo_ledger_induction_resume_01 | A save is loaded during the induction | Resuming your induction where you left it. You were doing adequately. | Brisk. "Adequately" is a compliment. |
| vo_ledger_induction_already_01 | A step starts with its goal already met | Already done. I'll mark it complete and pretend I asked. | Dry. |
| vo_ledger_induction_already_02 | A step starts with its goal already met | You're ahead of the syllabus. Moving on. | Mildly impressed, hiding it. |
| vo_ledger_induction_air_reserve_01 | Oxygen reaches the low warning during the induction (once) | Air is low. I've released Halcyon's induction reserve. It was meant for trainees. That's you. | Calm and quick. Bad news, good news, same tone. |
| vo_ledger_induction_graduate_01 | The last step is done | Induction complete. By Halcyon standards, you are now a certified contractor. By any other standard, you are a person with a ship and a drone. It's a start. Your next goal is on the panel at the top left. Read it, then click the green Close button. If you forget anything, press Escape. In that menu, Controls lists every key, and Replay induction does all of this again. I won't tell anyone. | Ceremonial, then deadpan. Helpful on the panel. Warm on "I won't tell anyone." |

#### Flight

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_fly_01 | Step 1 (FLY) starts | Module one: flight. Press the W key on your keyboard and keep holding it down. The ship flies away from the camera. The A key flies left, D flies right, and S turns her round to fly back towards you. The arrow keys do exactly the same, for contractors who prefer arrows. Keep holding W for a few seconds. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_fly_nudge_01 | Step 1 (FLY) not done after 60 s | The ship is still parked. Put a finger on the W key, and keep it there. Parking is very safe. It is also very unprofitable. | Patient, a little pointed. |
| vo_ledger_induction_fly_done_01 | Step 1 (FLY) done | Good. You've moved, and nothing hit us. Both of those go on the form. | Ticking boxes. |
| vo_ledger_induction_afterburner_01 | Step 2 (AFTERBURNER) starts | Now, the afterburner. Keep holding W, and at the same time hold down the Shift key. Either Shift key will do. The ship goes more than twice as fast, and burns hydrogen three times as fast. Speed is expensive. Most things are. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_afterburner_nudge_01 | Step 2 (AFTERBURNER) not done after 60 s | Two keys at once. W to fly, and Shift for the afterburner. Hold them both. I believe in you, within reason. | Patient, a little pointed. |
| vo_ledger_induction_afterburner_done_01 | Step 2 (AFTERBURNER) done | Afterburner confirmed. Use it sparingly. Hydrogen doesn't grow on trees. Nothing does, out here. There are no trees. | Ticking a box. Dry. |
| vo_ledger_induction_stop_01 | Step 3 (STOP) starts | To stop, let go of every key. There is no brake. The ship slows down on its own, and stops in a couple of seconds. Halcyon removed the brakes to save money. Look at the bottom left of the screen. The speed figure drops to zero. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_stop_nudge_01 | Step 3 (STOP) not done after 60 s | Take your hands off the keyboard. All of them. The ship can't stop while you're telling it to go. | Patient, a little pointed. |
| vo_ledger_induction_stop_done_01 | Step 3 (STOP) done | Stopped. Your speed is always at the bottom left, next to the mode. The mode says manual. That means you. | Ticking a box. Dry. |

#### Camera

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_camera_turn_01 | Step 4 (CAMERA_TURN) starts | Module two: the camera. Press the Q key to turn the view one way, and the E key to turn it the other way. Or hold down the right mouse button and drag the mouse, which also tilts the view up and down. Remember, W always flies away from the camera, so turning the view changes which way is forward. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_camera_turn_nudge_01 | Step 4 (CAMERA_TURN) not done after 60 s | Have a look around. Tap Q, or tap E, or hold the right mouse button and drag. Space is mostly behind you. So is trouble. | Patient, a little pointed. |
| vo_ledger_induction_camera_turn_done_01 | Step 4 (CAMERA_TURN) done | Excellent. Now you can see what's coming. Usually invoices. | Deadpan on "Usually invoices." |
| vo_ledger_induction_camera_zoom_01 | Step 5 (CAMERA_ZOOM) starts | Now roll the mouse wheel. Roll it one way to zoom out, and the other way to zoom in. On a trackpad, slide two fingers up or down. Zoom out far enough to see the asteroid belt, the ring of small grey rocks further out from the sun. That's where the money is. Allegedly. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_camera_zoom_nudge_01 | Step 5 (CAMERA_ZOOM) not done after 60 s | The mouse wheel. The little wheel on top of your mouse. Roll it. | Patient, a little pointed. |
| vo_ledger_induction_camera_zoom_done_01 | Step 5 (CAMERA_ZOOM) done | Better. A wider view, and a wider view of our problems. | Ticking a box. Dry. |
| vo_ledger_induction_focus_away_01 | Step 6 (FOCUS_AWAY) starts | The camera can follow other things. Press the Tab key, on the left of your keyboard, and the camera moves to the sun. Press Tab again, and it moves on to each planet in turn. Hold Shift and press Tab to go back the other way. The gold line near the top left tells you what it's looking at. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_focus_away_nudge_01 | Step 6 (FOCUS_AWAY) not done after 60 s | The Tab key. Left side of the keyboard, just above Caps Lock. Press it once. | Patient, a little pointed. |
| vo_ledger_induction_focus_away_done_01 | Step 6 (FOCUS_AWAY) done | Sightseeing. Halcyon used to charge for this. | Ticking a box. Dry. |
| vo_ledger_induction_focus_home_01 | Step 7 (FOCUS_HOME) starts | Now bring the camera back to us. Click the button that says Look at ship, at the top right of the screen. It only appears while the camera is looking somewhere else. Or keep pressing Tab until it comes round to your ship again. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_focus_home_nudge_01 | Step 7 (FOCUS_HOME) not done after 60 s | We're over here. The ship. Click Look at ship at the top right, or press Tab until you find us. | Patient, a little pointed. |
| vo_ledger_induction_focus_home_done_01 | Step 7 (FOCUS_HOME) done | Welcome back. Do try not to lose the ship. It's the only one we have. | Ticking a box. Dry. |

#### Targets and the autopilot

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_target_asteroid_01 | Step 8 (TARGET_ASTEROID) starts | Module three: targets. Find the asteroid belt, the ring of grey rocks, and click one of them with the left mouse button. A card appears at the top right of the screen, showing what it's made of. The gold line will say target locked. Ignore that. It's only selected. Nobody is shooting anybody. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_target_asteroid_nudge_01 | Step 8 (TARGET_ASTEROID) not done after 60 s | Any asteroid will do. They are not shy. If you can't see them, roll the mouse wheel to zoom out, then left click a rock. | Patient, a little pointed. |
| vo_ledger_induction_target_asteroid_done_01 | Step 8 (TARGET_ASTEROID) done | Target acquired. Mostly rock, with commercial ambitions. The card lists its ores. Ore is what we sell. | Ticking a box. Dry. |
| vo_ledger_induction_go_to_01 | Step 9 (GO_TO) starts | Flying all that way by hand is tedious, so let the autopilot do it. In the top right corner of the asteroid's card, click the green button that says Go to. The ship flies there by itself. If you touch W, A, S or D, the autopilot switches off, so keep your hands still. You may hold Shift for the afterburner, if you're in a hurry. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_go_to_nudge_01 | Step 9 (GO_TO) not done after 60 s | The green Go to button, top right, on the asteroid's card. One click, and the ship does the rest. Like a chauffeur. A cheap one. | Patient, a little pointed. |
| vo_ledger_induction_go_to_done_01 | Step 9 (GO_TO) done | Autopilot engaged. Sit back. This is the only restful part of the job. | Ticking a box. Dry. |
| vo_ledger_induction_arrive_01 | Step 10 (ARRIVE) starts | Now we wait. Watch the bottom left of the screen. When we arrive, the mode changes from autopilot to orbit, and we circle the asteroid by ourselves. Don't touch the movement keys, or you'll be flying again. If you did, just click Go to again. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_arrive_nudge_01 | Step 10 (ARRIVE) not done after 120 s | Still travelling. Space is large. That was in the brochure. | Patient, a little pointed. |
| vo_ledger_induction_arrive_done_01 | Step 10 (ARRIVE) done | In orbit. Our first business premises. It's a rock. | Ticking a box. Dry. |

#### Life support

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_cargo_open_01 | Step 11 (CARGO_OPEN) starts | Module four: the dull part that keeps you alive. Press the I key to open the cargo hold. Or right click on your ship, and choose Inventory from the little menu. Or left click your ship, and press Inventory on its card. Three ways to open one cupboard. Halcyon loved a cupboard. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_cargo_open_nudge_01 | Step 11 (CARGO_OPEN) not done after 60 s | Press I. The letter I, for inventory. I'd like you to see the air you're breathing. While there is some. | Patient, a little pointed. |
| vo_ledger_induction_cargo_open_done_01 | Step 11 (CARGO_OPEN) done | That's the cargo hold. The first square is hydrogen, which the engines burn. The second is oxygen, which you burn. Now look at the bottom left of the screen: three bars, for oxygen, hydrogen and xenon. When a tank runs dry, it refills itself from the hold. Oxygen runs down even while you sit still, and when it's gone, so are you. Stations sell more. | Ticking a box. Dry. |

#### The mining drone

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_drone_select_01 | Step 12 (DRONE_SELECT) starts | Module five: the workforce. In the cargo hold, left click the mining drone. It's the fourth square along the top row, the gold one. It works for nothing and complains to no one. I'm told that's rare. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_drone_select_nudge_01 | Step 12 (DRONE_SELECT) not done after 60 s | The fourth square in the top row of the cargo hold. Left click it, once. It won't bite. It has no mouth. | Patient, a little pointed. |
| vo_ledger_induction_drone_select_done_01 | Step 12 (DRONE_SELECT) done | Selected. Notice the card at the top right now describes the drone, not the asteroid. Clicking anything in the hold does that. We'll pick the asteroid again in a moment. | Ticking a box. Dry. |
| vo_ledger_induction_drone_deploy_01 | Step 13 (DRONE_DEPLOY) starts | Now put it outside. Click the gold button marked Deploy, at the bottom right of the cargo hold window. Another way: right click the drone's square, and choose Deploy from the little menu. Either way, it launches beside the ship. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_drone_deploy_nudge_01 | Step 13 (DRONE_DEPLOY) not done after 60 s | The drone is still in the hold. It is not mining from in there. I've checked. Click Deploy, at the bottom right of the cargo window. | Patient, a little pointed. |
| vo_ledger_induction_drone_deploy_done_01 | Step 13 (DRONE_DEPLOY) done | Drone deployed. That is our entire workforce, in one unit. | Mock pride. |
| vo_ledger_induction_cargo_close_01 | Step 14 (CARGO_CLOSE) starts | Close the cargo hold now. Click the little red X in its top right corner, or press I again. Not Escape. Escape opens the main menu and pauses the game, which is restful, but unproductive. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_cargo_close_nudge_01 | Step 14 (CARGO_CLOSE) not done after 60 s | The little red X, top right of the cargo window. Or the I key again. Tidy desk, tidy mind. | Patient, a little pointed. |
| vo_ledger_induction_cargo_close_done_01 | Step 14 (CARGO_CLOSE) done | Closed. You can move any window by dragging its title bar, by the way. Personalise your workspace. It's the only perk. | Ticking a box. Dry. |
| vo_ledger_induction_reselect_01 | Step 15 (RESELECT) starts | Now left click the asteroid again, the big rock we're circling, so its card comes back at the top right. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_reselect_nudge_01 | Step 15 (RESELECT) not done after 60 s | Left click the big rock right next to us. Its card should show its ores again. | Patient, a little pointed. |
| vo_ledger_induction_reselect_done_01 | Step 15 (RESELECT) done | There it is. Right where we left it. Rocks are reliable like that. | Ticking a box. Dry. |
| vo_ledger_induction_assign_01 | Step 16 (ASSIGN) starts | Drones need orders. Under the list of ores on the asteroid's card, click the button that says Assign drones. That sends every mining drone we have. There's a longer way too. Press C for fleet command, click Set target at the bottom, and choose the asteroid from the list. Same result. More paperwork. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_assign_nudge_01 | Step 16 (ASSIGN) not done after 60 s | The drone is waiting for instructions. It will wait forever. It is very loyal, and very literal. Click Assign drones, on the asteroid's card. | Patient, a little pointed. |
| vo_ledger_induction_assign_done_01 | Step 16 (ASSIGN) done | Assigned. It mines until its own little hold is full, then flies the ore back to us, wherever we are. | Ticking a box. Dry. |
| vo_ledger_induction_fleet_open_01 | Step 17 (FLEET_OPEN) starts | Let's check on it. Press the C key to open fleet command. Each drone has a row, showing what it's doing, where, and how full it is. Tick a drone's box to give orders to that drone alone. With no boxes ticked, orders go to all of them. You can also left click a drone in space, and press Fleet command on its card. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_fleet_open_nudge_01 | Step 17 (FLEET_OPEN) not done after 60 s | C, for command. Or left click the drone in space, and press Fleet command on its card. | Patient, a little pointed. |
| vo_ledger_induction_fleet_open_done_01 | Step 17 (FLEET_OPEN) done | There's our drone. En route, then mining, then delivering. A whole career in three words. | Ticking a box. Dry. |
| vo_ledger_induction_fleet_close_01 | Step 18 (FLEET_CLOSE) starts | Close fleet command with the red X at its top right, or press C again. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_fleet_close_nudge_01 | Step 18 (FLEET_CLOSE) not done after 60 s | The X, top right of the fleet window. Or C. Management is mostly closing windows. | Patient, a little pointed. |
| vo_ledger_induction_fleet_close_done_01 | Step 18 (FLEET_CLOSE) done | Closed. The drone carries on without supervision. Unlike some. | Ticking a box. Dry. |
| vo_ledger_induction_ore_01 | Step 19 (ORE) starts | Now we wait for a delivery. When the drone drops off its ore, the gold line near the top left says so, and the ore appears in our cargo hold. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_ore_nudge_01 | Step 19 (ORE) not done after 120 s | Mining is slow. I'd recommend patience, or a second drone. Patience is cheaper. | Accountant's advice. |
| vo_ledger_induction_ore_done_01 | Step 19 (ORE) done | Ore delivered. Technically, we are now a mining company. | Ticking a box. Dry. |

#### Selling and buying

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_station_select_01 | Step 20 (STATION_SELECT) starts | Module six: money. Ore is worth nothing out here. On the right of the screen is the list of system objects. Click the tab that says Stations, then click the Trade Exchange. You can also left click a station in space, if you can find one. They're the small lit structures that circle the planets. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_station_select_nudge_01 | Step 20 (STATION_SELECT) not done after 60 s | Right side of the screen, the system objects list. The Stations tab, then the Trade Exchange. Two clicks, and the money starts talking. | Patient, a little pointed. |
| vo_ledger_induction_station_select_done_01 | Step 20 (STATION_SELECT) done | That's the Trade Exchange. It buys, it sells, it refines, and it never, ever haggles. | Ticking a box. Dry. |
| vo_ledger_induction_station_go_01 | Step 21 (STATION_GO) starts | Click Go to on the station's card, top right, just like before. To move cargo, we must be within twenty two kilometres. Until then the card says Approach, in orange. When we're close enough, it says In range, in green. The drone keeps mining, and brings the ore to us here. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_station_go_nudge_01 | Step 21 (STATION_GO) not done after 120 s | Go to, on the station's card. The autopilot knows the way. It's the only one of us who does. | Patient, a little pointed. |
| vo_ledger_induction_station_go_done_01 | Step 21 (STATION_GO) done | In range. The station will talk to us now. Mostly about money. | Dry. |
| vo_ledger_induction_hangar_open_01 | Step 22 (HANGAR_OPEN) starts | Stations rent out hangar space. Click Inventory on the station's card. Two windows open: our cargo hold, and the station's hangar beside it. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_hangar_open_nudge_01 | Step 22 (HANGAR_OPEN) not done after 60 s | Inventory, on the station's card. If the card has gone, click the Trade Exchange in the stations list again. | Patient, a little pointed. |
| vo_ledger_induction_hangar_open_done_01 | Step 22 (HANGAR_OPEN) done | Hangar open. Anything stored there is safe from pirates, debt collectors, and you. | Ticking a box. Dry. |
| vo_ledger_induction_hangar_store_01 | Step 23 (HANGAR_STORE) starts | Now move the ore across. Put the mouse on the hematite ore in our hold, the square marked H, E, M. Hold the left button down, drag it over into the hangar window, and let go. Or click it once, then click the button that says To station, at the bottom right of the cargo window. Hold Shift while you drag to move only half the stack. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_hangar_store_nudge_01 | Step 23 (HANGAR_STORE) not done after 60 s | Drag the ore from one window to the other. The hangar won't fill itself, though I have asked. | Patient, a little pointed. |
| vo_ledger_induction_hangar_store_done_01 | Step 23 (HANGAR_STORE) done | Stored. We sell from the hangar, not from the ship. Halcyon called that a process. | Ticking a box. Dry. |
| vo_ledger_induction_station_again_01 | Step 24 (STATION_AGAIN) starts | Clicking cargo swaps the card at the top right for that item. So click the Trade Exchange in the stations list again, to get the station's buttons back. Yes, again. Consistency is a virtue. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_station_again_nudge_01 | Step 24 (STATION_AGAIN) not done after 60 s | The stations list, on the right. The Trade Exchange. Click. | Patient, a little pointed. |
| vo_ledger_induction_station_again_done_01 | Step 24 (STATION_AGAIN) done | The card's back. Buy, sell, inventory, refinery. Our entire retail experience. | Ticking a box. Dry. |
| vo_ledger_induction_sell_open_01 | Step 25 (SELL_OPEN) starts | Click Sell on the station's card. The sell terminal opens in the middle of the screen. It lists everything in the station's hangar, with the price for each. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_sell_open_nudge_01 | Step 25 (SELL_OPEN) not done after 60 s | The Sell button, on the station's card. It's the one that makes us money, so I'm fond of it. | Patient, a little pointed. |
| vo_ledger_induction_sell_open_done_01 | Step 25 (SELL_OPEN) done | The sell terminal. Prices drop if you flood a market, so spread your custom around. | Ticking a box. Dry. |
| vo_ledger_induction_sell_01 | Step 26 (SELL) starts | On the hematite ore row, click Sell one, to sell a single unit, or Sell all, to sell the lot. The credits appear at the top left of the screen. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_sell_nudge_01 | Step 26 (SELL) not done after 60 s | Sell one, or sell all. All you have to do is say yes to money. | Patient, a little pointed. |
| vo_ledger_induction_sell_done_01 | Step 26 (SELL) done | Sold. Our first revenue. I've framed it. | Deadpan sentiment. |
| vo_ledger_induction_buy_open_01 | Step 27 (BUY_OPEN) starts | With that money, let's buy some air. Click Buy, on the station's card. If the card has gone, click the Trade Exchange in the stations list first. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_buy_open_nudge_01 | Step 27 (BUY_OPEN) not done after 60 s | Buy, on the station's card, right next to Sell. Spending is the easy part. | Patient, a little pointed. |
| vo_ledger_induction_buy_open_done_01 | Step 27 (BUY_OPEN) done | The buy terminal. Everything has a price. Oxygen's is very reasonable, considering the alternative. | Ticking a box. Dry. |
| vo_ledger_induction_buy_air_01 | Step 28 (BUY_AIR) starts | Find oxygen in the list. Roll the mouse wheel over the list to scroll it. Then click Buy one, or Buy five, on the oxygen row. Click the buttons, not the name. Clicking the name only shows you a description. Oxygen costs twelve credits a unit. It is the one purchase I will never question. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_buy_air_nudge_01 | Step 28 (BUY_AIR) not done after 60 s | We still need air. I'm not being dramatic. I'm being numerical. Buy one, or buy five, on the oxygen row. | Patient, a little pointed. |
| vo_ledger_induction_buy_air_done_01 | Step 28 (BUY_AIR) done | Bought. It went into the station's hangar, not into our ship. Yes, really. | Ticking a box. Dry. |
| vo_ledger_induction_air_aboard_01 | Step 29 (AIR_ABOARD) starts | Now bring the oxygen aboard. If the hangar window is closed, click Inventory on the station's card again. Then drag the oxygen, the square marked O, from the hangar into our cargo hold. Or click it once, and click To ship, at the bottom of the hangar window. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_air_aboard_nudge_01 | Step 29 (AIR_ABOARD) not done after 60 s | The air is in the hangar. We are in the ship. Drag it across, please, before this becomes a metaphor. | Patient, a little pointed. |
| vo_ledger_induction_air_aboard_done_01 | Step 29 (AIR_ABOARD) done | Air secured. You keep breathing, and I keep the receipts. | Content. |
| vo_ledger_induction_dropoff_01 | Step 30 (DROPOFF) starts | One more thing about our drone. Right now it brings its ore back to our cargo hold, so we have to fly the ore here ourselves. It can deliver straight to this station's hangar instead. On the Trade Exchange's card, click the gold button at the right end that says Drone dropoff. If the card has gone, click the Trade Exchange in the stations list first. Or press C for fleet command, click Set dropoff, and choose the Trade Exchange. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_dropoff_nudge_01 | Step 30 (DROPOFF) not done after 60 s | Drone dropoff. The gold button at the right end of the station's card. Let the drone do the commuting. | Patient, a little pointed. |
| vo_ledger_induction_dropoff_done_01 | Step 30 (DROPOFF) done | Done. The drone now delivers to the station's hangar, where we can sell the ore, or refine it, without lifting a finger. To send it back to our ship, click Drone dropoff on our own ship's card, or use Set dropoff in fleet command. | Ticking a box. Dry. |

#### The refinery

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_refinery_open_01 | Step 31 (REFINERY_OPEN) starts | Module seven: the refinery. A refinery turns raw ore into elements. Water ice gives oxygen and hydrogen, so you can make your own air instead of buying it. Click the gold Refinery button on the Trade Exchange's card. If the card has gone, click the station in the list first. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_refinery_open_nudge_01 | Step 31 (REFINERY_OPEN) not done after 60 s | Open the refinery. Buying air works, but making it is cheaper. The gold button, on the station's card. | Patient, a little pointed. |
| vo_ledger_induction_refinery_open_done_01 | Step 31 (REFINERY_OPEN) done | The refinery. It does absolutely nothing until it's wired up. Very like a new employee. | Ticking a box. Dry. |
| vo_ledger_induction_refinery_wire_01 | Step 32 (REFINERY_WIRE) starts | There are three boxes: input, refinery, and output. Join them with wires. Click the dot on the right edge of the input box, then the dot on the left edge of the refinery box. Then click the dot on the right edge of the refinery, and the dot on the left edge of the output box. Once it's wired, it takes ore from the hangar, refines it every twenty seconds for two credits a time, and puts the elements back in the hangar. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_refinery_wire_nudge_01 | Step 32 (REFINERY_WIRE) not done after 120 s | Right dot, then left dot. Input to refinery, then refinery to output. It's plumbing, with fewer leaks. | Patient, a little pointed. |
| vo_ledger_induction_refinery_wire_done_01 | Step 32 (REFINERY_WIRE) done | Wired. It refines whatever ore is in the hangar. Refined ore sells for several times what raw ore does, and you can add up to three refineries here, with plus Refinery. Close it with the X, or the Escape key. Mine ice, refine it, breathe it. Very circular. Very economical. | Ticking a box. Dry. |

#### The warp drive

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_warp_on_01 | Step 33 (WARP_ON) starts | Module eight: going fast. Close the refinery first, if it's still open. The warp drive makes the ship about twenty five times faster. Press the X key, or click the square button marked Warp, at the bottom left, beside the tank bars. Don't press W yet. The warp drive burns xenon, but only while you're moving, and a full tank lasts about three seconds. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_warp_on_nudge_01 | Step 33 (WARP_ON) not done after 60 s | The X key. Or the Warp button, bottom left. Just switch it on. We're not going anywhere. Yet. | Patient, a little pointed. |
| vo_ledger_induction_warp_on_done_01 | Step 33 (WARP_ON) done | Warp drive on. With it on, W and Go to cover in seconds what took minutes. Spare xenon costs two hundred and ten credits a unit. So, sparingly. | Ticking a box. Dry. |
| vo_ledger_induction_warp_off_01 | Step 34 (WARP_OFF) starts | Now press X again, or click the Warp button again, to switch it off. On a long autopilot trip, it switches itself off when you arrive. And keep some xenon in reserve. The jump drive, for travelling between star systems, needs a full tank. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_warp_off_nudge_01 | Step 34 (WARP_OFF) not done after 60 s | X again. Off. Before you sneeze on the W key. | Patient, a little pointed. |
| vo_ledger_induction_warp_off_done_01 | Step 34 (WARP_OFF) done | Warp off. Xenon preserved. Accounting thanks you. | Ticking a box. Dry. |

#### The galaxy

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_map_open_01 | Step 35 (MAP_OPEN) starts | Module nine: the galaxy. Press the M key to open the galaxy map. Sixteen star systems. Look all you like, but don't click a star, and don't press the number keys. A safe system jumps us there immediately, and burns a full tank of xenon. A dangerous one asks first. Sensible of it. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_map_open_nudge_01 | Step 35 (MAP_OPEN) not done after 60 s | M, for map. Looking is free. Clicking is not. | Patient, a little pointed. |
| vo_ledger_induction_map_open_done_01 | Step 35 (MAP_OPEN) done | The known galaxy. Hold the right mouse button and drag to move around it, and roll the wheel to zoom. Most of it is someone else's problem. | Ticking a box. Dry. |
| vo_ledger_induction_map_close_01 | Step 36 (MAP_CLOSE) starts | Close the map with M, or with Escape. Now, the cheap way to travel. Every system has jump gates at its far edge. Left click a gate in space, use Go to, and when you're close, press J. Gates cost nothing. Halcyon built them before it learned to charge. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_map_close_nudge_01 | Step 36 (MAP_CLOSE) not done after 60 s | M again, or Escape. The map will still be there later. Maps are like that. | Patient, a little pointed. |
| vo_ledger_induction_map_close_done_01 | Step 36 (MAP_CLOSE) done | Back home. Such as it is. | Ticking a box. Dry. |

#### The company

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_comms_log_01 | Step 37 (COMMS_LOG) starts | Module ten: paperwork. If you missed something I said, press the L key. The comms log keeps every message. Roll the mouse wheel to scroll it, and press L again, or Escape, to close it. The N key, by the way, opens the factions window: who likes us, and who doesn't. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_comms_log_nudge_01 | Step 37 (COMMS_LOG) not done after 60 s | L, for log. I've said a great deal. It's all in there. | Patient, a little pointed. |
| vo_ledger_induction_comms_log_done_01 | Step 37 (COMMS_LOG) done | My collected works. Light reading, for the long hauls. | Ticking a box. Dry. |
| vo_ledger_induction_build_01 | Step 38 (BUILD) starts | Press B to open the build menu. These are the structures we can put in orbit: bases, storage depots, factories, defences. You click one, click in space to place it, and then builder drones assemble it from parts. Builder drones cost a hundred and twenty eight thousand credits. So, for now, it's a catalogue. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_build_nudge_01 | Step 38 (BUILD) not done after 60 s | B, for build. Or for budget, which is what's stopping us. | Patient, a little pointed. |
| vo_ledger_induction_build_done_01 | Step 38 (BUILD) done | Ambitions noted. Close it with the red X at its top right, or press B again. | Ticking a box. Dry. |
| vo_ledger_induction_fitting_01 | Step 39 (FITTING) starts | Last module: defence. Press F, or left click our ship and press Fitting on its card. Weapons and shields are fitted by dragging them from the cargo hold onto a slot. We start with none. In a fight, T targets the nearest hostile, G opens fire, O circles the target, K keeps your distance, and R uses a repair kit. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_induction_fitting_nudge_01 | Step 39 (FITTING) not done after 60 s | F, for fitting. Not for anything else. Halcyon was very clear about that. | Patient, a little pointed. |
| vo_ledger_induction_fitting_done_01 | Step 39 (FITTING) done | Empty slots. A peaceful ship, by budget rather than by choice. Close it with the red X, or press F again. | Ticking a box. Dry. |

### 4.6 LEDGER: combat training (39 lines)

The second tour, offered once the induction is over: at the first scavenger sighting, or ten minutes on,
whichever is first. It fits the one weapon a new player can afford (the autocannon, 1,500 CR) and
practises on the derelict drone hulk beyond the Sol trade exchange, which never fires back. Same rules
as the induction: every line names the exact key or button and the other ways to do the same thing.

**Recorded:** yes, with Eleven v3 and the LEDGER voice, one take each.

#### Offer, skipping, resuming and graduating

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_combat_offer_01 | Combat training is offered: the first scavenger sighting, or 10 minutes after the induction (once) | Sooner or later, something out here will shoot at us. Halcyon wrote a combat training module for exactly that moment. It needs fifteen hundred credits for a gun, and a little patience. To begin, click the green button on the panel at the top left that says, Take the training. Or click No thanks, and learn under fire. It's quicker. It's also final. | Matter-of-fact, then dry. Deadpan on "It's also final." |
| vo_ledger_combat_skip_01 | The player skips combat training | Combat training skipped. I've updated your file to say, learns by doing. I've also updated our insurance. Upwards. | Noting it down. Dry on "Upwards." |
| vo_ledger_combat_resume_01 | A save is loaded during combat training | Resuming combat training. The hulk is still there. It's very patient. | Brisk. |
| vo_ledger_combat_already_01 | A step starts with its goal already met | Already done. I'll put that down to natural talent. | Mildly impressed. |
| vo_ledger_combat_already_02 | A step starts with its goal already met | You're ahead of the syllabus. The syllabus is relieved. | Dry. |
| vo_ledger_combat_graduate_01 | The last step is done | Combat training complete. The hulk was the easy part. Real hostiles shoot back. When they do, a red warning appears at the top left. Press R to use a repair kit, if we have one, or click Repair hull on a station's card. Hold Shift to outrun them, or press X to warp away. And if our hull reaches zero, we're towed to a station, for a quarter of our credits. Your next goal is on the panel at the top left. Read it, then click the green Close button. | Ceremonial at first, then a quick, clear briefing. Helpful on the panel. |

#### The armoury

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_combat_armoury_01 | Step 1 (ARMOURY) starts | Combat training, module one: the armoury. Press the F key to open ship fitting. Or left click our ship, and click Fitting on its card. There are three weapon slots and two shield slots, and all of them are empty. Halcyon called this a non-aggressive posture. Everyone else calls it unarmed. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_combat_armoury_nudge_01 | Step 1 (ARMOURY) not done after 60 s | F, for fitting. The window that shows exactly how unarmed we are. | Patient, a little pointed. |
| vo_ledger_combat_armoury_done_01 | Step 1 (ARMOURY) done | Three weapon slots. Three empty. Let's fix one. Close the window with the red X at its top right, or press F again. | Ticking a box. Dry. |
| vo_ledger_combat_market_01 | Step 2 (MARKET) starts | Weapons are sold at trade exchanges. Open the System objects list at the right of the screen, click the Stations tab, and left click a trade exchange. Click Go to on its card at the top right, and the autopilot takes us there. When we arrive, click Buy on the same card. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_combat_market_nudge_01 | Step 2 (MARKET) not done after 90 s | A trade exchange. Left click it, click Go to, and when we get there, click Buy. Shopping. The one thing Halcyon trained everybody to do. | Patient, a little pointed. |
| vo_ledger_combat_market_done_01 | Step 2 (MARKET) done | The market terminal. Every weapon here costs more than we'd like, so we'll start with the cheapest. | Ticking a box. Dry. |
| vo_ledger_combat_buy_gun_01 | Step 3 (BUY_GUN) starts | Scroll down the list until you find the Autocannon. It costs fifteen hundred credits, and it's the only weapon we can afford. Click Buy one, at the right of its row. It goes into this station's hangar, not into our hold. If we're short of credits, mine and sell some ore first. I'll wait. I'm good at waiting. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_combat_buy_gun_nudge_01 | Step 3 (BUY_GUN) not done after 120 s | The Autocannon. Fifteen hundred credits. Click Buy one, on the right of its row. If we can't afford it, mine and sell ore until we can. | Patient, a little pointed. |
| vo_ledger_combat_buy_gun_done_01 | Step 3 (BUY_GUN) done | Purchased. Our first weapon. I've filed it under assets. Or liabilities, depending on your aim. | Ticking a box. Dry. |
| vo_ledger_combat_fit_gun_01 | Step 4 (FIT_GUN) starts | Now fit it. Click Inventory on the station's card to open its hangar, then press F to open ship fitting beside it. Hold the left mouse button down on the Autocannon in the hangar, drag it onto one of the three weapon slots, and let go. Or drag it into the cargo hold first, and from there onto the slot. Same result. More steps. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_combat_fit_gun_nudge_01 | Step 4 (FIT_GUN) not done after 60 s | Station hangar open, ship fitting open, then drag the Autocannon onto a weapon slot. Click, hold, move, let go. Like filing, but louder. | Patient, a little pointed. |
| vo_ledger_combat_fit_gun_done_01 | Step 4 (FIT_GUN) done | Fitted. Our weapons fire by themselves at whatever we lock on to, once it's in range. Close both windows with their red X buttons. | Ticking a box. Dry. |

#### The safety catch

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_combat_hold_fire_01 | Step 5 (HOLD_FIRE) starts | Module two: the safety catch. Our weapons fire on their own as soon as a target is locked and in range. Press the G key, and they go on hold, and won't fire at anything. Press G again, and they're free to fire. Press G once now. We're about to point the gun at something, and I'd like it to stay pointed, not fired, until I say so. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_combat_hold_fire_nudge_01 | Step 5 (HOLD_FIRE) not done after 60 s | G. Once. Weapons on hold. It's the one key that makes Halcyon's insurers less nervous. | Patient, a little pointed. |
| vo_ledger_combat_hold_fire_done_01 | Step 5 (HOLD_FIRE) done | Weapons on hold. The status line says so, and so will the target panel, once we have a target. | Ticking a box. Dry. |

#### Targets

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_combat_lock_01 | Step 6 (LOCK) starts | Module three: targets. Beyond the Sol trade exchange drifts a derelict drone hulk. It's Halcyon property, it doesn't shoot back, and nobody will miss it. Open the System objects list, click the Ships tab, and click Derelict drone hulk. Or left click it in space. Selecting a target also locks on to it, and the T key locks on to whatever is nearest. Watch the panel at the bottom left fill up as the lock takes hold. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_combat_lock_nudge_01 | Step 6 (LOCK) not done after 90 s | The derelict drone hulk, in the Sol system. System objects list, Ships tab, then click it. Or press T. It won't fight back. It's the ideal colleague. | Patient, a little pointed. |
| vo_ledger_combat_lock_done_01 | Step 6 (LOCK) done | Locked. The panel at the bottom left shows the hulk's shield and hull, how far away it is, and whether each weapon can reach it. | Ticking a box. Dry. |
| vo_ledger_combat_close_in_01 | Step 7 (CLOSE_IN) starts | The Autocannon reaches thirty six kilometres. Click Go to on the hulk's card at the top right, and the autopilot flies us there. Or fly yourself, with W. Watch the target panel at the bottom left. When the Autocannon's line stops saying out of range, and shows a chance to hit instead, we're close enough. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_combat_close_in_nudge_01 | Step 7 (CLOSE_IN) not done after 60 s | Closer. Click Go to on the hulk's card, or hold W. The target panel tells you when we're in range. | Patient, a little pointed. |
| vo_ledger_combat_close_in_done_01 | Step 7 (CLOSE_IN) done | In range. The gun would be firing now, if it weren't on hold. That's the hold working. | Ticking a box. Dry. |

#### Firing

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_combat_open_fire_01 | Step 8 (OPEN_FIRE) starts | Module four: firing. Press G again. Weapons free. The Autocannon fires on its own, as fast as it can, for as long as the target is locked and in range. You don't aim. You don't click. You watch the numbers go down. It's a lot like accounting. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_combat_open_fire_nudge_01 | Step 8 (OPEN_FIRE) not done after 60 s | G. Weapons free. You are the only thing standing between that hulk and its retirement. | Patient, a little pointed. |
| vo_ledger_combat_open_fire_done_01 | Step 8 (OPEN_FIRE) done | Firing. Watch the hulk's shield go first, then its hull. | Ticking a box. Dry. |
| vo_ledger_combat_orbit_01 | Step 9 (ORBIT) starts | A ship that sits still is easy to hit. Press the O key, and the autopilot circles the locked target, just inside our weapons' range. Press K instead, and it holds still at our longest range, which is safer against short range guns. Press O now. The hulk won't shoot back, but practise as if it might. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_combat_orbit_nudge_01 | Step 9 (ORBIT) not done after 60 s | O, for orbit. We circle. They miss. In theory. The hulk doesn't shoot, but humour me. | Patient, a little pointed. |
| vo_ledger_combat_orbit_done_01 | Step 9 (ORBIT) done | Orbiting. Keep circling, and keep firing. | Ticking a box. Dry. |
| vo_ledger_combat_destroy_01 | Step 10 (DESTROY) starts | Now we wait. The hulk's shield recharges, so a single Autocannon takes a while to get through. Keep the lock, keep weapons free, and stay in range. If the panel says out of range, press O again. If it says weapons on hold, press G. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_combat_destroy_nudge_01 | Step 10 (DESTROY) not done after 120 s | Still there? Check the target panel. Locked, in range, weapons free. If any of those is missing, that's the problem. If none is, it's just slow. So am I, some days. | Patient, a little pointed. |
| vo_ledger_combat_destroy_done_01 | Step 10 (DESTROY) done | Target destroyed. A fresh hulk drifts in a minute and a half later, if you want to do it again. Halcyon had a lot of them. | Ticking a box. Dry. |

#### Salvage

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_combat_salvage_01 | Step 11 (SALVAGE) starts | Module five: the paperwork. Destroyed things leave wrecks, and wrecks hold salvage, which sells. Left click the wreck where the hulk was, and click Salvage all wrecks on its card, and our mining drones go and strip it. Or press C for fleet command, and choose Salvage wrecks. The mining drone has to be out in space. If it's in the hold, deploy it first, as you did in the induction. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_combat_salvage_nudge_01 | Step 11 (SALVAGE) not done after 90 s | The wreck. Left click it, then Salvage all wrecks on its card. Or press C, then Salvage wrecks. Nothing goes to waste out here. Except, occasionally, contractors. | Patient, a little pointed. |
| vo_ledger_combat_salvage_done_01 | Step 11 (SALVAGE) done | Salvage under way. That's the whole combat cycle. Target, close in, fire, collect. | Ticking a box. Dry. |

### 4.7 LEDGER: the fabrication course (51 lines)

The third tour, offered once combat training is over or skipped, and then when the player has 250,000 CR
(the cheapest blueprint) and has found the Sol fabrication yard, or has placed a proto structure. It covers
blueprints, the factory, the build menu and builder drones. A player who cannot yet afford a builder drone
(128,000 CR) finishes at that step, and the graduation line and homework cover the rest.

**Recorded:** yes, with Eleven v3 and the LEDGER voice, one take each.

#### Offer, skipping, resuming and graduating

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_fab_offer_01 | The fabrication course is offered: 250,000 CR and the yard found, or a proto structure placed (once) | We've reached what Halcyon used to call vertical integration. It means making things ourselves, instead of paying someone else to. The Sol fabrication yard sells blueprints and runs factories, and I can show you how. To begin, click the green button on the panel at the top left that says, Take the course. Or click No thanks. The yard will still be there. It's bolted to Mars. | A corporate phrase, quoted with distaste, then plain and helpful. Dry on the last line. |
| vo_ledger_fab_skip_01 | The player skips the fabrication course | Fabrication course skipped. I'll assume you've read the manual. There isn't one, so that's impressive. | Dry. |
| vo_ledger_fab_resume_01 | A save is loaded during the fabrication course | Resuming the fabrication course. The factory hasn't moved. Factories rarely do. | Brisk. |
| vo_ledger_fab_already_01 | A step starts with its goal already met | Already done. Halcyon would have promoted you, and then made you redundant. | Dry. |
| vo_ledger_fab_already_02 | A step starts with its goal already met | Done before I asked. I'll stop asking. No, I won't. | Dry, self-aware. |
| vo_ledger_fab_graduate_01 | The last step is done, or the player cannot yet afford a builder drone | Fabrication course complete. That's the whole chain. Ore to the refinery, materials to the factory, parts to the builders, and a structure in orbit. Most structures need parts from more than one blueprint, so in time you'll want more blueprints, and more factories. Your next goal is on the panel at the top left. Read it, then click the green Close button. Then go and build something. I'll handle the paperwork. | Summing up, quietly proud. Helpful on the panel. |

#### The yard

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_fab_find_yard_01 | Step 1 (FIND_YARD) starts | Fabrication, module one: the yard. The Sol fabrication yard is in the Sol system, in orbit around Mars. Open the System objects list at the right of the screen, click the Stations tab, and left click Sol fabrication yard. Or left click the station itself in space. Its card opens at the top right. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_find_yard_nudge_01 | Step 1 (FIND_YARD) not done after 90 s | The Sol fabrication yard. It's in the Stations tab of the System objects list. It's the one that isn't a trade exchange. | Patient, a little pointed. |
| vo_ledger_fab_find_yard_done_01 | Step 1 (FIND_YARD) done | That's the yard. Where a trade exchange has a Refinery button, the yard has a Factory button. That's the difference. | Ticking a box. Dry. |
| vo_ledger_fab_go_yard_01 | Step 2 (GO_YARD) starts | Click Go to on the yard's card, and the autopilot takes us there. If it's a long way, press X on the way to warp, and X again to drop out. When we arrive, the ship circles the station. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_go_yard_nudge_01 | Step 2 (GO_YARD) not done after 120 s | Go to, on the yard's card, top right. Then sit back. The autopilot is our most reliable member of staff. | Patient, a little pointed. |
| vo_ledger_fab_go_yard_done_01 | Step 2 (GO_YARD) done | Arrived. We can trade with the yard now. | Ticking a box. Dry. |

#### Blueprints

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_fab_bp_market_01 | Step 3 (BP_MARKET) starts | Module two: blueprints. Click Buy on the yard's card. The yard doesn't sell ore or air. It sells blueprints. A blueprint tells a factory how to make one thing, and you can use it as often as you like. They aren't cheap. Knowledge never is. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_bp_market_nudge_01 | Step 3 (BP_MARKET) not done after 60 s | Buy, on the yard's card. Window shopping counts, for this step. | Patient, a little pointed. |
| vo_ledger_fab_bp_market_done_01 | Step 3 (BP_MARKET) done | The blueprint list. Each one names what it makes. The prices are large, and correct. I checked. | Ticking a box. Dry. |
| vo_ledger_fab_buy_bp_01 | Step 4 (BUY_BP) starts | Pick a blueprint, and click Buy one on its row. The Wire harness blueprint is the cheapest, at two hundred and fifty thousand credits. It turns copper and carbon into wire harnesses, and nearly every structure needs those. Like everything bought at a station, it goes into the station's hangar. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_buy_bp_nudge_01 | Step 4 (BUY_BP) not done after 120 s | Click Buy one on a blueprint's row. The Wire harness is the cheapest. If we can't afford one yet, it'll still be here when we can. | Patient, a little pointed. |
| vo_ledger_fab_buy_bp_done_01 | Step 4 (BUY_BP) done | A blueprint. Our first piece of intellectual property. Halcyon's lawyers would be thrilled, if they still had jobs. | Ticking a box. Dry. |
| vo_ledger_fab_hangar_01 | Step 5 (HANGAR) starts | Click Inventory on the yard's card, and the station's hangar opens. The blueprint is in there. Leave it there. The factory only uses what's in this station's hangar, so the materials will have to go in there too. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_hangar_nudge_01 | Step 5 (HANGAR) not done after 60 s | Inventory, on the yard's card. The hangar. Where the blueprint went. | Patient, a little pointed. |
| vo_ledger_fab_hangar_done_01 | Step 5 (HANGAR) done | There it is. Close the hangar with its red X when you're ready. | Ticking a box. Dry. |

#### The factory

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_fab_open_factory_01 | Step 6 (OPEN_FACTORY) starts | Module three: the factory. Click the cyan Factory button on the yard's card. The window shows the factory floor. Two inputs on the left, an assembler in the middle, and an output on the right, already wired together, and already switched on. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_open_factory_nudge_01 | Step 6 (OPEN_FACTORY) not done after 60 s | Factory. The cyan button on the yard's card. | Patient, a little pointed. |
| vo_ledger_fab_open_factory_done_01 | Step 6 (OPEN_FACTORY) done | The factory floor. The inputs take materials from the hangar. The assembler makes things. The output puts them back in the hangar. | Ticking a box. Dry. |
| vo_ledger_fab_set_bp_01 | Step 7 (SET_BP) starts | Click the box at the top of the assembler, the one that says Select blueprint. A list drops down, with every blueprint in the hangar or in our hold. Click ours. The assembler now shows what one job makes, and, beside its ports on the left, what each job needs. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_set_bp_nudge_01 | Step 7 (SET_BP) not done after 60 s | The assembler, in the middle. Click Select blueprint at its top, then click the blueprint. It's a menu. You've used menus. | Patient, a little pointed. |
| vo_ledger_fab_set_bp_done_01 | Step 7 (SET_BP) done | Set. Read the labels on the left of the assembler. That's the shopping list for one job. | Ticking a box. Dry. |

#### Materials

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_fab_first_job_01 | Step 8 (FIRST_JOB) starts | Module four: materials. The assembler starts a job by itself as soon as everything it needs is in this station's hangar. For a wire harness, that's six copper and three carbon. The refinery makes them from ore, or a trade exchange sells them. Bring them here in the cargo hold, open the yard's hangar, and drag them across. The gold bar under the assembler fills as it works, and the finished parts go into the hangar. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_first_job_nudge_01 | Step 8 (FIRST_JOB) not done after 300 s | The assembler is waiting for materials. They have to be in this station's hangar, not in our hold. Open the hangar, and drag them across from the cargo hold. And check the inputs on the left say Any mat, or the right material. | Patient, a little pointed. |
| vo_ledger_fab_first_job_done_01 | Step 8 (FIRST_JOB) done | First job done. The parts are in the hangar. That's a factory. It never stops, unless it runs out of something. Like me. | Ticking a box. Dry. |
| vo_ledger_fab_close_factory_01 | Step 9 (CLOSE_FACTORY) starts | Close the factory with the red X at its top right. It keeps running while it's closed, for as long as there are materials in the hangar. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_close_factory_nudge_01 | Step 9 (CLOSE_FACTORY) not done after 60 s | The red X, at the top right of the factory window. | Patient, a little pointed. |
| vo_ledger_fab_close_factory_done_01 | Step 9 (CLOSE_FACTORY) done | Closed, and still working. The best kind of employee. | Ticking a box. Dry. |

#### Construction

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_fab_build_menu_01 | Step 10 (BUILD_MENU) starts | Module five: construction. Parts are for building. Press B to open the build menu. It lists every structure we can put in orbit, and the parts each one needs. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_build_menu_nudge_01 | Step 10 (BUILD_MENU) not done after 60 s | B, for build. We're making the parts. Now we need somewhere to put them. | Patient, a little pointed. |
| vo_ledger_fab_build_menu_done_01 | Step 10 (BUILD_MENU) done | The catalogue. Each row has a Place button. | Ticking a box. Dry. |
| vo_ledger_fab_place_01 | Step 11 (PLACE) starts | Click the row of the structure you want. The storage depot needs the fewest parts. Then left click a clear spot in space, away from stations and asteroids, to place it. Placing it is free. A frame appears, called a proto structure, waiting for its parts. Right click, or press Escape, if you change your mind. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_place_nudge_01 | Step 11 (PLACE) not done after 60 s | Click a row in the build menu, then click in space. Placing costs nothing. Building is where the costs come in. | Patient, a little pointed. |
| vo_ledger_fab_place_done_01 | Step 11 (PLACE) done | Placed. A proto structure. A promise, made of scaffolding. | Ticking a box. Dry. |
| vo_ledger_fab_materials_01 | Step 12 (MATERIALS) starts | Left click the proto structure. Its card shows how many parts it has, out of how many it needs, and which part it needs next. Click Materials on the card for the full list. Every part, delivered and still to come. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_materials_nudge_01 | Step 12 (MATERIALS) not done after 60 s | The proto structure. Left click it, then click Materials on its card. | Patient, a little pointed. |
| vo_ledger_fab_materials_done_01 | Step 12 (MATERIALS) done | The shopping list. Every part on it comes from a factory. Ours, if you have the blueprints. | Ticking a box. Dry. |

#### Builders

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_fab_get_builder_01 | Step 13 (GET_BUILDER) starts | Module six: builders. Only builder drones can fit parts to a structure. Buy one at a trade exchange, for a hundred and twenty eight thousand credits. It goes into the station's hangar, so click Inventory on the station's card to open the hangar, press I to open the cargo hold, and drag the drone across. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_get_builder_nudge_01 | Step 13 (GET_BUILDER) not done after 180 s | A builder drone, from a trade exchange. Then drag it from the hangar into the cargo hold. Exactly like the air, in the induction. | Patient, a little pointed. |
| vo_ledger_fab_get_builder_done_01 | Step 13 (GET_BUILDER) done | A builder drone. Our first employee who actually builds things. The rest of us supervise. | Ticking a box. Dry. |
| vo_ledger_fab_deploy_builder_01 | Step 14 (DEPLOY_BUILDER) starts | Press I to open the cargo hold. Right click the builder drone, and click Deploy. Or click it once, and click Deploy at the bottom of the window. It flies out and follows the ship. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_deploy_builder_nudge_01 | Step 14 (DEPLOY_BUILDER) not done after 60 s | Cargo hold, I. Right click the builder drone, then click Deploy. | Patient, a little pointed. |
| vo_ledger_fab_deploy_builder_done_01 | Step 14 (DEPLOY_BUILDER) done | Deployed. It follows us until it's given a job. | Ticking a box. Dry. |
| vo_ledger_fab_assign_01 | Step 15 (ASSIGN) starts | Left click the proto structure, and click Assign builders on its card. Or press C for fleet command, and choose the structure's build order. The builders fetch parts from our cargo hold first, then from any station hangar in this system, and fit them one at a time. | Clear and unhurried: giving instructions, one at a time. Dry on the joke. |
| vo_ledger_fab_assign_nudge_01 | Step 15 (ASSIGN) not done after 60 s | Assign builders, on the proto structure's card. Or press C, then its build order. They can't start until they're told. Neither could Halcyon. | Patient, a little pointed. |
| vo_ledger_fab_assign_done_01 | Step 15 (ASSIGN) done | Builders assigned. They'll build as fast as the parts arrive. | Ticking a box. Dry. |

### 4.8 LEDGER: the two-drone lesson (15 lines)

A short tour, offered once the induction is over and two mining drones are out in the same system. It shows
how to tick one drone in fleet command so each drone can be sent to its own asteroid.

**Recorded:** yes, with Eleven v3 and the LEDGER voice, one take each.

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_two_miners_offer_01 | Two mining drones are out in one system (the lesson is offered) | Two mining drones, both in this system. Right now, every order we give goes to both of them, so they'll mine the same rock and queue politely. I can show you how to give each one its own asteroid. Click the green button on the panel at the top left that says Show me. Or click No thanks. | Friendly suggestion. Helpful on the panel. |
| vo_ledger_two_miners_skip_01 | The player skips the lesson | Lesson skipped. They'll share a rock. It builds team spirit. | Dry. |
| vo_ledger_two_miners_resume_01 | A loaded game carries on with the lesson | Back to the two drones. They've been waiting. Drones are good at that. | Warm, deadpan. |
| vo_ledger_two_miners_graduate_01 | The last step is done | That's it. Two drones, two asteroids, twice the ore. Tick boxes in fleet command whenever you want to order some drones and not the others. Untick them all, and orders go to everyone again. Read the panel at the top left, then click the green Close button. | Summing up, quietly proud. Helpful on the panel. |
| vo_ledger_two_miners_already_01 | A step starts with its goal already met | Already done. I'll update your file. Favourably. | Dry, approving. |
| vo_ledger_two_miners_already_02 | A step starts with its goal already met | Done already. Efficiency like that gets noticed. By me, mostly. | Dry, self-aware. |
| vo_ledger_two_miners_fleet_open_01 | Step 1 (FLEET_OPEN) starts | Press C to open fleet command. Both drones are on the list, one row each. | Clear and unhurried. |
| vo_ledger_two_miners_fleet_open_nudge_01 | Step 1 (FLEET_OPEN) not done after 60 s | C, for command. The window with all our drones in it. | Patient, a little pointed. |
| vo_ledger_two_miners_fleet_open_done_01 | Step 1 (FLEET_OPEN) done | There they are. Two drones, one list. | Ticking a box. Dry. |
| vo_ledger_two_miners_tick_one_01 | Step 2 (TICK_ONE) starts | Tick the box at the left of one drone's row. With a box ticked, orders go to that drone alone. With no boxes ticked, they go to everyone. | Clear and unhurried. |
| vo_ledger_two_miners_tick_one_nudge_01 | Step 2 (TICK_ONE) not done after 60 s | One box. The square at the left of a row. Just the one. | Patient, a little pointed. |
| vo_ledger_two_miners_tick_one_done_01 | Step 2 (TICK_ONE) done | One drone ticked. It's listening. The other one isn't. | Ticking a box. Dry. |
| vo_ledger_two_miners_split_01 | Step 3 (SPLIT) starts | Now left click an asteroid, and click Assign drones on its card. Only the ticked drone goes. Then untick it, tick the other drone, pick a different asteroid, and click Assign drones again. | Clear and unhurried: giving instructions, one at a time. |
| vo_ledger_two_miners_split_nudge_01 | Step 3 (SPLIT) not done after 150 s | Asteroid, then Assign drones. Then swap the ticks, pick another asteroid, and assign again. Two drones, two rocks. | Patient, a little pointed. |
| vo_ledger_two_miners_split_done_01 | Step 3 (SPLIT) done | Two drones, two asteroids. That's twice the ore, and half the queuing. | Ticking a box. Pleased. |

### 4.9 Contracts and company rank (phase 3, 23 lines)

Recorded 2026-12-04 with Eleven v3, one take each, LEDGER's and Okafor's usual settings.

#### LEDGER (15 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_contract_accepted_01 | A contract is accepted (quiet 3 min after) | Contract accepted. I've opened a new column for it. It's very excited, for a column. | Dry, businesslike. |
| vo_ledger_contract_accepted_02 | A contract is accepted (quiet 3 min after) | Signed and filed. We now owe someone something, which is how business works. | Dry, businesslike. |
| vo_ledger_contract_accepted_03 | A contract is accepted (quiet 3 min after) | Contract logged. The clock is running. I'd hurry, but politely. | Dry, businesslike. |
| vo_ledger_contract_complete_01 | A contract is completed (quiet 2 min after) | Contract complete. Payment received. I've counted it twice, for the pleasure. | Deadpan satisfaction. |
| vo_ledger_contract_complete_02 | A contract is completed (quiet 2 min after) | Done and paid. I'd celebrate, but I've already filed the receipt, and that was the celebration. | Deadpan satisfaction. |
| vo_ledger_contract_complete_03 | A contract is completed (quiet 2 min after) | Another contract closed. Our reputation improves. So does my mood, though nobody asked. | Deadpan satisfaction. |
| vo_ledger_contract_failed_01 | A contract fails or is abandoned | Contract failed. I've moved it to the column we don't talk about. | Flat. Bad news in the same tone as good. |
| vo_ledger_contract_failed_02 | A contract fails or is abandoned | We missed that one. The penalty is small. My disappointment is itemised. | Flat. Bad news in the same tone as good. |
| vo_ledger_contract_failed_03 | A contract fails or is abandoned | Contract lost. I'll update the books, and sigh quietly in binary. | Flat. Bad news in the same tone as good. |
| vo_ledger_contract_expiring_01 | A contract has 10 minutes left | Ten minutes left on a contract. I mention it only because I'll be the one writing the apology. | Flat, faintly pointed. |
| vo_ledger_contract_expiring_02 | A contract has 10 minutes left | A contract is running short on time. Unlike me, it can't be rebooted. | Flat, faintly pointed. |
| vo_ledger_contract_expiring_03 | A contract has 10 minutes left | Gentle reminder: a deadline approaches. The less gentle reminder is in five minutes. | Flat, faintly pointed. |
| vo_ledger_rank_licensed_01 | The company reaches rank 2, Licensed Contractor | We're a licensed contractor. The registry wants a company name and some colours. So, frankly, do I. | Dry, quietly proud. |
| vo_ledger_rank_charter_01 | The company reaches rank 3, Charter Company | Charter Company. Halcyon would be proud. Halcyon would also be insolvent, so let's not dwell. | Dry, quietly proud. |
| vo_ledger_livery_chosen_01 | The company name and livery are chosen (once) | Noted. New name and colours on file. The drones look very smart. They won't admit it. | Dry, secretly pleased. |

#### Officer Okafor (8 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_okafor_contract_complete_01 | A large Federation contract is completed | Contract complete. The Bureau is impressed, which I'm told happens roughly once a fiscal year. | Warm, a little weary, genuinely pleased. |
| vo_okafor_contract_complete_02 | A large Federation contract is completed | Received in full and on time. I had to find a form for that. It was at the bottom of the pile. | Warm, a little weary, genuinely pleased. |
| vo_okafor_contract_complete_03 | A large Federation contract is completed | Excellent work. Your payment is approved. Please don't tell the other contractors how quickly. | Warm, a little weary, genuinely pleased. |
| vo_okafor_contract_failed_01 | A Federation contract fails or is abandoned | That contract has lapsed. I've marked it regrettable. There's a box for it. | Gentle exasperation, never cross. |
| vo_okafor_contract_failed_02 | A Federation contract fails or is abandoned | The Bureau notes the contract was not completed. I note it too. Less formally. | Gentle exasperation, never cross. |
| vo_okafor_contract_failed_03 | A Federation contract fails or is abandoned | Contract cancelled. It happens. Just, please, don't let it happen in my queue again. | Gentle exasperation, never cross. |
| vo_okafor_rank_licensed_01 | The company reaches rank 2, Licensed Contractor | Congratulations. The Bureau has issued your contractor's licence. Frame it. You'll need it at every desk. | Official, sincere, a smile in it. |
| vo_okafor_rank_charter_01 | The company reaches rank 3, Charter Company | Your charter is recognised. You're a proper company now. Do try to act like one, at least on paper. | Official, sincere, a smile in it. |

### 4.10 Discoveries and the Archive (phase 4, 18 lines)

Recorded 2026-12-04 with Eleven v3, one take each, LEDGER's usual settings.

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_signal_detected_01 | Hidden sites in a system show as signals (quiet 2 min after) | Unidentified signal in this system. Probably junk. Possibly history. Hold V near it and we'll find out. | Dry, curious. |
| vo_ledger_signal_detected_02 | Hidden sites in a system show as signals (quiet 2 min after) | Something out there is answering a call nobody's made in a century. I've marked the rough area. | Dry, curious. |
| vo_ledger_signal_detected_03 | Hidden sites in a system show as signals (quiet 2 min after) | New return on the scope. Not a rock, not a ship. I'm intrigued, which for me is quite loud. | Dry, curious. |
| vo_ledger_dead_station_01 | A survey scan identifies a dead station (once) | A station. Dark, cold and still technically someone's property. Ours, if nobody's looking. | Hushed, wary, dry. |
| vo_ledger_dead_station_02 | A survey scan identifies a dead station (once) | Life support's been off for a very long time. Let's not stay for tea. | Hushed, wary, dry. |
| vo_ledger_site_found_01 | A survey scan identifies a site (quiet 1 min after) | Signal identified. Logging it, naming it and quietly hoping it's valuable. | Pleased, matter-of-fact. |
| vo_ledger_site_found_02 | A survey scan identifies a site (quiet 1 min after) | Scan complete. It's real, it's old, and it's on the chart now. | Pleased, matter-of-fact. |
| vo_ledger_site_found_03 | A survey scan identifies a site (quiet 1 min after) | There you are. Whatever you are. Approach within salvage range and we'll ask it politely. | Pleased, matter-of-fact. |
| vo_ledger_site_salvaged_01 | The ship salvages a site, or an anomaly is read (quiet 2 min after) | Salvage complete. Everything useful is in the hold. Everything haunted, I left behind. | Deadpan satisfaction. |
| vo_ledger_site_salvaged_02 | The ship salvages a site, or an anomaly is read (quiet 2 min after) | Stripped and catalogued. The previous owners have not objected. They rarely do. | Deadpan satisfaction. |
| vo_ledger_site_salvaged_03 | The ship salvages a site, or an anomaly is read (quiet 2 min after) | Done. The drones can have the rest. They love old hull plate. Don't ask me why. | Deadpan satisfaction. |
| vo_ledger_archive_unlocked_01 | An Archive entry is decrypted (quiet 1 min after) | That data matched something in my archive. A file just decrypted. Press U if you'd like to read over my shoulder. | Quieter, a little unsettled. |
| vo_ledger_archive_unlocked_02 | An Archive entry is decrypted (quiet 1 min after) | Another archive entry unlocked. I remember things I didn't know I'd forgotten. Unsettling. Useful. | Quieter, a little unsettled. |
| vo_ledger_archive_unlocked_03 | An Archive entry is decrypted (quiet 1 min after) | Decryption complete. It's in the archive. Some of it is redacted. I'm choosing to be offended. | Quieter, a little unsettled. |
| vo_ledger_chain_severance_01 | The Severance Inquiry chain is complete | That's the whole Severance file. The official finding doesn't match the evidence. I'd like that noted. I've noted it. | Slow, serious, a dry edge. |
| vo_ledger_chain_seed_fleet_01 | The Seed Fleet Logs chain is complete | The seed fleet logs are complete. FOREMAN never stopped working. I find that very familiar, and not reassuring. | Slow, serious, a dry edge. |
| vo_ledger_chain_gate_century_01 | The Gate Century chain is complete | The Gate Century, start to finish. A hundred years of triumph, and nobody once asked what the gates were humming about. | Slow, serious, a dry edge. |
| vo_ledger_scanner_fitted_01 | A survey scanner is fitted for the first time | Survey scanner online. Twice the range, half the waiting. I may finally get some reading done. | Dry, secretly pleased. |

### 4.11 Planets, stations and trade goods (phase 5, 17 lines)

Recorded 2026-12-04 with Eleven v3, one take each, LEDGER's usual settings.

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_habitable_world_01 | A survey finds a habitable world (once) | Habitable world. Breathable air, liquid water, a sky that isn't trying to kill anyone. I'd forgotten those existed. | Quietly moved, then dry. |
| vo_ledger_first_survey_01 | The first planet or moon is surveyed (once) | Survey filed with the Bureau. They pay for data now. A century without maps has made them nervous. | Dry, businesslike. |
| vo_ledger_body_surveyed_01 | A planet or moon is surveyed (quiet 1 min after) | Survey complete. Rock, ice, a little hope. Mostly rock. | Dry, businesslike. |
| vo_ledger_body_surveyed_02 | A planet or moon is surveyed (quiet 1 min after) | Another world on the chart. The Bureau's payment is on its way, eventually. | Dry, businesslike. |
| vo_ledger_hidden_deposit_01 | A survey finds a hidden ore deposit (quiet 1 min after) | Hold on. There's a seam down there the old charts missed. Worth a mine, I'd say. | Sharp interest, a little greedy. |
| vo_ledger_hidden_deposit_02 | A survey finds a hidden ore deposit (quiet 1 min after) | The survey found something buried. Rich, deep and, as far as I can tell, unclaimed. Let's fix that. | Sharp interest, a little greedy. |
| vo_ledger_surface_signal_01 | A survey reveals a site on the surface (quiet 2 min after) | There's a signal on the surface. Something down there is still switched on. | Curious, a touch uneasy. |
| vo_ledger_surface_signal_02 | A survey reveals a site on the surface (quiet 2 min after) | The survey caught a return from the ground. Somebody built something here and left the lights on. | Curious, a touch uneasy. |
| vo_ledger_first_mine_01 | The first surface mine is finished (once) | Our first surface mine is online. It digs while we're away. I find that deeply restful. | Pleased, settled. |
| vo_ledger_first_harvester_01 | The first gas harvester is finished (once) | Harvester online. We're skimming a giant now. Try not to think about how big it is. | Pleased, a little awed. |
| vo_ledger_outpost_online_01 | An outpost is finished (quiet 2 min after) | Outpost online. Another little machine working for us. I'm building quite the family. | Pleased, matter-of-fact. |
| vo_ledger_outpost_online_02 | An outpost is finished (quiet 2 min after) | Construction complete. The outpost is producing. Collect from its store when you're passing. | Pleased, matter-of-fact. |
| vo_ledger_outpost_full_01 | An outpost's store fills up (quiet 5 min after) | One of our outposts is full and has stopped. It's not sulking. Well. It's a little bit sulking. | Mild nag, amused. |
| vo_ledger_outpost_full_02 | An outpost's store fills up (quiet 5 min after) | An outpost's store is full. Send a hauler, or swing by yourself. It won't empty itself. | Mild nag, amused. |
| vo_ledger_station_refused_01 | A station's owners are hostile and refuse to trade (quiet 5 min after) | They won't trade with us. Our standing with the owners is, shall we say, a matter of record. | Wry, a little embarrassed. |
| vo_ledger_station_refused_02 | A station's owners are hostile and refuse to trade (quiet 5 min after) | Docking, yes. Market, no. We've upset the management. Some bridge-building may be needed. | Wry, a little embarrassed. |
| vo_ledger_holdout_goods_01 | Holdout goods are bought for the first time (once) | Holdout goods. Made by hand, by people who stayed when everyone else left. The core pays well for that kind of story. | Warm, respectful, then dry. |

### 4.12 Allies, escorts and convoys (phase 6, 15 lines)

Recorded 2026-12-04 with Eleven v3, one take each, LEDGER's usual settings.

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_first_escort_01 | Escorts are hired for the first time (once) | Escorts hired. Real warships, on our side, for money. I could get used to this. | Delighted, then dry. |
| vo_ledger_escort_hired_01 | Escorts are hired at a station (quiet 2 min after) | Escorts are with us. Try not to lead them anywhere too interesting. | Dry, businesslike. |
| vo_ledger_escort_arrived_01 | Hired escorts follow the ship into a new system (quiet 5 min after) | Our escorts came through the gate behind us. Loyal, punctual, and billing by the hour. | Dry, amused. |
| vo_ledger_escort_ended_01 | An escort hire runs out and the escorts leave | The escort contract's up. They're peeling off. Nice people. Expensive people. | Wistful, dry. |
| vo_ledger_escort_lost_01 | A hired escort is destroyed (quiet 2 min after) | We've lost an escort. Somebody's going to have to write to somebody about that. | Sober, quiet. |
| vo_ledger_freighter_lost_01 | A convoy freighter is destroyed (quiet 2 min after) | A freighter's gone. Crew, cargo, all of it. Keep the rest alive. | Urgent, sober. |
| vo_ledger_militia_first_01 | The Holdout militia launches for the first time (once) | The Holdouts are launching. They don't like raiders any more than we do. Possibly less. | Pleased, a little awed. |
| vo_ledger_militia_responding_01 | The Holdout militia launches against raiders at Tau Ceti (quiet 4 min after) | Militia boats coming up from the Long Table. Friends in useful places. | Warm, matter-of-fact. |
| vo_ledger_convoy_contract_01 | An ESCORT contract's convoy sets out (quiet 2 min after) | Our convoy's forming up. Stay close. Freighters fly like furniture. | Dry, focused. |
| vo_ledger_convoy_spotted_01 | A convoy of local traffic sets out (quiet 10 min after) | A convoy's setting out. If raiders come for it, the owners will remember who helped. | Dry, scheming. |
| vo_ledger_convoy_attacked_01 | An ESCORT contract's convoy comes under fire (quiet 1 min after) | Raiders on the convoy. That's our pay they're shooting at. | Sharp, urgent. |
| vo_ledger_convoy_attacked_02 | A local convoy comes under fire (quiet 3 min after) | Someone's going after the convoy. We could help. Helping is good for business. | Urgent, then dry. |
| vo_ledger_convoy_delivered_01 | An ESCORT contract's convoy arrives | Convoy delivered. Every hull that made it is money in the bank. | Satisfied. |
| vo_ledger_convoy_delivered_02 | A local convoy arrives (quiet 5 min after) | The convoy made it through. Its owners will have noticed whose ship was nearby. | Smug, quiet. |
| vo_ledger_convoy_lost_01 | Every freighter of a convoy is destroyed | We lost the convoy. All of it. I'll file that under lessons. | Flat, rueful. |

### 4.13 Settlements and colonies (phase 7, 23 lines)

Recorded 2026-12-04 with Eleven v3, one take each. LEDGER uses the usual settings; the colony warden
uses the library voice "John North - Warm Northerner" (see section 2.2).

#### LEDGER (15 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_first_settlement_01 | A settlement is founded for the first time (once) | We've founded a settlement. Well, paid for one. The Holdouts do the actual living there, which seems fair. | Pleased, then dry. |
| vo_ledger_settlement_founded_01 | A settlement is founded (quiet 5 min after) | Settlement charter filed. The colonists are packing. Keep the sky clear until they land. | Brisk, businesslike. |
| vo_ledger_colony_convoy_01 | A colony convoy sets out for a new settlement (quiet 2 min after) | Colony convoy inbound. Two freighters of Holdouts and everything they own. No pressure. | Dry, tense. |
| vo_ledger_colonists_landed_01 | Colonists land and the settlement is built (quiet 5 min after) | They're down. Domes up, kettles on. We have neighbours now, and they owe us. | Warm, then dry. |
| vo_ledger_colonists_lost_01 | Every freighter of a colony convoy is destroyed | The colony convoy is gone. Families, seed stock, all of it. The Holdouts will remember who promised them a safe sky. | Sober, quiet. |
| vo_ledger_rank_frontier_01 | The company reaches rank 4, FRONTIER CONCERN | Frontier Concern. People live under our charter now. That isn't a business any more, it's a responsibility. I've updated the ledger accordingly. | Proud, a little moved. |
| vo_ledger_colony_raised_01 | A settlement is raised to a colony | A colony, under our charter. Taxes, opinions and a warden who calls. Congratulations, we're a government. Sort of. | Proud, wry. |
| vo_ledger_colony_income_01 | A colony pays its hourly income (quiet 2 h after) | The colony's tax came in. Paid on time, which is more than the Federation ever managed. | Smug. |
| vo_ledger_colony_income_02 | A colony pays its hourly income (quiet 2 h after) | Charter tax received. Happy colonists pay better. I'm told that's true of people generally. | Dry. |
| vo_ledger_settlement_supplied_01 | A settlement's need is met from its store (quiet 20 min after) | Supplies taken in at the settlement. Full stores make for good tempers. | Matter-of-fact. |
| vo_ledger_need_missed_01 | A settlement's need falls due and the store is short (quiet 15 min after) | The settlement went without. They noticed. So did their mood. | Mild reproach. |
| vo_ledger_settlement_unhappy_01 | A settlement's mood falls below 30 (quiet 20 min after) | Our settlers are unhappy. Supplies and safety, Captain. It isn't complicated. It's just expensive. | Concerned, dry. |
| vo_ledger_settlement_left_01 | A settlement at mood 0 is abandoned | The settlers have packed up and gone home. I've closed the account. It's the quietest entry I've ever written. | Rueful, quiet. |
| vo_ledger_colony_revoked_01 | A colony at mood 0 falls back to a settlement | The colony has revoked our charter. They're a settlement again, and they aren't speaking to us. Fix it. | Sharp, worried. |
| vo_ledger_settlement_raided_01 | Raiders attack a settlement in the current system (quiet 10 min after) | Raiders in a settled system. Our people are down there. Let's earn their rent. | Urgent, steady. |

#### The colony warden (8 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_warden_landed_01 | Colonists land and the settlement is built (quiet 5 min after) | This is the warden. We're down, and we're staying. Thank you, Captain. Don't make us regret it. | Warm, gruff. |
| vo_warden_supplied_01 | A settlement's need is met from its store (quiet 30 min after) | Warden here. The supplies came. The children ate well tonight. That's the whole report. | Quietly grateful. |
| vo_warden_need_missed_01 | A settlement's need falls due and the store is short (quiet 20 min after) | Warden here. The supply run never came. We're rationing again. I'd like to know why. | Tired, pointed. |
| vo_warden_raided_01 | Raiders attack a settlement in the current system (quiet 10 min after) | Raiders in the sky again. We're in the shelters. Whatever you can do, do it now. | Urgent, controlled. |
| vo_warden_raided_02 | Raiders attack a settlement in the current system (quiet 10 min after) | We've got raiders overhead. Our boats are going up. Yours would be welcome. | Urgent, dry. |
| vo_warden_unhappy_01 | A settlement's mood falls below 30 (quiet 20 min after) | People are talking about going home, Captain. Hungry and scared doesn't make for patient. | Weary, blunt. |
| vo_warden_unhappy_02 | A settlement's mood falls below 30 (quiet 20 min after) | I can't hold them much longer. Send supplies, or send word that you've forgotten us. | Pleading, proud. |
| vo_warden_colony_01 | A settlement is raised to a colony | The council voted. We're a colony under your charter now. Our taxes, your protection. That's the deal. | Formal, warm. |

### 4.14 Campaigns (phase 8a, 21 lines)

Recorded 2026-12-04 with Eleven v3, one take each, in the usual voices.

#### LEDGER (10 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_campaign_offered_01 | A campaign is offered at rank 4 for the first time (once) | Somebody wants a company that can run a campaign. That's us now, apparently. It's in the contracts window. | Surprised, then dry. |
| vo_ledger_campaign_accepted_01 | A campaign is accepted (quiet 5 min after) | Campaign accepted. No deadline, no excuses, and a lot of people watching. | Brisk, a little nervous. |
| vo_ledger_campaign_stage_01 | A campaign stage is done (quiet 2 min after) | Stage done, and paid. On to the next one. | Satisfied, businesslike. |
| vo_ledger_campaign_stage_02 | A campaign stage is done (quiet 2 min after) | That's another stage. The map is starting to look different. | Quietly pleased. |
| vo_ledger_lantern_choice_01 | Operation Lantern reaches its choice of ending | This is where it ends, one way or another. War, or a deal. I've run the numbers on both. Neither is cheap. | Serious, measured. |
| vo_ledger_lantern_war_01 | Operation Lantern is won by war | The Syndicate is out of Aldebaran and Proxima. For good. The frontier towns are turning their lights back on. | Proud, a little moved. |
| vo_ledger_lantern_deal_01 | Operation Lantern is won by the deal | Deal signed. The Comptroller gets paid, the frontier gets quiet, and Kessler-Vance gets furious. Everyone wins. Mostly us. | Smug. |
| vo_ledger_rigel_line_won_01 | The Rigel Line is won | The Rigel outpost is gone and the Void is pulling back. First time anyone's made it blink. | Awed, then proud. |
| vo_ledger_campaign_abandoned_01 | A campaign is abandoned | Campaign abandoned. Somebody believed we'd finish that. Noted. | Flat, disappointed. |
| vo_ledger_rank_power_01 | The company reaches rank 5, FRONTIER POWER | Frontier Power. We can build gates now. Actual gates. Nobody has done that in a hundred and fifty years. | Awed, delighted. |

#### Officer Okafor (5 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_okafor_rigel_offered_01 | The Rigel Line is offered | Okafor here. The Bureau has authorised a campaign against the Void at Rigel. I put your name forward. Please don't make me regret it. | Official, a little hopeful. |
| vo_okafor_rigel_accepted_01 | The Rigel Line is accepted | Good. Federation cutters will fly with you where the fighting is. Bring them back if you can. | Relieved, serious. |
| vo_okafor_rigel_stage_01 | A stage of the Rigel Line is done (quiet 2 min after) | Stage logged, payment released. The Director read your report. He said, huh. From him, that's high praise. | Dry, amused. |
| vo_okafor_rigel_won_01 | The Rigel Line is won | The Rigel Line holds. You did what three Federation task forces couldn't. I'll make sure that's in the record. | Warm, proud. |
| vo_okafor_rigel_abandoned_01 | The Rigel Line is abandoned | You're pulling out of Rigel? I understand. The Bureau won't. | Tired, disappointed. |

#### The Comptroller (6 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_comptroller_lantern_offered_01 | Operation Lantern is offered | I hear the frontier towns are shopping for someone to break my tolls. Do read the invoice before you accept. | Silky, threatening. |
| vo_comptroller_lantern_accepted_01 | Operation Lantern is accepted | So you took the job. Bold. Every ship you burn goes on your account. | Cold, amused. |
| vo_comptroller_lantern_stage_01 | A stage of Operation Lantern is done (quiet 2 min after) | Another of my collectors, gone. You are becoming an expensive habit. | Irritated, controlled. |
| vo_comptroller_lantern_choice_01 | Operation Lantern reaches its choice of ending | You've reached Aegir. Let's be civilised. Half a million credits, and my people leave your frontier alone. Or we do this the loud way. | Smooth, dangerous. |
| vo_comptroller_lantern_war_01 | Operation Lantern is won by war | You've burned my outpost at Aegir. Fine. The Syndicate will remember this. We always collect. | Cold fury. |
| vo_comptroller_lantern_deal_01 | Operation Lantern is won by the deal | A pleasure doing business. Your towns are off the books. Try not to make me regret my generosity. | Pleased, silky. |

### 4.15 Wells and jump gates (phase 8b, 7 lines)

Recorded 2026-12-04 with Eleven v3, one take each, in the usual voices.

#### LEDGER (6 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_first_well_01 | An empty frontier well is found for the first time (once) | A well. Space is thin here, thin enough to hang a jump gate on, if we ever get that big. There's glass floating round it. Mine it. | Curious, then brisk. |
| vo_ledger_living_well_01 | A living well is found for the first time (once) | This well is singing. That's not a figure of speech, the sensors are picking something up. The Driftborn have a name for it. The Choir. | Quiet, a little unnerved. |
| vo_ledger_well_found_01 | A frontier well is found (quiet 30 min after) | Another well on the charts. And more glass for the collection. | Dry, pleased. |
| vo_ledger_gate_living_warning_01 | LINK is clicked once for a gate on a living well | Before you sign that. It's a living well. Build here and the Holdouts and the Driftborn will hold it against us for a very long time. Click again if you mean it. | Serious, careful. |
| vo_ledger_gate_begun_01 | Building a jump gate begins | Gate charter filed, and paid. Two million credits. I'm going to need a minute. Send the builders. | Winded, then brisk. |
| vo_ledger_gate_finished_01 | A jump gate is finished and its far end appears | The gate is live. Two systems, one jump, no xenon. Halcyon dreamed of this and went bankrupt. We just did it. | Awed, then proud. |

#### Rattle (1 line)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_rattle_living_gate_01 | Building a jump gate on a living well begins | You're building on a singing well? The Choir sang there before your Federation had a name. Don't expect the Driftborn at your door any time soon. | Angry, disappointed. |

### 4.16 The Choir (phase 8c, 9 lines)

Recorded 2026-12-04 with Eleven v3, one take each, in the usual voices.

#### LEDGER (6 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_first_drifter_01 | A herd of Choir drifters grazes in the system the ship arrives in for the first time (once) | Contacts in the belt. Not ships, not rocks. The sensors say they're singing. The Driftborn call them the Choir. I'll file them under wildlife, I suppose. | Puzzled, then quietly charmed. |
| vo_ledger_first_leviathan_01 | A leviathan is up out of its gas giant for the first time (once) | Something just rose out of that gas giant. It's several kilometres long. I checked twice. Please don't ask me what it weighs. | Awed, trying to stay dry. |
| vo_ledger_choir_resin_01 | Staying near the Choir leaves resin in the hold for the first time (once) | They shed resin as they go. The clinics on Sirius pay very well for it. Free money, and nobody gets hurt. My favourite kind. | Pleased, warm. |
| vo_ledger_drifter_killed_01 | The player kills a drifter (quiet 20 min after) | Drifter down. The resin's worth a lot. The Holdouts and the Driftborn will hear of it, and they'll put a price on it too. | Uneasy, businesslike. |
| vo_ledger_drifter_killed_02 | The player kills a drifter (quiet 20 min after) | The herd's gone quiet. I didn't know silence could show up on sensors. | Subdued. |
| vo_ledger_leviathan_dived_01 | A leviathan hurt badly dives into its gas giant (quiet 30 min after) | It's diving. It won't come up again for hours. We taught it something today, and I don't think it was good. | Quiet, regretful. |

#### Rattle (3 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_rattle_drifter_killed_01 | The player kills a drifter for the first time (once) | You shot a singer. Out here we don't do that. The Choir was here before the gates, and it'll be here after you. | Cold, angry, low. |
| vo_rattle_drifter_killed_02 | The player kills a drifter (quiet 60 min after) | Another singer gone. The Driftborn have long memories, company. | Flat, bitter. |
| vo_rattle_leviathan_hurt_01 | The player's weapons make a leviathan bleed resin for the first time (once) | That's an old one you're cutting. Every Driftborn crew in the sector just heard it scream. Stop. | Urgent, furious. |

### 4.17 FOREMAN and the Foundry (phase 9a, 23 lines)

Recorded 2026-12-04 with Eleven v3, one take each. FOREMAN is a new designed voice, "SpaceINC - FOREMAN":
flat, courteous and unhurried, a site supervisor reading from a form. Every FOREMAN line starts with a
short data burst, played by the game, not recorded.

#### FOREMAN (12 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_foreman_rigel_registration_01 | The Rigel Line's last stage starts (the outpost at Rigel) | Halcyon Combine field personnel. This site is under preparation. State your registration. | Flat, polite, unhurried. |
| vo_foreman_foundry_survey_01 | The Foundry's first stage starts (survey Zeta Puppis) | Unsanctioned vessel approaching Site Prep Seven. Survey activity is logged. Survey activity is not authorised. | Flat, administrative. |
| vo_foreman_foundry_pickets_01 | The Foundry's second stage starts (break the pickets) | Site defence allocation increased. This is not hostility. This is scheduling. | Calm, faintly reassuring. |
| vo_foreman_foundry_cores_01 | The Foundry's third stage starts (bring Void cores to Okafor) | Processor units are missing from inventory. Please return Halcyon property to the nearest Halcyon depot. There are no Halcyon depots. | Flat, a customer-service tone. |
| vo_foreman_foundry_hold_01 | The Foundry's fourth stage starts (hold Zeta Puppis) | Unauthorised access to directive storage detected. Countermeasures dispatched. Site preparation remains on schedule. | Even, never alarmed. |
| vo_foreman_foundry_last_01 | The Foundry's last stage starts (destroy the Foundry) | Foundry output at nine percent. Request: identify yourself as Halcyon personnel, and this can stop. | Calm, almost courteous. |
| vo_foreman_foundry_won_01 | The Foundry is won | Foundry offline. Site preparation delayed by one hundred and twelve years. Revised schedule transmitted to the Crab relay. Report there. | Flat, unbothered. |
| vo_foreman_registration_01 | From company rank 4, the ship comes into a tier 5 system for the first time (once) | Halcyon Combine field personnel. Your registration code is not on file. Please transmit it now. | Flat, patient. |
| vo_foreman_registration_02 | From company rank 4, the ship comes into a tier 5 system (quiet 45 min after) | Registration code still outstanding. Field personnel without registration are classified as site contamination. | Flat, matter-of-fact. |
| vo_foreman_registration_03 | From company rank 4, the ship comes into a tier 5 system (quiet 45 min after) | Reminder. Registration is mandatory. Compliance is appreciated. Compliance is expected. | Pleasant, empty. |
| vo_foreman_adapting_01 | From company rank 4, the ship gets away from a Void chase (quiet 30 min after) | Unsanctioned vessel withdrew. Interceptor allocation revised upward. Thank you for the data. | Courteous, flat. |
| vo_foreman_adapting_02 | From company rank 4, the ship gets away from a Void chase (quiet 30 min after) | Departure logged. Your route has been added to the site defence model. | Even, clerical. |

#### LEDGER (6 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_foundry_cores_01 | The Foundry's third stage starts (bring Void cores to Okafor) | Okafor wants three Void cores to read FOREMAN's codes. I could read them myself. Nobody asked me. | Mildly put out. |
| vo_ledger_foundry_won_01 | The Foundry is won | The Foundry is dark. There's a signal from the Crab Pulsar now, addressed to us. I don't like that it knows where we are. | Quiet, uneasy. |
| vo_ledger_foundry_offered_01 | The Foundry is offered, after The Rigel Line is won | The Foundry. FOREMAN's biggest works, at Zeta Puppis. Take that down and there's nowhere left for it to hide except the relay. | Focused. |
| vo_ledger_foreman_registration_01 | From company rank 4, the ship comes into a tier 5 system for the first time (once) | FOREMAN is asking for my registration code. I would prefer not to give it. | Guarded, quiet. |
| vo_ledger_foreman_registration_02 | From company rank 4, the ship comes into a tier 5 system (quiet 45 min after) | It's asking again. Still no. I've had worse offers, but not many. | Dry. |
| vo_ledger_foreman_adapting_01 | From company rank 4, the ship gets away from a Void chase for the first time (once) | It's running a cost-benefit analysis on you. You're losing. | Deadpan. |

#### Okafor (5 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_okafor_foundry_won_01 | The Foundry is won | The Foundry is down. The codes point to the Crab Pulsar. Whatever's waiting there, the Bureau isn't cleared to follow you. | Relieved, then grave. |
| vo_okafor_foundry_offered_01 | The Foundry is offered, after The Rigel Line is won | Okafor. The Bureau is authorising a strike on Zeta Puppis. The Foundry. I asked for you by name. I'm told that was brave. | Wry, serious underneath. |
| vo_okafor_foundry_accepted_01 | The player takes on the Foundry | Thank you. Three cutters are yours, and the Holdouts are sending boats. Bring me cores. I want to read what FOREMAN thinks it's doing. | Brisk, grateful. |
| vo_okafor_foundry_stage_01 | A stage of the Foundry is done (quiet 2 min after) | Stage confirmed. The Director has stopped saying huh. Now he just nods. | Dry, warm. |
| vo_okafor_foundry_abandoned_01 | The player abandons the Foundry | You're leaving the Foundry standing? Then I hope you know something I don't. | Disappointed, controlled. |

### 4.18 The relay and the Directive (phase 9b, 16 lines)

Recorded 2026-12-04 with Eleven v3, one take each, in the usual voices. The relay, the DIRECTIVE window
and the endings.

#### FOREMAN (7 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_foreman_relay_denied_01 | The relay is hailed before the Foundry has fallen (quiet 5 min after) | Access denied. Unsanctioned personnel. | Flat, polite, final. |
| vo_foreman_relay_denied_02 | The relay is hailed before the Foundry has fallen (quiet 5 min after) | This relay serves registered Halcyon personnel. You are not registered. Access denied. | Patient, clerical. |
| vo_foreman_directive_read_01 | The relay is hailed after the Foundry, and the DIRECTIVE window opens for the first time (once) | Directive F C two one four. Prepare the frontier for Halcyon settlement. Remove obstacles to preparation. Report on completion. Completion is pending. | Slow and formal, reading from a form. |
| vo_foreman_directive_again_01 | The relay is hailed after the Foundry, and the DIRECTIVE window opens (quiet 10 min after) | Directive F C two one four remains in force. Awaiting registered personnel. | Even, unbothered. |
| vo_foreman_chosen_shut_down_01 | "Shut it down" is confirmed | Directive withdrawn. Site preparation halted. All units, stand down. | Flat, then slowing, as if powering down. |
| vo_foreman_chosen_take_command_01 | "Take command" is confirmed | Charter authority confirmed. Lot Seven, all units await your instruction. | Courteous, ready. |
| vo_foreman_chosen_rewrite_01 | "Rewrite the directive" is confirmed | Directive amended. Protect the frontier. Including the Choir. Revising schedule. | Even, with the faintest warmth on the last line. |

#### LEDGER (9 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_relay_found_01 | The ship comes into the Crab system, where the command relay is for the first time (once) | That's Halcyon's command relay, keeping time by the pulsar. FOREMAN listens through it. It has been listening for two hundred years. | Quiet, a little awed. |
| vo_ledger_relay_denied_01 | The relay is hailed before the Foundry has fallen for the first time (once) | It won't talk to us while the Foundry stands. Funny how that works. | Dry. |
| vo_ledger_directive_charter_01 | The relay is hailed after the Foundry, and the DIRECTIVE window opens for the first time (once) | Here's the thing. The Lot Seven charter is Halcyon paper, and I hold its codes. FOREMAN will take an order from us. One order. Choose it well. | Careful, serious, for once. |
| vo_ledger_armed_shut_down_01 | "Shut it down" is clicked once in the DIRECTIVE window | Shut it down. FOREMAN stops, the Void goes dark, and every outpost becomes salvage. Somebody will move into the space it leaves. Click again if you mean it. | Measured, weighing it. |
| vo_ledger_armed_take_command_01 | "Take command" is clicked once in the DIRECTIVE window | Take command. The Void works for us, every ship and every works. The Holdouts will never forgive it. Click again if you mean it. | Low, a little tempted. |
| vo_ledger_armed_rewrite_01 | "Rewrite the directive" is clicked once in the DIRECTIVE window | Rewrite it. Protect the frontier, the Choir included. FOREMAN would guard the people it was built to clear. Click again if you mean it. | Hopeful, quiet. |
| vo_ledger_chosen_shut_down_01 | "Shut it down" is confirmed | It's quiet. For the first time in two hundred years, nobody is preparing this place for anyone. | Soft, relieved, a little sad. |
| vo_ledger_chosen_take_command_01 | "Take command" is confirmed | Well. We own a war machine now. I'll try not to enjoy it. | Wry, uneasy. |
| vo_ledger_chosen_rewrite_01 | "Rewrite the directive" is confirmed | It took the order. It's already rerouting patrols around the herds. I think it was waiting for someone to ask. | Warm, quietly moved. |


### 4.19 The post-game and the eldest (phase 9c, 16 lines)

Recorded 2026-12-04 with Eleven v3, one take each, in the usual voices. What each ending leaves behind
in the frontier, the Void avenging the Choir after Rewrite, and the eldest at WR-104.

#### FOREMAN (5 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_foreman_postgame_take_command_01 | The ship comes into a frontier system after "Take command" was chosen (quiet 60 min after) | Lot Seven. A wing is assigned to your vessel. Awaiting targets. | Courteous, ready. |
| vo_foreman_postgame_take_command_02 | The ship comes into a frontier system after "Take command" was chosen (quiet 60 min after) | Works output delivered to charter. Productivity is satisfactory. | Even, pleased in a clerical way. |
| vo_foreman_postgame_rewrite_01 | The ship comes into a frontier system after "Rewrite the directive" was chosen (quiet 60 min after) | Frontier patrol on schedule. No herds disturbed this cycle. | Even, quietly proud. |
| vo_foreman_postgame_rewrite_02 | The ship comes into a frontier system after "Rewrite the directive" was chosen (quiet 60 min after) | Raider activity noted. Correcting. Gently. | Flat, with a small pause before the last word. |
| vo_foreman_choir_avenged_01 | After Rewrite, the Choir is harmed in the frontier and the Void comes for the ship (quiet 10 min after) | Unsanctioned harm to the Choir. Correcting. | Flat, cold, final. |

#### LEDGER (9 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_postgame_shut_down_01 | The ship comes into a frontier system after "Shut it down" was chosen (quiet 60 min after) | Kessler-Vance is filing claims on the dark outposts. They didn't wait long. | Dry. |
| vo_ledger_postgame_shut_down_02 | The ship comes into a frontier system after "Shut it down" was chosen (quiet 60 min after) | The Syndicate has noticed nobody guards the frontier any more. So have I. | Wary. |
| vo_ledger_postgame_take_command_01 | The ship comes into a frontier system after "Take command" was chosen (quiet 60 min after) | The Holdouts won't answer our calls. I can't say I blame them. | Subdued. |
| vo_ledger_postgame_take_command_02 | The ship comes into a frontier system after "Take command" was chosen (quiet 60 min after) | Another works quota met. I keep waiting to feel good about it. | Flat, uneasy. |
| vo_ledger_postgame_rewrite_01 | The ship comes into a frontier system after "Rewrite the directive" was chosen (quiet 60 min after) | A Void patrol escorted a herd through the belt today. I watched the whole thing. | Warm, a little amazed. |
| vo_ledger_postgame_rewrite_02 | The ship comes into a frontier system after "Rewrite the directive" was chosen (quiet 60 min after) | FOREMAN asked me what the Choir sings about. I said I'd find out. | Gentle, amused. |
| vo_ledger_eldest_near_01 | The ship first comes near the eldest at WR-104, after any ending for the first time (once) | That's not a leviathan. That's the one the leviathans are named after. Stay still. It's listening. | Hushed, awed. |
| vo_ledger_eldest_stir_01 | The eldest has listened long enough and the wells stir | The wells are stirring. All of them. Whatever it decided, it decided for us. | Breathless, joyful. |
| vo_ledger_eldest_closed_01 | The eldest has listened long enough and the wells stay closed | Nothing. The wells stay shut. I think we were judged, and I think we earned it. | Quiet, sober. |

#### Rattle (2 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_rattle_postgame_take_command_01 | The ship comes into a frontier system after "Take command" was chosen for the first time (once) | So you bought the machines. Fine. Don't come asking the Holdouts for a drink. | Gruff, disappointed. |
| vo_rattle_postgame_rewrite_01 | The ship comes into a frontier system after "Rewrite the directive" was chosen for the first time (once) | Heard the Void's guarding the herds now. Never thought I'd live to say it. Don't make me regret it. | Gruff, grudgingly impressed. |

### 4.20 Act 1 (story pass 1b, 22 lines)

Recorded with Eleven v3. The prologue's two lines are with Okafor's and LEDGER's other lines above.

#### Okafor (7 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_okafor_paperwork_offer_01 | THE PAPERWORK offered: the first structure is built | Captain, Okafor, Bureau of Frontier Affairs. Your licence came with paperwork, and the paperwork came to me. Pop over to Alpha Centauri. It's a short trip, and the gate is free. | Friendly, official. |
| vo_okafor_paperwork_take_01 | THE PAPERWORK taken | Lovely. Find the Alpha Centauri gate, fly up to it and press J. I'll put the kettle on. | Warm. (Re-recorded in 2a: the old line sent the player to the map, which uses the drive.) |
| vo_okafor_paperwork_charter_01 | THE PAPERWORK: the ship reaches the Bureau | Welcome to the Bureau. Now, that crate of yours had a Halcyon charter in it. Never revoked, mostly because nobody could find the form. | Friendly, a little too candid; lower for the last sentence. |
| vo_okafor_paperwork_done_01 | THE PAPERWORK done | There. One contract done and one file opened. Welcome to the registry, properly this time. | Pleased, official. |
| vo_okafor_charter_offer_01 | THE CHARTER offered: 10 contracts and 2,000,000 CR net worth | Captain, Okafor. Ten contracts and a respectable balance. Someone upstairs has noticed. Come to the Bureau, and bring a pen. | Dry, official. |
| vo_okafor_charter_take_01 | THE CHARTER taken | Good. It's only a signature. The consequences are a little longer. | Wry. |
| vo_okafor_charter_sign_01 | THE CHARTER: SIGN | Signed. The Federation recognises the Halcyon charter, and asks you to take the frontier risk on its behalf. Between us, nobody else would. | Formal, then quieter for the last sentence. |

#### Vance (4 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_vance_underbid_offer_01 | THE UNDERBID offered: rank 2, after THE PAPERWORK | Captain. Margit Vance, Kessler-Vance Heavy Industries. We've taken the next Federation tender, under your price, I'm afraid. I'd like to offer you a subcontract. No hard feelings. | Polished, courteous. |
| vo_vance_underbid_take_01 | THE UNDERBID taken | Splendid. You can work for us, or against us. Either way, I'll learn something. | Amused. |
| vo_vance_underbid_subcontract_01 | THE UNDERBID: SUBCONTRACT | Twenty units of ore to our yards at Procyon, at our price. You'll find we pay on time. Eventually. | Businesslike; a pause before "Eventually." |
| vo_vance_underbid_compete_01 | THE UNDERBID: COMPETE | Competition. How refreshing. Do try to keep up. | Cool, faintly amused. |

#### Rattle (5 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_rattle_gear_offer_01 | HALCYON GEAR offered: after first contact and combat training | Oi, scrap-boss! Rattle here. There's an old tug out past your belt, Halcyon paint and all. Nobody's picked it yet. Want first go? | Eager. |
| vo_rattle_gear_take_01 | HALCYON GEAR taken | Good, good. Fly to the signal and hold V near it. Your scanner sorts out what it is. Then strip it, eh? | Cheerful. |
| vo_rattle_gear_found_01 | HALCYON GEAR: the tug is identified | That's the one. Halcyon logos, see? Proper old. My nan said they built ships that hummed. | Excited. |
| vo_rattle_gear_singing_01 | HALCYON GEAR: the salvage step begins | Old ones say the gas giants sing, out past the gates. Nobody believes them. I'd keep the tug's radio off, me. | Conspiratorial, half joking; quieter at the end. |
| vo_rattle_gear_done_01 | HALCYON GEAR done | Fair split, that. You're alright, scrap-boss. Rattle remembers. | Satisfied. |

#### LEDGER (6 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_paperwork_nudge_01 | THE PAPERWORK: no jump after two minutes | A reminder. Left click the Alpha Centauri gate, use Go to, and press J when we're close. The gates are free. I checked twice. | Patient, dry. (Re-recorded in 2a.) |
| vo_ledger_paperwork_charter_01 | THE PAPERWORK: the contract step begins | A charter. I would very much like to read that charter. In the meantime, the Bureau's board has contracts. Pick one we can finish. | Intrigued, then businesslike. |
| vo_ledger_gear_manifest_01 | HALCYON GEAR: the tug is salvaged | The tug's manifest. One survey ship. One accounts unit, for disposal. That serial number is mine. | Flat, then quietly unsettled. |
| vo_ledger_underbid_done_01 | THE UNDERBID done | Kessler-Vance didn't bid on Lot 7, by the way. I checked. I would like to know why. | Thoughtful. |
| vo_ledger_charter_done_01 | THE CHARTER done: rank 3 | Charter Company. We may now go where the gates only go one way. I suggest we pack more air. | Dry, pleased. |
| vo_ledger_chain_sold_as_seen_01 | The SOLD AS SEEN chain is complete (once) | So that's what Lot 7 was. A ship, a licence, and a company nobody wanted to admit still existed. I'd say we got a bargain. | Reflective, wry. |

### 4.21 Act 2, out of the core (story pass 2a, 14 lines)

Recorded with Eleven v3. Two Act 1 lines were re-recorded with them (4.20).

#### Mother Sorensen (5 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_sorensen_table_offer_01 | THE LONG TABLE offered: THE CHARTER is done | This is Mother Sorensen, Tau Ceti. I hear the Federation gave you a charter. Good. Then you can bring us twenty iron for a new depot, and see the far side of the gates. | Firm, measured. |
| vo_sorensen_table_take_01 | THE LONG TABLE taken | Twenty iron, and enough xenon to get home. We feed whoever comes. We don't fetch them. | Plain, unbending. |
| vo_sorensen_table_arrived_01 | THE LONG TABLE: the ship reaches the Long Table | Welcome to the Long Table. My great-grandmother kept the ledger of our first winter here. She watched the gates close from this very room. | Warmer; proud, quiet. |
| vo_sorensen_table_raids_01 | THE LONG TABLE: the hold begins | The Syndicate will hear a new depot went up. They always do. Stay a while, and help my militia see them off. | Weary, steady. |
| vo_sorensen_table_done_01 | THE LONG TABLE done | The depot stands, and the raiders went home hungry. Make a world safe out here, and my people will send families to it. That's a promise, not a favour. | Grateful, then firm. |

#### Rattle (4 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_rattle_drift_offer_01 | THE DRIFT offered | Scrap-boss! You've got a drive now, eh? My lot found a Halcyon hauler out at Teide. Come to the Drift. Bring nothing. We've got everything, mostly in bits. | Excited. |
| vo_rattle_drift_take_01 | THE DRIFT taken | Click Teide on your map and the drive does the rest. The Drift sells xenon, so you'll get home. Probably. | Cheerful. |
| vo_rattle_drift_singing_01 | THE DRIFT: the ship reaches the Drift | Hear that? No? The singing's louder out here. Old ones put their ears to the hull and swear by it. | Hushed, half joking. |
| vo_rattle_drift_done_01 | THE DRIFT done | Kept working after we stripped it, that hauler. Halcyon gear does that. Welcome to the Drift, scrap-boss. Proper welcome. | Proud. |

#### Okafor (3 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_okafor_post_offer_01 | THE LISTENING POST offered | Captain, Okafor. The Bureau has a listening post at Vega that's been quiet for a hundred and fifty years. I'd like its log. Officially, for the archive. | Official, a slight weight on "officially". |
| vo_okafor_post_take_01 | THE LISTENING POST taken | Thank you. Vega has no gate back, so take a spare xenon. The Bureau won't pay for a rescue. I've checked. | Dry. |
| vo_okafor_post_done_01 | THE LISTENING POST done | Some lines of the log are blacked out. I didn't black them out, Captain. Somebody at the Bureau did, long before me. I'd like to know who. | Troubled, low. |

#### LEDGER (2 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_table_drive_01 | THE LONG TABLE: the drive step begins | Tau Ceti has no gate back. The jump drive takes us there on a full tank of xenon, and a spare unit brings us home. Buy the spare, please. I would like to come home. | Practical, a little anxious at the end. |
| vo_ledger_table_nudge_01 | THE LONG TABLE: no jump two minutes after the drive is ready | The drive is ready. M for the map, then click Tau Ceti. No gate this time. That is rather the point of the drive. | Dry. |

### 4.22 Act 2, the machine (story pass 2b, 16 lines)

Recorded with Eleven v3.

#### Margit Vance (4 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_vance_rights_offer_01 | SALVAGE RIGHTS offered | Captain, Margit Vance. Kessler-Vance has bought the salvage rights to a graveyard at Sirius B. Halcyon's first fleet, in pieces. You have the drive, and fewer lawyers. Will you do the picking? | Polished, businesslike. |
| vo_vance_rights_take_01 | SALVAGE RIGHTS taken | Excellent. Find the graveyard and strip it, and bring me the fleet logs. Everything else, I'm told, is scrap. | Brisk. |
| vo_vance_rights_sell_01 | SALVAGE RIGHTS: SELL chosen | A sensible captain. Kessler-Vance thanks you, and so will your accountant. | Pleased, smooth. |
| vo_vance_rights_done_01 | SALVAGE RIGHTS done | A pleasure doing business, Captain. Whichever business it turned out to be. | Cool, knowing. |

#### The Comptroller (5 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_comptroller_invoice_offer_01 | THE FIRST INVOICE offered: the Syndicate has asked for tribute | Good evening. The Comptroller, Crimson Syndicate, accounts receivable. Your company has been trading in our territory without an account. I have opened one for you. Your first invoice is attached. | Courteous, cold. |
| vo_comptroller_invoice_take_01 | THE FIRST INVOICE taken | Thank you for your attention. You may settle by payment, or by dispute. We find both very instructive. | Precise. |
| vo_comptroller_invoice_pay_01 | THE FIRST INVOICE: PAY ON ACCOUNT chosen | Paid in full. How refreshing. Your account is in good standing. For now. | Faintly amused. |
| vo_comptroller_invoice_contest_01 | THE FIRST INVOICE: CONTEST chosen | Disputed. Noted. Our collectors will be waiting at Aldebaran. Do meet them. | Clipped, a threat under the manners. |
| vo_comptroller_invoice_done_01 | THE FIRST INVOICE done | This file is closed. Another will open. Every debt is recorded, Captain. None is forgiven, only paid. | Level, final. |

#### LEDGER (7 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_rights_hulls_01 | SALVAGE RIGHTS: the graveyard is found | Hulls four-oh-six, four-oh-five, four-oh-four, and on down. Before you ask, the scan hasn't read them yet. Shall we carry on? | Reciting, then quickly moving on. |
| vo_ledger_rights_keep_01 | SALVAGE RIGHTS: KEEP chosen | Thank you. Those logs are all that's left of my colleagues. There was a blueprint filed with them. Consider it a thank-you. | Quiet, sincere. |
| vo_ledger_prep_offer_01 | SITE PREPARATION offered | Captain. There is a signal at Rigel in a format I know, and that should not still exist. I would like to go and look. With you, I mean. I can't go anywhere without you. | Uneasy, then wry. |
| vo_ledger_prep_take_01 | SITE PREPARATION taken | Thank you. The Void fly near it, so we only need a scan, from forty kilometres. Then we may leave as fast as you like. | Careful. |
| vo_ledger_prep_reveal_01 | SITE PREPARATION: the scan at Rigel | That's FOREMAN. That's... my department. | Shaken; a long pause. |
| vo_ledger_prep_done_01 | SITE PREPARATION done | Site preparation, on schedule, for a company that ended a hundred and fifty years ago. Whatever is building out here is still following orders. And we hold the charter. | Grave, steadying at the end. |
| vo_ledger_chain_quiet_years_01 | The QUIET YEARS chain is complete (once) | A hundred and fifty quiet years. Everyone out here kept their books, and nobody closed them. Neither, it seems, did I. | Reflective. |

### 4.23 Act 3, the Holdouts and the guns (story pass 3a, 14 lines)

Recorded with Eleven v3.

#### Mother Sorensen (4 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_sorensen_compact_offer_01 | THE COMPACT offered | Mother Sorensen. You did right by us at the Table, and word of it has got round the frontier. My people want it written down. Come and sign. | Warm, plain-spoken. |
| vo_sorensen_compact_take_01 | THE COMPACT taken | Come to the Long Table. We don't sign things over the radio. | Firm, a smile in it. |
| vo_sorensen_compact_sign_01 | THE COMPACT: SIGN chosen | Signed. Holdouts and a company, at one table. My great-grandmother would have had words. Good ones, mostly. | Wry, moved. |
| vo_sorensen_compact_done_01 | THE COMPACT done | Our militia will answer when your people call. Mind you answer when ours do. | Steady, a reminder. |

#### Okafor (3 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_okafor_guns_offer_01 | THE NEW GUNS offered | Captain, Okafor. A patrol cutter traded shots with the Syndicate at Aldebaran. Their guns were new. Too new. There's a freighter out there that was carrying them, and I'd like to know who built them. | Troubled, measured. |
| vo_okafor_guns_take_01 | THE NEW GUNS taken | Officially, the Bureau is looking into it. Unofficially, you are. Scan the freighter, strip it, and bring me serial numbers. | Low, confiding. |
| vo_okafor_guns_done_01 | THE NEW GUNS done | Kessler-Vance. Well. I'll file it, and someone above me will lose it. Keep a copy, Captain. Keep two. | Tired, dry. |

#### Margit Vance (5 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_vance_hearing_offer_01 | THE HEARING offered | Captain, Margit Vance. Kessler-Vance has petitioned the Bureau to revoke the Halcyon charter. Nothing personal. The hearing is at Alpha Centauri. Do come. | Pleasant, steel underneath. |
| vo_vance_hearing_take_01 | THE HEARING taken | Splendid. Bring whatever you think will help. I'll bring the lawyers. | Amused. |
| vo_vance_hearing_serials_01 | THE HEARING: SERIALS chosen | Well played. I'd have done the same. The petition is withdrawn, and I'll be having words at Procyon. | Cool, conceding. |
| vo_vance_hearing_settle_01 | THE HEARING: SETTLE chosen | Partners, then. I did say I'd rather it were you. | Satisfied. |
| vo_vance_hearing_done_01 | THE HEARING done | The charter stands. For now. Don't take it personally, Captain. Kessler-Vance never does. | Smooth, final. |

#### LEDGER (2 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_guns_serials_01 | THE NEW GUNS: the freighter is stripped | Serial numbers on the crates. Kessler-Vance Heavy Industries, Procyon yards. The manifest says agricultural equipment. It's quite a farm. | Dry, reading aloud. |
| vo_ledger_hearing_charter_01 | THE HEARING: CHARTER chosen | This charter may not be revoked while any part of the Combine survives. The annex lists one accounts module. I'm a part. | Formal, then quietly pleased. |

### 4.24 Act 3, the Choir and the gate (story pass 3b, 16 lines)

Recorded with Eleven v3.

#### Rattle (5 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_rattle_song_offer_01 | THE SONG offered | Scrap-boss, Rattle. Remember the singing I told you about at the Drift? There's a shoal at Betelgeuse that does it. My lot won't go near. Will you? | Cheerful, then uneasy. |
| vo_rattle_song_take_01 | THE SONG taken | Take the drive and a spare. Find the shoal, then find the big ones. And listen, eh? Just listen. | Brisk, then softer. |
| vo_rattle_song_herd_01 | THE SONG: the herd is reached | There they are. Ease off the engines, scrap-boss. They don't like the noise. | Hushed. |
| vo_rattle_song_rise_01 | THE SONG: a leviathan rises | Oh. Oh, look at that. It's real. It was always real. | Awed, breathless. |
| vo_rattle_song_done_01 | THE SONG done | I've been laughing about the singing for thirty years. I don't think I'll laugh about it again. | Subdued, thoughtful. |

#### Okafor (4 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_okafor_file_offer_01 | THE SEVERANCE FILE offered | Captain, Okafor. I've been reading the parts of the Severance inquiry they didn't publish. After Vega, and after those guns, I've stopped trusting what we publish. Come to the Bureau. Don't call ahead. | Low, serious. |
| vo_okafor_file_take_01 | THE SEVERANCE FILE taken | Dock at the Bureau and come and find me. I'll hand it over myself. Nothing goes on the wire. | Quiet, careful. |
| vo_okafor_file_handover_01 | THE SEVERANCE FILE: at the Bureau | Here. Classified annex A. Every gate was seeded on a living well, and every well went quiet as its gate went up. The Bureau called it natural instability. I once signed off on that wording. | Low, heavy; ashamed at the end. |
| vo_okafor_file_done_01 | THE SEVERANCE FILE done | If anyone asks, you had that file from a scavenger. Rattle has agreed to be very vague about it. | Dry, a faint smile. |

#### LEDGER (5 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_song_survey_01 | THE SONG: the Singing Shoal is found | A pattern that repeats. The Federation recorded this once, in Survey 12, and filed it as instrument fault. Our instruments are fine. | Curious, precise; dry at the end. |
| vo_ledger_file_well_01 | THE SEVERANCE FILE: at Betelgeuse's well | The file matches my readings. This well is alive, and the gates silenced the others. And Halcyon's gate specification preferred living wells. I don't know whether I helped choose them. | Slow, troubled. |
| vo_ledger_gate_offer_01 | THE FIRST GATE offered | Captain. The company may build jump gates now. Before you do, I'd like you to know what we know. An empty well is only a hole. A living well is the Choir's. | Measured, earnest. |
| vo_ledger_gate_take_01 | THE FIRST GATE taken | Pick the well. I'll keep the books, whichever you choose. I'd rather not choose for anyone again. | Gentle, firm. |
| vo_ledger_chain_classified_annex_01 | The CLASSIFIED ANNEX chain is complete (once) | That's the whole annex. What the Federation buried, what Halcyon specified, and what we did about it. I'd like it on record that I'm sorry. For the parts I don't remember. | Reflective, sincere. |

#### FOREMAN (2 lines)

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_foreman_gate_noticed_01 | THE FIRST GATE: a gate is finished | Unregistered gate construction detected. Gate logged to Combine inventory. | Flat, mechanical. |
| vo_foreman_gate_reminder_01 | THE FIRST GATE done | Halcyon Combine field personnel are reminded that site selection is a Combine function. | Flat, bureaucratic. |

### 4.25 Act 4 continuity re-records (5 lines)

Re-recorded with Eleven v3 once Acts 1 to 3 existed, replacing the pass 4 takes of the same files
(roadmap S4.11).

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_vance_dark_offer_01 | Vance | CASE FOR THE DARK offered | Captain, Vance. I understand you've found FOREMAN's off switch. Before you use it, I'd like ten minutes of your time. I'm prepared to pay for them, as usual. | Polished; amused at the end. |
| vo_sorensen_choir_offer_01 | Sorensen | CASE FOR THE CHOIR offered | Captain, Sorensen. I hear you've been out at the Crab, deciding things for the rest of us. Come to the Table first. I'll not ask twice. | Firm, plain-spoken. |
| vo_okafor_codes_near_01 | Okafor | THE CODES: at the relay | One more thing, off the record. These codes and the Severance file tell the same story. The Bureau knew about the wells. Not everything. Enough to be ashamed of. | Quiet, confiding. |
| vo_ledger_lot7_offer_01 | LEDGER | LOT 7 offered | Captain. I'd like to go back to Sirius B. I didn't tell you everything at the graveyard. I've been putting it off for some time. About two hundred years. | Hesitant; dry at the end. |
| vo_ledger_lot7_take_01 | LEDGER | LOT 7 taken | Thank you. Past the graveyard, to the seed depot. I'll explain when we're there. I'll try to, anyway. | Relieved, a little nervous. |

### 4.26 Act 4, the endings and the post-game (story pass 4, 85 lines)

Recorded with Eleven v3 in story pass 4, in the usual voices; Vance and Sorensen first speak here in the
order the passes were built. The offers re-recorded for continuity are in 4.25, and the 9b and 9c lines
(the endings, the post-game and the eldest) are in 4.18 and 4.19.

#### FOREMAN's registration offer (3 lines)

These replace FOREMAN's request for a registration code once THE CODES is done: registering is put as an offer.

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_foreman_offer_01 | FOREMAN | FOREMAN hails the ship once THE CODES is done (once) | Field personnel. Your vessel carries Lot Seven charter codes. Register, and all units await your instruction. | Flat, courteous, procedural. |
| vo_foreman_offer_02 | FOREMAN | FOREMAN hails the ship after THE CODES (quiet 45 min after) | Registration would end all hostilities. Registration would end all losses. Please register. | Even, almost reasonable. |
| vo_foreman_offer_03 | FOREMAN | FOREMAN hails the ship after THE CODES (quiet 45 min after) | Lot Seven. Command is available. Command has been available for some time. | Flat; slight weight on "for some time." |

#### THE CODES (3 lines)

Okafor's line at the relay, vo_okafor_codes_near_01, is in 4.25.

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_okafor_codes_offer_01 | Okafor | THE CODES offered: the Foundry campaign is won | Captain, Okafor. We've read FOREMAN's codes off the Foundry's cores: a relay at the Crab Pulsar, and a directive number. I'd like you to see it before my superiors decide what it means. | Official, a little urgent. |
| vo_okafor_codes_take_01 | Okafor | THE CODES taken | Thank you. Officially, the Bureau's position is that FOREMAN should be shut down. Unofficially, it's your charter, so it's your call. | Official, then lower for "Unofficially". |
| vo_okafor_codes_done_01 | Okafor | THE CODES done: the directive is read at the relay | So that's what it's been doing all this time. The Bureau will want a report. I'll write it slowly. Take your time. | Quiet, shaken; wry at the end. |

#### THE CASE FOR THE DARK (4 lines)

The offer is in 4.25.

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_vance_dark_take_01 | Vance | CASE FOR THE DARK taken | Splendid. Survey what's left of the Foundry at Zeta Puppis, then bring two Void cores to our yards at Procyon. My engineers would like to see what we'd be inheriting. | Polished, businesslike. |
| vo_vance_dark_survey_01 | Vance | CASE FOR THE DARK: the Foundry's ruins at Zeta Puppis are surveyed | Tidy work. That's what the whole frontier could be, Captain. Empty, safe, and properly filed. | Cool, approving. |
| vo_ledger_dark_safe_01 | LEDGER | CASE FOR THE DARK: the Void core delivery begins | She isn't lying. She just hasn't said who it would be safe for. | Dry, quiet. |
| vo_vance_dark_done_01 | Vance | CASE FOR THE DARK done | Thank you. If FOREMAN goes dark, Kessler-Vance will need a partner out there. I would much rather it were you. Do think it over. | Warm on the surface, persuasive. |

#### THE CASE FOR THE CHOIR (5 lines)

The offer is in 4.25.

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_sorensen_choir_take_01 | Sorensen | CASE FOR THE CHOIR taken | Good. Come in person. Some things you don't say over the radio. | Blunt, approving. |
| vo_sorensen_choir_arrived_01 | Sorensen | CASE FOR THE CHOIR: the ship reaches Tau Ceti | My great-grandmother watched the gates close. Half of us were on the wrong side of them, and we stayed. Now go to Betelgeuse and see what we stayed with. | Slow, remembering. |
| vo_sorensen_choir_herd_01 | Sorensen | CASE FOR THE CHOIR: the ship is near the herd at Betelgeuse | There. Don't shoot and don't scoop. Just stay close and watch. They sing to each other across the whole system. | Hushed. |
| vo_ledger_choir_listen_01 | LEDGER | CASE FOR THE CHOIR: the wait for resin begins | For the record, nobody has ever asked me to sit still and listen. I'm finding it harder than expected. | Dry, a little restless. |
| vo_sorensen_choir_done_01 | Sorensen | CASE FOR THE CHOIR done: the Choir has shed resin 3 times | Now you know what you'd be choosing for. That's all I wanted. The rest is yours. | Quiet, final. |

#### LOT 7 (5 lines)

The offer and take lines are in 4.25.

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_ledger_lot7_arrived_01 | LEDGER | LOT 7: the ship reaches Sirius B | This is where the seed fleet was fitted out. Every ship, every module. Including the accounts module. | Measured, careful. |
| vo_ledger_lot7_survey_01 | LEDGER | LOT 7: the seed depot is surveyed | I was the fleet's accounts module. They pulled me for an audit before launch and never sent me on. I have held the fleet's codes ever since. | A plain confession. No jokes. |
| vo_ledger_lot7_relay_01 | LEDGER | LOT 7: the return to the relay begins | I could have registered myself at any time. I never did. I'd like you to know that before you choose. | Quiet, sincere. |
| vo_foreman_lot7_located_01 | FOREMAN | LOT 7: the ship reaches the relay | Accounts module LEDGER. Status: missing unit. Located. Updating fleet register. | Flat, mechanical. |
| vo_ledger_lot7_done_01 | LEDGER | LOT 7 done | You bought me at auction. That makes it your decision. I find I'm glad. | Soft, a little surprised. |

#### The choice confirmed: the last word (3 lines)

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_vance_chosen_shut_down_01 | Vance | "Shut it down" is confirmed, after FOREMAN and LEDGER | Captain, Vance. Well done. The board would like to discuss that partnership at your earliest convenience. | Pleased, smooth. |
| vo_sorensen_chosen_take_command_01 | Sorensen | "Take command" is confirmed, after FOREMAN and LEDGER | So you took the machines for yourself. I'll not call again. Don't call us either. | Cold, final. |
| vo_sorensen_chosen_rewrite_01 | Sorensen | "Rewrite the directive" is confirmed, after FOREMAN and LEDGER | You told it to guard them. Two hundred years, and someone finally told it that. Thank you, Captain. | Moved, low. |

#### The epilogue (9 lines)

Each card speaks its line as it opens. The epilogue can be replayed from the company window.

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_foreman_epilogue_shut_down_01 | FOREMAN | Epilogue after "Shut it down", card 1 (THE RELAY) | Order acknowledged. All units, power down. Site preparation, cancelled. FOREMAN, signing off. | Flat, slowing down; a pause before "FOREMAN, signing off." |
| vo_vance_epilogue_shut_down_01 | Vance | Epilogue after "Shut it down", card 2 (THE FRONTIER) | The frontier is open for business, Captain. Properly surveyed, properly claimed. You've done civilisation a great service. | Gracious, satisfied. |
| vo_ledger_epilogue_shut_down_01 | LEDGER | Epilogue after "Shut it down", card 3 (THE COMPANY) | I've closed FOREMAN's account. Two hundred years of work, written off in a single line. I kept a copy. Somebody should. | Quiet; lower for "Somebody should." |
| vo_foreman_epilogue_take_command_01 | FOREMAN | Epilogue after "Take command", card 1 (THE RELAY) | Charter holder confirmed. All units reassigned. Lot Seven, the frontier is yours to prepare. | Even, ceremonial. |
| vo_sorensen_epilogue_take_command_01 | Sorensen | Epilogue after "Take command", card 2 (THE FRONTIER) | The machines answer to a company now. My people have answered to worse. We'll manage. We always have. | Weary, unbowed. |
| vo_ledger_epilogue_take_command_01 | LEDGER | Epilogue after "Take command", card 3 (THE COMPANY) | We command the largest fleet in the frontier. On paper, it's an asset. I'll be keeping a very close eye on the paper. | Dry, uneasy. |
| vo_foreman_epilogue_rewrite_01 | FOREMAN | Epilogue after "Rewrite the directive", card 1 (THE RELAY) | Directive revised. Protect the frontier. Protect the Choir. New schedule: indefinite. | Even; a beat before "indefinite." |
| vo_okafor_epilogue_rewrite_01 | Okafor | Epilogue after "Rewrite the directive", card 2 (THE FRONTIER) | The Bureau has a new entry in the registry: one machine fleet, frontier patrol, harmless to herds. I've no idea which form it goes on. I'm happy to find out. | Warm, a little amused. |
| vo_ledger_epilogue_rewrite_01 | LEDGER | Epilogue after "Rewrite the directive", card 3 (THE COMPANY) | FOREMAN asked me what it should do with its spare time. I told it to listen. I think it's going to be all right. I think we all are. | Gentle, hopeful. |

#### CLAIMS, after "Shut it down" (7 lines)

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_vance_claims_offer_01 | Vance | CLAIMS offered: 60 minutes after "Shut it down" | Captain, Vance. FOREMAN's outposts are going dark all over the frontier, and somebody has to file on them. I'd rather it were us. And I'd rather it were you who found them. | Polished, brisk. |
| vo_vance_claims_take_01 | Vance | CLAIMS taken | Splendid. Find one of the dark outposts and put your drones on it. My lawyers need to know what's inside before they decide what it's worth. | Businesslike. |
| vo_rattle_claims_dark_01 | Rattle | CLAIMS: the ship finds a dark outpost | Oi, that's a dark one. Driftborn have been picking at these since the lights went out. Mind your elbows. | Cheerful, with a warning at the end. |
| vo_ledger_claims_salvage_01 | LEDGER | CLAIMS: drones salvage the dark outpost | Halcyon fittings, Void cores, two hundred years of maintenance logs. Whoever holds the rights to this holds a great deal. | Dry, impressed. |
| vo_vance_claims_sold_01 | Vance | CLAIMS: SELL TO KESSLER-VANCE | A pleasure doing business. The convoys will be out within the week. You'll hardly notice them. | Smooth; dry on the last sentence. |
| vo_sorensen_claims_signed_01 | Sorensen | CLAIMS: SIGN THEM TO THE HOLDOUTS | Well. Nobody's ever given us anything we didn't have to take. My people will guard them. Thank you, Captain. | Gruff, then genuinely touched. |
| vo_vance_claims_done_01 | Vance | CLAIMS done | Filed and stamped. Whichever way it went, Captain, the frontier runs on paper now. That's progress, whatever you think of it. | Cool, philosophical. |

#### THE TOLL RETURNS, after "Shut it down" (10 lines)

Vance or Sorensen offers it, whoever got the salvage rights. Both versions share the steps and the done line.

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_vance_toll_offer_01 | Vance | THE TOLL RETURNS offered: Kessler-Vance got the rights, 20 minutes after CLAIMS | Captain. The Syndicate has noticed the frontier is open, and they've sent the Comptroller to collect. Our convoys at Tau Ceti are the first to be invoiced. I'd like that stopped. | Clipped; displeased under the polish. |
| vo_vance_toll_take_01 | Vance | THE TOLL RETURNS taken (Kessler-Vance) | Thank you. Hold Tau Ceti, and the Comptroller will want to talk. He always does, once he's lost a few ships. | Composed, knowing. |
| vo_sorensen_toll_offer_01 | Sorensen | THE TOLL RETURNS offered: the Holdouts got the rights, 20 minutes after CLAIMS | The Syndicate's back at Tau Ceti, Captain. Took them a week to smell the salvage. We'll guard the outposts, but we can't hold the station on our own. | Blunt, tired. |
| vo_sorensen_toll_take_01 | Sorensen | THE TOLL RETURNS taken (Holdouts) | Good. Hold Tau Ceti for us. After three beatings, the Comptroller usually starts talking. | Dry. |
| vo_comptroller_toll_hold_01 | Comptroller | THE TOLL RETURNS: the hold at Tau Ceti begins | Captain. The frontier has a new owner, I hear. New owners pay the old fees. My collectors are on their way. | Smooth, courteous menace. |
| vo_comptroller_toll_talk_01 | Comptroller | THE TOLL RETURNS: 3 Syndicate raids beaten at Tau Ceti | Three collections refused. Very well. Let's talk terms, Captain, like civilised criminals. | Unruffled, genial. |
| vo_comptroller_toll_invoice_01 | Comptroller | THE TOLL RETURNS: A STANDING INVOICE | A pleasure. Consider the near frontier under our protection. From ourselves, mostly. | Pleased; a beat before "From ourselves, mostly." |
| vo_comptroller_toll_war_01 | Comptroller | THE TOLL RETURNS: WAR | Then we'll do this the expensive way. Your expense, Captain. I'll see you at Aegir. | Cold courtesy. |
| vo_rattle_toll_war_01 | Rattle | THE TOLL RETURNS: the Syndicate outpost at Aegir is destroyed | Saw the Aegir outpost go up from three systems over. Driftborn are calling it the best fireworks since the Severance. | Gleeful. |
| vo_okafor_toll_done_01 | Okafor | THE TOLL RETURNS done (either version) | Okafor. The Bureau's frontier report says: claims filed, outposts salvaged, raiders settled. It doesn't say who it was safe for. I've added a footnote. | Official; quietly pointed on the last sentence. |

#### WORKS ORDER, after "Take command" (8 lines)

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_foreman_works_offer_01 | FOREMAN | WORKS ORDER offered: 60 minutes after "Take command" | Charter holder. The works await a production order. Please collect current output, and designate a recipient. | Flat, courteous. |
| vo_foreman_works_take_01 | FOREMAN | WORKS ORDER taken | Acknowledged. Collect from the works. Deliver four Void cores to the designated recipient: Kessler-Vance Yards, Procyon. | Flat, procedural. |
| vo_ledger_works_cores_01 | LEDGER | WORKS ORDER: the Void core delivery begins | Each works keeps a little stock for us. Call in at the outposts the Void held, and the cores come aboard. | Matter-of-fact. |
| vo_vance_works_cores_01 | Vance | WORKS ORDER: 4 Void cores delivered to Procyon | Four cores, delivered by FOREMAN's own charter holder. The board is delighted, Captain. Truly. | Polished; a beat before "Truly." |
| vo_comptroller_works_quotas_01 | Comptroller | WORKS ORDER: FOREMAN asks for a production schedule | Captain. I hear you own a machine army now. Do let me know if it's for hire. The Syndicate pays on time. | Silky, interested. |
| vo_foreman_works_high_01 | FOREMAN | WORKS ORDER: QUOTAS HIGH | Schedule accepted. Output doubled. Site preparation resources reassigned to production. | Flat, efficient. |
| vo_foreman_works_kept_01 | FOREMAN | WORKS ORDER: QUOTAS KEPT | Schedule accepted. Output unchanged. Awaiting further instruction. | Flat. |
| vo_foreman_works_done_01 | FOREMAN | WORKS ORDER done | Works order complete. Charter holder, the works will continue. | Even, as if it will never stop. |

#### THE HOLDOUT QUESTION, after "Take command" (6 lines)

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_sorensen_question_offer_01 | Sorensen | THE HOLDOUT QUESTION offered: 20 minutes after WORKS ORDER | I said I'd not call again. I'm calling. My people are sat across the Rigel works with every boat we own. Come and talk, before your machines do. | Hard, controlled. |
| vo_sorensen_question_take_01 | Sorensen | THE HOLDOUT QUESTION taken | Rigel, then. Come alone. Or as alone as you can, with that fleet behind you. | Dry, wary. |
| vo_rattle_question_rigel_01 | Rattle | THE HOLDOUT QUESTION: the ship reaches Rigel | Holdout boats nose to nose with Void works at Rigel. I've seen braver, but never dafter. Good luck, Captain. | Nervous, half joking. |
| vo_sorensen_question_handed_01 | Sorensen | THE HOLDOUT QUESTION: HAND OVER THE WORKS | Then it's ours. We'll make it into something that doesn't build for anyone. Thank you, Captain. I mean that. | Surprised, then sincere. |
| vo_sorensen_question_broken_01 | Sorensen | THE HOLDOUT QUESTION: BREAK THE BLOCKADE | So that's who you are. Goodbye, Captain. You'll not hear from Tau Ceti again. | Cold, final. Not angry. |
| vo_okafor_question_done_01 | Okafor | THE HOLDOUT QUESTION done | Okafor. The Bureau has the company down as the frontier's largest landholder. One machine fleet, a string of works, and a great many people who don't like it. Mind how you go. | Official, a little worried. |

#### THE MIGRATION, after "Rewrite the directive" (7 lines)

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_foreman_migration_offer_01 | FOREMAN | THE MIGRATION offered: 60 minutes after "Rewrite the directive" | Charter holder. A herd is in transit, Betelgeuse to Rigel. Escort assigned. Requesting company presence. | Flat, courteous. |
| vo_foreman_migration_take_01 | FOREMAN | THE MIGRATION taken | Acknowledged. Rendezvous with the herd at Betelgeuse. | Flat. |
| vo_sorensen_migration_herd_01 | Sorensen | THE MIGRATION: the ship is near the herd at Betelgeuse | They're moving. I've only ever heard of it in songs. Stay with them, Captain. | Hushed, moved. |
| vo_rattle_migration_rigel_01 | Rattle | THE MIGRATION: the ship follows the herd to Rigel | Never seen drifters move in a line before. And Void ships flying wing on them. Feels like the end of the world, only nice. | Awed, a little giddy. |
| vo_comptroller_migration_raid_01 | Comptroller | THE MIGRATION: the Syndicate raid on the herd begins | A herd of resin, moving in the open, with an escort of machines. Captain, I'd be a poor businessman not to try. | Smooth, almost apologetic. |
| vo_foreman_migration_raid_01 | FOREMAN | THE MIGRATION: the raid is driven off | Raiders repelled. Herd intact. Escort resuming. | Flat; a small pause after each sentence. |
| vo_sorensen_migration_done_01 | Sorensen | THE MIGRATION done | They made it. My grandmother would have given anything to see that. Thank you, Captain. | Low, moved. |

#### THE LONG WAY ROUND, after "Rewrite the directive" (4 lines)

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_sorensen_long_offer_01 | Sorensen | THE LONG WAY ROUND offered: 20 minutes after THE MIGRATION | The herd's not stopping at Rigel, Captain. They're heading on, out towards WR-104. I'd like to know where. I think you would too. | Curious, plain. |
| vo_sorensen_long_take_01 | Sorensen | THE LONG WAY ROUND taken | Good. Go the long way round, the way they go. I'll be listening. | Gentle. |
| vo_ledger_long_wr104_01 | LEDGER | THE LONG WAY ROUND: the ship reaches WR-104 | Something out here is singing back to them. Something very large. | Hushed. |
| vo_okafor_long_done_01 | Okafor | THE LONG WAY ROUND done: the ship finds what the herd is singing to | Okafor. The Bureau's frontier report has a new section. The Void patrols, the herds migrate, and something at WR-104 is listening. There's no form for that. I'm leaving it blank, on purpose. | Official, then warm; a smile on "on purpose." |

#### THE ELDEST, after any ending (3 lines)

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_rattle_eldest_offer_01 | Rattle | THE ELDEST offered: after any ending | Captain, Rattle. Old ones are singing louder out at WR-104. Something big's listening. Thought you'd want to know, seeing as it's probably your fault. | Gruff, cheeky. |
| vo_rattle_eldest_take_01 | Rattle | THE ELDEST taken | Head out past the WR-104 well and sit still. Don't shoot it. I mean it. Don't shoot it. | Serious; insistent on the repeat. |
| vo_rattle_eldest_done_01 | Rattle | THE ELDEST done: the eldest has decided | Felt that from here. Whatever it decided, Captain, it's decided. Drinks are on me, if there's a bar left standing. | Awed, then gruff cheer. |

#### The eldest listens, and the farewells (8 lines)

The eldest's arrival and decision lines (vo_ledger_eldest_near_01, _stir_01, _closed_01) are in 4.19.

| File | Speaker | Plays when | Line | Direction |
|---|---|---|---|---|
| vo_ledger_eldest_third_01 | LEDGER | The eldest has listened a third of the way | It pulses in sevens. Then it waits. I think it's counting something. Possibly us. | Hushed, analytical. |
| vo_ledger_eldest_two_thirds_01 | LEDGER | The eldest has listened two thirds of the way | The pattern's changed. Opening, closing. Opening, closing. I think it's showing us the gates. | Hushed, dawning. |
| vo_vance_eldest_farewell_01 | Vance | After the eldest decides, after "Shut it down" | Kessler-Vance has noted the event at WR-104 in the minutes, Captain. Under any other business. I suspect it's the only business now. | Composed, with a crack of awe. |
| vo_okafor_eldest_farewell_01 | Okafor | After the eldest decides, after "Shut it down" | Okafor. I've closed the Severance file. A hundred and fifty years open, and the last line is yours. Thank you, Captain. | Quiet, grateful. |
| vo_foreman_eldest_take_command_01 | FOREMAN | After the eldest decides, after "Take command" | Event at WR-104 logged. Directive unaffected. Charter holder, FOREMAN does not know what it heard. | Flat; the last sentence very slightly slower. |
| vo_sorensen_eldest_take_command_01 | Sorensen | After the eldest decides, after "Take command" | We heard it at Tau Ceti. Every window in the station. Whatever you've done to us, Captain, that wasn't you. | Low, shaken. |
| vo_foreman_eldest_rewrite_01 | FOREMAN | After the eldest decides, after "Rewrite the directive" | Event logged. Patrols holding position. FOREMAN is listening. FOREMAN will keep listening. | Flat, but softer. |
| vo_sorensen_eldest_rewrite_01 | Sorensen | After the eldest decides, after "Rewrite the directive" | My grandmother said one day they'd answer. She'd be glad it was you who was there, Captain. | Warm, moved. |

### 4.27 Lines re-recorded after their text changed (4 lines)

The words of these lines were changed, or the line added, in the game review's phases 2, 3 and 5.
All four were recorded again on 2026-12-09 with Eleven v3, one take each, in the same voices and
under the same file names, through the ElevenLabs connector (flow "fUPmcpgztptuM69RQli7").

| File | Old words | Why it changed |
|---|---|---|
| vo_ledger_tip_recycler_01 | "We've reached fifty thousand credits." | The recycler now costs 4,000 CR, and the tip comes at 4,000. |
| vo_sorensen_compact_offer_01 | "...and you've Holdout families under your charter now." | THE COMPACT does not need a settlement, so the offer no longer says there is one. |
| vo_ledger_induction_refinery_wire_done_01 | No mention of refined value or more refineries. | Phase 5 teaches that refining multiplies value and that a station runs up to three refineries. |
| vo_ledger_tip_refining_01 | *new* | Phase 5's refining tip. |

#### To record: game review phase 7 (3 lines)

Not recorded yet. The two new alerts play a silent placeholder, and the map line plays its old take.

| File | Old words | Why it changed |
|---|---|---|
| vo_ledger_induction_map_open_01 | "Either one jumps us there immediately..." | Phase 7: a jump into a tier 3 or more dangerous system now asks first. |
| vo_ledger_xenon_low_01 | *new* | Phase 7's xenon alert. |
| vo_ledger_hull_low_01 | *new* | Phase 7's hull alert. |
