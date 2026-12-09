package spaceinc.game;

import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;
import spaceinc.save.AutosaveFiles;
import spaceinc.save.HostileSaves;
import spaceinc.save.SaveManager;
import spaceinc.save.SavedScale;
import spaceinc.ship.Ship;
import spaceinc.story.StoryEvent;
import spaceinc.story.Prologue;
import spaceinc.story.StoryEvents;

import java.util.List;
import java.util.Map;

/**
 * Replaces the running game with a saved one or with a new one.
 */
public final class GameLoader {
    private GameLoader() {}

    /** Loads a saved game; the running game is untouched if the file cannot be read. */
    public static void load(GameState s, String saveName) {
        try {
            SaveManager.LoadedState st = SaveManager.loadGame(saveName);
            apply(s, st);
            StoryEvents.begin(s, StoryEvent.LOAD_GAME);
            s.gameName = AutosaveFiles.gameNameOf(saveName);
            s.setStatus("LOADED SAVE: " + saveName + ".PB (V" + st.schemaVersion + ")");
        } catch (Exception e) {
            s.setStatus("LOAD FAILED: " + e.getMessage());
        }
    }

    /** A new game in the same mode as the one on screen, as after the game is over. */
    public static void newGame(GameState s) {
        newGame(s, s.mode);
    }

    /** A new game in a mode, with no prologue. */
    public static void newGame(GameState s, GameMode mode) {
        newGame(s, mode, false);
    }

    /**
     * A new game in the mode chosen on the title screen, or again after the game is over. With the
     * prologue asked for, a STORY game opens with it, and LEDGER's greeting is its last card.
     */
    public static void newGame(GameState s, GameMode mode, boolean withPrologue) {
        SaveManager.LoadedState st = new SaveManager.LoadedState();
        st.mode = mode;
        st.credits = ItemCatalog.get().economy.startingCredits();
        st.shipItems = new ShipInventory().items;
        apply(s, st);
        boolean prologue = withPrologue && Prologue.plays(s);
        StoryEvents.begin(s, StoryEvent.NEW_GAME, !prologue);
        if (prologue) Prologue.start(s);
        s.gameName = AutosaveFiles.unusedGameName();
        s.setStatus("STARTED A NEW GAME");
    }

    private static void apply(GameState s, SaveManager.LoadedState st) {
        boolean rescaled = SavedScale.rescale(st);
        StoryEvents.mute(s);
        s.mode = st.mode;
        s.story.restore(st.story);
        s.story.missions.restore(st.missions);
        s.company.restore(st.company);
        s.company.campaigns.restore(st.campaigns);
        s.discoveries.restore(s, st.discoveries);
        s.settlements.restore(st.landings);
        s.wells.restore(st.wells);
        s.choir.restore(st.choir);
        s.directive.restore(st.directive);
        // Set before the system is loaded, so that its bodies are built where they were.
        s.starSystem.setOrbitSeconds(st.orbitSeconds);
        s.jumpToSystem(s.galaxyMap.findById(st.currentSystemId));
        s.credits = st.credits;
        s.playClock.restore(st.playSeconds);
        s.directive.settleLoaded(s);
        s.combat.wrecks.restore(st.wrecks, st.nextWreckId);
        HostileSaves.restore(s, st.combat);
        s.marketDemand.restore(st.marketGluts);
        restoreShip(s.ship, st);
        restoreStations(s, st);
        restoreDrones(s, st.deployedDrones);
        s.playerStructures.clear();
        s.playerStructures.addAll(st.playerStructures);
        s.nextStructureId = st.playerStructures.size() + 1;
        if (rescaled) SavedScale.clearOfBodies(s);
        s.autosave.restart();
        closeWindows(s);
    }

    private static void restoreShip(Ship ship, SaveManager.LoadedState st) {
        ship.position.set(st.shipPos);
        ship.yaw = st.shipYaw;
        ship.tanks.copyFrom(st.tanks);
        ship.inventory.items.clear();
        ship.inventory.items.addAll(st.shipItems);
        ship.inventory.selectedItem = null;
        ship.fitting.clear();
        for (SaveManager.SavedFit fit : st.fittedMods) {
            ModSpec mod = ItemCatalog.get().mods.get(fit.itemId());
            if (mod != null) ship.fitting.fit(fit.slotType(), fit.slotIndex(), mod);
        }
        ship.syncFittingStats();
        ship.hitpoints.restore(st.shipShieldDamage, st.shipHullDamage);
        ship.hitpoints.clampTo(ship.capacity());
    }

    private static void restoreStations(GameState s, SaveManager.LoadedState st) {
        s.stationHangars.clear();
        for (Map.Entry<String, List<ShipInventory.CargoItem>> e : st.stationHangars.entrySet()) {
            ShipInventory inv = new ShipInventory(500_000.0, 250_000.0, false);
            inv.items.addAll(e.getValue());
            s.stationHangars.put(e.getKey(), inv);
        }
        s.stationRefineries.clear();
        s.stationRefineries.putAll(st.stationRefineries);
        s.stationFactories.clear();
        s.stationFactories.putAll(st.stationFactories);
        s.logisticsPickupBlocked.clear();
        s.logisticsPickupBlocked.addAll(st.logisticsPickupBlocked);
    }

    private static void restoreDrones(GameState s, List<Drone> drones) {
        s.deployedDrones.clear();
        s.deployedDrones.addAll(drones);
        s.nextDroneId = drones.stream().mapToInt(d -> d.id).max().orElse(0) + 1;
    }

    /** Closes whatever was open on the replaced game, the main menu included. */
    public static void closeWindows(GameState s) {
        s.atTitle = false;
        s.ship.setWarping(false);
        s.peril = Peril.NONE;
        s.menuSubMode = null;
        s.pauseMenuOpen = false;
        s.galaxyMapOpen = false;
        s.factoryOpen = false;
        s.fleet.open = false;
        s.storyWindows.closeAll();
        s.buildMenuOpen = false;
        s.placingStructureType = null;
        s.shipMenuOpen = false;
        s.droneMenuTarget = null;
        s.draggingItem = null;
        s.splitSourceItem = null;
        s.splitDialogTarget = null;
    }
}
