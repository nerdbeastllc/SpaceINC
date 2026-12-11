# Lore QA checklist

One play-through of the story, in the order the game offers it, to finish before `feature/lore` is merged to
`main`. Tick each box as it passes. When something fails, note what you saw next to the box: that is the bug
report.

The order below is the order `StoryArcTest` plays the story in. That test proves every mission is offered and
can be finished for all three endings. What it cannot prove is that a person can actually do each step, that the
lines play at the right moment, and that the story is worth playing. That is what this checklist is for.

While you play, keep a **cut list**: anything that is confusing, dull, or not worth its place. Cutting is a
better result than more content.

**Code check (2026-12-11).** Every item was checked against the code, config and tests; no box is ticked,
because that needs play. Six items were worded differently from what the game does, and are corrected below
(FREE PLAY's induction, Halcyon Gear, The Paperwork's 15 minutes, Rewrite's conditions, LEDGER's warning and
The Case for the Choir). Items marked *(tested)* are already proven by a test, so a quick look is enough: play
them for feel, not to find out whether they work. What no test covers, and play must: whether the raids at
Tau Ceti are winnable, whether a settlement survives its first hours, every line's timing, how clear each
objective and campaign stage reads, and the Archive's chain buttons on screen.

---

## 0. Before you start

- [ ] The game starts. **NEW GAME** offers **STORY** and **FREE PLAY**.
- [ ] A save made on `main` (before the lore work) loads without errors, as a STORY game, and does not start
      the induction. *(tested, apart from the induction)* Its induction stays unstarted, so combat training and
      the fabrication course are never offered to it, and The Paperwork comes at 15 minutes.
- [ ] A FREE PLAY game has no missions, but contracts, discoveries, settlements and campaigns still work. It
      does offer the induction (the mode menu says so), and the Archive decrypts nothing.
- [ ] Save and load at least once in every section below. Missions, standing, rank and campaigns come back as
      they were. *(tested)*

Speed-ups: the developer console (**~**, then `cheatMode`) has `grantCredits`, `grantItem`, `startTour` (start a
LEDGER tour by id) and `tip` (play a tip now). See `docs/dev-console.md`. There are no cheats for missions,
standing or rank, so the story has to be played.

## 1. Act 1: the core (rank 1 to 3)

- [ ] **The induction** plays on a new STORY game. Each step's line plays and the step moves on when done.
      Skipping it works. *(tested)*
- [ ] **The Paperwork** (Okafor) is offered once the induction is over or skipped, well before the first
      structure: the gate to Alpha Centauri, the Bureau, a contract from its board, then finishing it. Nothing is
      offered while a tour is on screen, so the 15-minute fallback only matters when the induction never started
      (an older save). Note how long a first-time induction takes: The Paperwork waits for it. *(tested)*
- [ ] **The first structure:** a trade exchange's Buy page sells structural beams, hull plates, deck plating and
      wire harnesses. Buy a depot's worth (about 55,000 CR) and a builder drone, and build a storage depot with
      no blueprint. The fabrication course is offered once it is finished and combat training is over.
      *(tested: the parts and their 55,000 CR)*
- [ ] **Combat training** is offered once the induction is over, at the first scavenger sighting or ten minutes
      on, whichever comes first.
- [ ] **Halcyon Gear** (Rattle), once first contact is over and either combat training is over or the company
      is rank 2: scan the signal in Sol's outer belt, then salvage the tug. *(tested)*
- [ ] **The Underbid** (Vance), at rank 2: the choice between working for Kessler-Vance and competing. Try
      the other option on a second save if you can. *(tested: competing only)*
- [ ] **The Charter** (Okafor), once rank 3 is ready: sign the charter at the Bureau. The company becomes
      rank 3. *(tested)*

## 2. Act 2: out of the core

- [ ] **The Long Table** (Sorensen): 20 iron, xenon, the drive jump to Tau Ceti, the Long Table. *(tested)*
- [ ] Holding Tau Ceti against a raid is winnable. If the ship is disabled, the tow home works.
- [ ] **The Drift** (Rattle): Teide, the Drift, the hauler near Teide I. *(tested)*
- [ ] **The Listening Post** (Okafor): the post near Vega II. *(tested)*
- [ ] **Salvage Rights** (Vance): the graveyard at Sirius B, then sell the fleet logs or keep them. *(tested)*
- [ ] **The First Invoice** (Comptroller) comes once the Syndicate has demanded tribute, even if the demand
      came before The Long Table was done. *(tested)*
- [ ] **Offer timers survive a load:** finish a mission whose next one waits (Lot 7 waits 120 minutes after The
      Codes), save, quit and load. The wait carries on from where it was; it does not start again. *(tested)*
- [ ] **Site Preparation** (LEDGER): the signal near Rigel II. The company becomes rank 4 once it also has a
      settlement. *(tested)*
- [ ] A settlement can be founded, and it survives its first hours.
- [ ] **Second Landing** (Sorensen), after Site Preparation: survey a marginal or habitable frontier world,
      build an outpost on it, carry 10 preserves and 20 hull plates, then found the settlement. Each step's
      objective says where to go; the company becomes rank 4 when the colonists land. *(tested: the steps, not a
      play-through to rank 4)*
- [ ] Below FRIENDLY with the Holdouts at rank 3, the factions window's rank line ends "NEEDS: FRIENDLY WITH
      THE HOLDOUTS (n / 20)". With a settlement standing, Holdout standing above 0 no longer falls on its own.
      *(tested)*
- [ ] Sorensen speaks once when the first settlement is founded.
- [ ] A logistics drone can be given a settlement (UPKEEP), a depot or the base station (EMPTY OUTPOSTS).
      Jump away and back: outposts in that system have been emptied *(tested)*, and the settlement's needs topped
      up. Away, a drone fetches only from your own structures, so the top-up needs a depot or outpost in that
      system holding what the settlement needs.
- [ ] **The Compact** (Sorensen): become FRIENDLY with the Holdouts, then sign the compact at the Long Table.
      Its offer and objective read true with or without a settlement.
- [ ] **The Song** (Rattle): the shoal in Betelgeuse II's upper air, the herd, and a leviathan rising. *(tested)*

## 3. Act 3: the Holdouts, the guns and the gate

- [ ] **The New Guns** (Okafor): the freighter near Aldebaran I. *(tested)*
- [ ] **The Hearing** (Vance): answer the petition at the Bureau. The company becomes rank 5 once it has also
      won a campaign. *(tested)*
- [ ] **The Severance File** (Okafor): the Bureau, then Betelgeuse's living well. It is offered after The New
      Guns whether or not The Song was done. *(tested)*
- [ ] Surveying Mars, Tau Ceti E and Rigel II and salvaging their surface sites decrypts the SURFACE SURVEYS
      entries; Second Landing files the fourth *(tested)*. The Archive's chain buttons stay inside the window.
- [ ] **Operation Lantern** (campaign): each stage is clear, and both endings (war, contract) are reachable.
- [ ] **The Rigel Line** (campaign), including delivering a Void core and destroying the Void outpost at Rigel.
- [ ] **The First Gate** (LEDGER), at rank 5: build a jump gate. The warning about living wells is clear.
- [ ] **The Foundry** (campaign) at Zeta Puppis, including holding it while FOREMAN's codes are read.

## 4. Act 4: the Directive

- [ ] **The Codes** (Okafor): the Crab pulsar, the command relay, hailing it, reading the Directive. It is
      not offered until The Severance File is done, even with the Foundry won. *(tested)*
- [ ] After The Codes, with no mission on the panel, the objective panel shows THE DIRECTIVE: where to choose,
      and each of Rewrite's conditions as MET or NOT YET. It goes once an ending is chosen. *(tested)*
- [ ] Between The Codes and the ending, letting Holdout standing fall below FRIENDLY makes LEDGER say so once
      for that fall (not again within 10 minutes). Recovering and falling again says it again. *(tested: it is
      said)*
- [ ] **The Case for the Dark** (Vance): survey the Foundry, then two Void cores to Procyon.
- [ ] **The Case for the Choir** (Sorensen): stay with the herd at Betelgeuse until it has shed 3 resin (near a
      risen leviathan a shed is 2 resin, so two sheds do it). "Do not harm it" is advice: harm does not fail the
      step, but it counts against Rewrite.
- [ ] **Lot 7** (LEDGER): Sirius B, then back to the relay. *(tested)*
- [ ] Hail the relay before The Codes is done (or with it put off): the Directive opens, but no ending can be
      chosen; the status line says to finish The Codes first. *(tested)*
- [ ] The Directive shows three choices. A choice needs two clicks *(tested)* and says it cannot be undone.
      **Rewrite** can be chosen only with all four of its conditions met: the Holdouts FRIENDLY, a leviathan
      seen, 1 gentle resin, and Choir harm of 15 or less (one living-well gate is 10). Until then its button
      reads NOT YET.

Save just before the choice, so each ending can be played from here.

## 5. The endings

**Shut it down**
- [ ] Void outposts go dark and leave a great wreck to salvage. *(tested)*
- [ ] **Claims** (Vance): find a dark outpost, salvage it with drones, then choose who gets the salvage rights.
      *(tested)*
- [ ] **The Toll Returns**: Vance's version if Kessler-Vance got the rights, Sorensen's if the Holdouts did.
      *(tested)*
- [ ] The Holdout militia or the Kessler-Vance convoys work the dark outposts, depending on the choice.

**Take command**
- [ ] **Works Order** (FOREMAN): the production schedule.
- [ ] **The Holdout Question** (Sorensen): the blockade of the Rigel works. *(tested, with Works Order)*

**Rewrite**
- [ ] **The Migration** (FOREMAN): follow the herd from Betelgeuse to Rigel.
- [ ] **The Long Way Round** (Sorensen): follow the herd to WR-104. *(tested, with The Migration)*

**All endings**
- [ ] **The Eldest** (Rattle): WR-104, within 120 km of the eldest, beyond the well, and stay while it listens.
      *(tested)*
- [ ] The game carries on after the eldest has decided. Saving and loading keeps the ending. *(tested)*
- [ ] When The Eldest is done, the closing card THE FRONTIER IS YOURS opens, with "COMPANY RANK 6: SOVEREIGN
      CHARTER" under it. Replaying the epilogue from the company window ends with it. *(tested)*
- [ ] Choosing any ending makes the company rank 6, SOVEREIGN CHARTER. Before that, the rank card reads
      "NEXT: SOVEREIGN CHARTER · CHOOSE THE DIRECTIVE'S ENDING". *(tested)*
- [ ] An older save with an ending chosen but The Codes unfinished loads with The Codes, both cases and Lot 7
      done, rank 6, and that ending's first mission (e.g. Claims) offered an hour after the choice. *(tested:
      Shut it down's Claims only)*
- [ ] Take command: the epilogue's frontier card says only Sorensen still picks up, so The Holdout Question
      from her makes sense.

## 6. Afterwards

- [ ] Every voice line you heard matched its subtitle. Note any that were missing, cut off or repeated.
- [ ] Note roughly how long the story took to play.
- [ ] Go through the cut list and decide what goes.
