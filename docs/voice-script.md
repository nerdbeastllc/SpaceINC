# Voice Script: Comms (Phases 1 and 2)

The recording script for every voiced comms line in phases 1 and 2 of `docs/lore-features-roadmap.md`. Each
line has a fixed file name. The game finds a line's audio by that name, and shows the same words on
the comms card. The characters and their voices come from `docs/universe-bible.md`.

A spreadsheet copy of every line is in `docs/voice-script.csv` (one row per file), for working through
the recordings in order.

---

## 1. Files

| Rule | Value |
|---|---|
| Format | **MP3, 44.1 kHz, 128 kbps or higher** (ElevenLabs' default `mp3_44100_128` is fine). The game already decodes MP3 with JLayer for the soundtrack. |
| Folder | `src/main/resources/audio/voice/<speaker>/`, e.g. `audio/voice/ledger/` |
| File name | `vo_<speaker>_<event>_<nn>.mp3`, all lower case, e.g. `vo_ledger_drone_destroyed_01.mp3` |
| Line id | The file name without `.mp3`. `comms.yaml` refers to lines by this id. |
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

### 2.2 Voices to design now, recorded in later phases

Design these now so the cast sounds like one world, but there are no phase 1 lines for them.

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
| vo_ledger_new_game_01 | New game (once) | Good morning. According to my records, it is FC 263 and you are not authorised personnel. I'll assume one of those is wrong. | Booting up. Slight pause after "Good morning." |
| vo_ledger_load_game_01 | A save is loaded | Welcome back. Nothing has exploded since you left. That I know of. | Flat. Tiny pause before "That I know of." |
| vo_ledger_load_game_02 | A save is loaded | Systems online. The company is still solvent, which surprised me too. | Dry. |
| vo_ledger_load_game_03 | A save is loaded | You're back. I kept the books. They didn't keep themselves, despite my requests. | Mildly put-upon. |

#### Drones

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_drone_destroyed_01 | A drone is destroyed | Drone lost. I've filed it under unplanned depreciation. | Deadpan report. |
| vo_ledger_drone_destroyed_02 | A drone is destroyed | We've lost a drone. On the bright side, it no longer needs maintenance. | Looking for the positive, unconvincingly. |
| vo_ledger_drone_destroyed_03 | A drone is destroyed | Drone destroyed. I'll add it to the list of things that seemed like a good idea. | Weary. |
| vo_ledger_drone_destroyed_04 | A drone is destroyed | That drone has left the company. Not voluntarily. | Beat before "Not voluntarily." |
| vo_ledger_drone_destroyed_05 | A drone is destroyed | Another drone gone. At this rate we're in the debris business. | Dry. |
| vo_ledger_drone_destroyed_06 | A drone is destroyed | Drone down. I'd recommend we stop parking them next to people with guns. | Advisory, faintly pointed. |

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

### 4.5 LEDGER: the induction (phase 2, 55 lines)

The guided tutorial from phase 2 of the roadmap. Each step has a start, a nudge (once, if the player is
stuck) and a done line. The lines never name keys or buttons: those are on the HUD objective line, so
controls can change without re-recording.

**Recorded:** all 55 lines on 2026-12-03 with Eleven v3 and the LEDGER voice, one take each (flow
"SpaceINC - LEDGER induction lines").

#### Offer, skipping and resuming

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_offer_01 | New game, with the TAKE THE INDUCTION / SKIP card (once) | Halcyon policy requires every new contractor to complete the induction. Halcyon no longer exists, so the policy is unenforceable. I'd still recommend it. | Reading a regulation. Small beat before the last sentence. |
| vo_ledger_induction_skip_01 | The player skips the induction | Induction skipped. I've noted that you are either very experienced or very confident. We'll find out which. | Flat, faintly ominous on the last sentence. |
| vo_ledger_induction_resume_01 | A save is loaded during the induction | Resuming your induction where you left it. You were doing adequately. | Brisk. "Adequately" is a compliment. |
| vo_ledger_induction_already_01 | A step starts with its goal already met | Already done. I'll mark it complete and pretend I asked. | Dry. |
| vo_ledger_induction_already_02 | A step starts with its goal already met | You're ahead of the syllabus. Moving on. | Mildly impressed, hiding it. |
| vo_ledger_induction_air_reserve_01 | Oxygen reaches the low warning during the induction (once) | Air is low. I've released Halcyon's induction reserve. It was meant for trainees. That's you. | Calm and quick. Bad news, good news, same tone. |

#### 1. Flight

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_flight_01 | Step 1 starts | Module one: flight. The ship goes where you point it, which already puts it ahead of most contractors. Take her out a little way. | Starting a lecture. Brief pause after "flight." |
| vo_ledger_induction_flight_nudge_01 | Step 1 not done after a while | The ship is still parked. That's very safe, and very unprofitable. | Patient. |
| vo_ledger_induction_flight_done_01 | Step 1 done | Good. You've moved, and nothing hit us. Both of those go on the form. | Ticking boxes. |

#### 2. Camera

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_camera_01 | Step 2 starts | You can turn the view and pull it in or out. Situational awareness is cheaper than hull plating. | Matter of fact. |
| vo_ledger_induction_camera_nudge_01 | Step 2 not done after a while | Have a look around. Space is mostly behind you, and so is trouble. | Light. |
| vo_ledger_induction_camera_done_01 | Step 2 done | Excellent. Now you can see what's coming. Usually invoices. | Deadpan on "Usually invoices." |

#### 3. Targets

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_targets_01 | Step 3 starts | Pick something and look at it properly. A target tells you what it is, what it holds, and what you can do with it. | Instructional. |
| vo_ledger_induction_targets_nudge_01 | Step 3 not done after a while | Any asteroid will do. They are not shy. | Dry. |
| vo_ledger_induction_targets_done_01 | Step 3 done | Target acquired. Mostly rock, with commercial ambitions. | Appraising. |

#### 4. Life support

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_life_support_01 | Step 4 starts | Now, the dull part that keeps you alive. Your tanks hold oxygen for breathing and hydrogen for the engines. When a tank runs dry, it draws a fresh unit from the cargo hold. | Careful, slower. This one matters. |
| vo_ledger_induction_life_support_nudge_01 | Step 4 not done after a while | Open the cargo hold. I'd like you to see the air you're breathing. While there is some. | Pointed pause before "While there is some." |
| vo_ledger_induction_life_support_done_01 | Step 4 done | That's our oxygen and our hydrogen. When either runs out, so do we. Stations sell more, and a refinery can make it from ice. | Even. No drama, which is the drama. |

#### 5. Deploying a drone

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_drone_deploy_01 | Step 5 starts | There's a mining drone in the hold. It works for nothing and complains to no one. Let's put it outside. | Fond, in a dry way. |
| vo_ledger_induction_drone_deploy_nudge_01 | Step 5 not done after a while | The drone is still in the hold. It is not mining from in there. I've checked. | Flat. Beat before "I've checked." |
| vo_ledger_induction_drone_deploy_done_01 | Step 5 done | Drone deployed. That is our entire workforce, in one unit. | Mock pride. |

#### 6. Fleet command

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_fleet_01 | Step 6 starts | Drones need orders. Open fleet command, pick the drone, and assign it to an asteroid. | Clear and practical. |
| vo_ledger_induction_fleet_nudge_01 | Step 6 not done after a while | The drone is waiting for instructions. It will wait forever. It is very loyal, and very literal. | Slight sigh. |
| vo_ledger_induction_fleet_done_01 | Step 6 done | Assigned. It will mine until it's full, then bring the ore back to us. | Satisfied. |

#### 7. First ore

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_ore_01 | Step 7 starts | Now we wait for a delivery. Ore comes back to the ship's hold, and the hold is where money starts. | Unhurried. |
| vo_ledger_induction_ore_nudge_01 | Step 7 not done after a while | Mining is slow. I'd recommend patience, or a second drone. Patience is cheaper. | Accountant's advice. |
| vo_ledger_induction_ore_done_01 | Step 7 done | Ore in the hold. Technically, we are now a mining company. | Quietly pleased. |

#### 8. Stations

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_station_01 | Step 8 starts | Ore is worth nothing out here. Find a station and get close enough to trade. | Practical. |
| vo_ledger_induction_station_nudge_01 | Step 8 not done after a while | Stations are the large, lit structures. Target one and close the distance. | Patient. |
| vo_ledger_induction_station_done_01 | Step 8 done | In range. The station will talk to us now. Mostly about money. | Dry. |

#### 9. Hangar

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_hangar_01 | Step 9 starts | Stations rent hangar space. Anything stored there is safe from pirates, debt collectors, and you. | Beat before "and you." |
| vo_ledger_induction_hangar_nudge_01 | Step 9 not done after a while | Open the station's inventory and move something across. The hangar won't fill itself, though I have asked. | Put-upon. |
| vo_ledger_induction_hangar_done_01 | Step 9 done | Stored. If we lose the ship, we don't lose the hangar. | Reassuring, technically. |

#### 10. Selling

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_sell_01 | Step 10 starts | Now sell something. Prices differ between stations, and they fall if you flood a market. | Teaching. |
| vo_ledger_induction_sell_nudge_01 | Step 10 not done after a while | The market is open. All you have to do is say yes to money. | Coaxing. |
| vo_ledger_induction_sell_done_01 | Step 10 done | Sold. Our first revenue. I've framed it. | Deadpan sentiment. |

#### 11. Buying air

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_buy_air_01 | Step 11 starts | With that money, buy oxygen. It is the one purchase I will never question. | Firm. |
| vo_ledger_induction_buy_air_nudge_01 | Step 11 not done after a while | We still need air. I'm not being dramatic. I'm being numerical. | Flat. Beat between sentences. |
| vo_ledger_induction_buy_air_done_01 | Step 11 done | Air secured. You keep breathing, and I keep the receipts. | Content. |

#### 12. Refinery

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_refinery_01 | Step 12 starts | A refinery turns raw ore into elements. Water ice gives oxygen and hydrogen. Quartz gives oxygen too. Gas harvests give xenon, for the warp drive. | List-like, even pace. |
| vo_ledger_induction_refinery_nudge_01 | Step 12 not done after a while | Open the refinery. Buying air works, but making it is cheaper. | Thrifty. |
| vo_ledger_induction_refinery_done_01 | Step 12 done | Mine ice, refine it, breathe it. Very circular. Very economical. | Approving. |

#### 13. Warp

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_warp_01 | Step 13 starts | Distances inside a system are large. The warp drive covers them quickly, and burns xenon to do it. | Explaining. |
| vo_ledger_induction_warp_nudge_01 | Step 13 not done after a while | Pick something far away and engage the warp drive. Mind the xenon. | Brief. |
| vo_ledger_induction_warp_done_01 | Step 13 done | Warp complete. Everything arrived, including you. | Dry relief. |

#### 14. Galaxy map

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_map_01 | Step 14 starts | The galaxy map shows every system we can reach. Gates take us between them for free. Jumping without a gate costs xenon. | Clear. |
| vo_ledger_induction_map_nudge_01 | Step 14 not done after a while | Open the galaxy map. The frontier is out there, and so is most of the profit. | Faint enthusiasm, suppressed. |
| vo_ledger_induction_map_done_01 | Step 14 done | The further out, the richer the ore, and the worse the neighbours. Halcyon's surveys were very clear on both. | Knowing. Slight weight on "Halcyon's." |

#### 15. Building

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_build_01 | Step 15 starts | A company that only mines is a drone with ambitions. Structures mine, refine and defend while you're elsewhere. Open the build menu. | Pitching, flatly. |
| vo_ledger_induction_build_nudge_01 | Step 15 not done after a while | Open the build menu and have a look. Looking is free. Building isn't. | Dry. |
| vo_ledger_induction_build_done_01 | Step 15 done | Place a structure, then assign builder drones to it. They'll need materials. They always need materials. | Weary on the repeat. |

#### 16. Fitting and combat

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_fitting_01 | Step 16 starts | Last module. The frontier is not empty. Your ship can carry weapons and shields. Open the fitting screen. | Serious for once, still calm. |
| vo_ledger_induction_fitting_nudge_01 | Step 16 not done after a while | Open the fitting screen. I'd rather you met the weapons before you meet the pirates. | Pointed. |
| vo_ledger_induction_fitting_done_01 | Step 16 done | Fitted ships live longer. Unfitted ships become my paperwork. | Deadpan. |

#### Sign-off

| File | Plays when | Line | Direction |
|---|---|---|---|
| vo_ledger_induction_graduate_01 | Step 16 done (the induction ends) | Induction complete. By Halcyon standards, you are now a certified contractor. By any other standard, you are a person with a ship and a drone. It's a start. | Formal, then dry. Warm on "It's a start." |

**Total: 80 lines for phase 1 (recorded) and 55 for phase 2 (recorded).**

---

## 5. Recording tips

- **Generate several takes** per line and keep the best. ElevenLabs output varies between takes,
  especially at lower stability.
- **Audio tags (Eleven v3 only):** for delivery you can add tags such as `[sighs]`, `[whispers]`,
  `[deadpan]` or `[laughs]` to the text you generate from. Never put them in the on-screen line.
  Useful places: `[sighs]` before LEDGER's ship-disabled lines, `[whispers]` for Rattle's rumours.
- **Pauses:** an ellipsis (`...`) or a full stop gives a natural beat. The script already places them.
- **Keep settings fixed** per character once you're happy, and note any changes in this file.
- **Commercial use:** check your ElevenLabs plan includes a commercial licence before shipping
  (see `docs/release-legal-checklist.md`).

## 6. Adding lines later

New events or variants go into the right speaker's table with the next free number, and into
`docs/voice-script.csv`. Phase 3 (contracts and rank) will add lines for Okafor, Margit Vance and
LEDGER. The prologue and Act 1 story pass will add the first scripted conversations.
