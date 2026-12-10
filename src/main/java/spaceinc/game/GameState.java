package spaceinc.game;

import spaceinc.combat.CombatWorld;
import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneJump;
import spaceinc.drones.OffscreenDrones;
import spaceinc.drones.logistics.LogisticsBoard;
import spaceinc.economy.MarketDemand;
import spaceinc.items.ModSlotType;
import spaceinc.items.ShipInventory;
import spaceinc.render.AsteroidField;
import spaceinc.render.CameraFocus;
import spaceinc.render.IsometricCamera;
import spaceinc.render.fx.MiningEffects;
import spaceinc.save.Autosave;
import spaceinc.save.AutosaveFiles;
import spaceinc.ship.Ship;
import spaceinc.company.Company;
import spaceinc.story.Story;
import spaceinc.story.StoryEvents;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.RefineryGraph;
import spaceinc.structures.RefinerySite;
import spaceinc.structures.StructureType;
import spaceinc.ui.WindowLayouts;
import spaceinc.ui.automation.RefineryView;
import spaceinc.ui.fleet.FleetState;
import spaceinc.ui.menu.LegalState;
import spaceinc.ui.objectlist.ObjectListState;
import spaceinc.ui.console.DevConsole;
import spaceinc.ui.story.StoryWindowState;
import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Central mutable game and UI state shared across input, simulation, and rendering.
 */
public class GameState {
    public int winWidth = 1440;
    public int winHeight = 900;
    public int fbWidth = 1440;
    public int fbHeight = 900;

    public boolean rightDragging = false;
    public double lastMouseX;
    public double lastMouseY;
    public double rightPressX;
    public double rightPressY;

    public final IsometricCamera camera = new IsometricCamera();
    public final CameraFocus cameraFocus = new CameraFocus(camera);
    public final GalaxyMap galaxyMap = new GalaxyMap();
    public final StarSystem starSystem = new StarSystem();
    public final Ship ship = new Ship();
    public AsteroidField asteroidField;

    public TargetInfo selectedTarget = null;
    public float currentElapsed = 0f;

    public boolean galaxyMapOpen = false;
    public float mapPanX = 0f;
    public float mapPanY = 0f;
    public float mapZoom = 0.72f;

    public boolean pauseMenuOpen = false;
    public String menuSubMode = null; // null, "SAVE", "LOAD", "SETTINGS"
    public final PlayerSettings settings = PlayerSettings.load(PlayerSettings.FILE);
    public boolean draggingVolume = false;
    public boolean draggingSfxVolume = false;
    /** The system scale on the slider, in percent; it is not the player's setting until applied and the game restarted. */
    public int pendingSystemScale = SystemScale.DEFAULT_PERCENT;
    public boolean draggingScale = false;
    /** Set by a menu that has finished the game's business and wants it closed. */
    public boolean quitRequested = false;
    /** The name the running game was loaded from or saved as; a new game gets an unused one. */
    public String gameName = AutosaveFiles.unusedGameName();
    /** STORY or FREE PLAY, chosen on NEW GAME and kept for the save. */
    public GameMode mode = GameMode.STORY;
    public final Autosave autosave = new Autosave();
    /** The text on the save screen, filled in from the game's name when the screen opens. */
    public String saveNameInput = "";
    public List<String> availableSaves = Collections.emptyList();
    /** The first save shown in the list on the save screen. */
    public int saveScroll = 0;
    /** The existing save the player is being asked to confirm replacing, or null. */
    public String saveToOverwrite = null;

    public final ObjectListState objectList = new ObjectListState();
    public final FleetState fleet = new FleetState();
    public final LegalState legal = new LegalState();
    /** The developer console the ~ key opens; cheats last only until the game closes. */
    public final DevConsole console = new DevConsole();
    public final StoryWindowState storyWindows = new StoryWindowState();
    /** True while the main menu is up and no game is being played. */
    public boolean atTitle = false;
    /** The save the main menu's CONTINUE button loads, or null if there is none. */
    public String continueSave = null;

    public boolean inventoryOpen = false;
    public float invX = 40f;
    public float invY = 140f;
    public float invW = 456f;
    public float invH = 356f;
    public boolean draggingInv = false;
    public boolean resizingInv = false;
    public float invDragOffX = 0f;
    public float invDragOffY = 0f;

    public boolean fittingOpen = false;
    public float fittingX = 140f;
    public float fittingY = 120f;
    public float fittingW = 620f;
    public float fittingH = 420f;
    public boolean draggingFitting = false;
    public boolean resizingFitting = false;
    public float fittingDragOffX = 0f;
    public float fittingDragOffY = 0f;
    public ModSlotType selectedFitCategory = null;
    public int selectedFitSlot = -1;
    public ModSlotType draggingFitCategory = null;
    public int draggingFitSlot = -1;

    public ShipInventory.CargoItem draggingItem = null;
    public ShipInventory.CargoItem splitSourceItem = null;
    public ShipInventory.CargoItem splitDialogTarget = null;
    public ShipInventory splitDialogInventory = null;
    public int splitDialogAmount = 1;
    public boolean draggingSlider = false;
    public float dragMouseX = 0f;
    public float dragMouseY = 0f;

    public boolean shipMenuOpen = false;
    public float shipMenuX = 0f;
    public float shipMenuY = 0f;
    public ShipInventory.CargoItem droneMenuTarget = null;
    public float droneMenuX = 0f;
    public float droneMenuY = 0f;

    public final List<Drone> deployedDrones = new ArrayList<>();
    /** Moves the rounds of drones in systems the player is not in. */
    public final OffscreenDrones offscreenDrones = new OffscreenDrones();
    /** The mining drones' beams and debris; only for show, never saved. */
    public final MiningEffects miningEffects = new MiningEffects();
    public int nextDroneId = 1;

    public final Map<String, ShipInventory> stationHangars = new HashMap<>();
    public final Map<String, RefineryGraph> stationRefineries = new HashMap<>();
    public final Map<String, FactoryGraph> stationFactories = new HashMap<>();
    /** Stations and structures the player has turned ALLOW LOGISTICS PICKUP off for. */
    public final Set<String> logisticsPickupBlocked = new HashSet<>();
    /** How long factories have been waiting for each item; never saved. */
    public final LogisticsBoard logistics = new LogisticsBoard();
    public StarSystem.MarketStation activeStation = null;
    public boolean stationHangarOpen = false;
    /** The player's structure whose storage the hangar window shows, or null for the station's hangar. */
    public PlayerStructure openStructure = null;
    /** The unfinished structure whose materials list is open, or null; not saved. */
    public String materialsStructureId = null;
    public boolean refineryOpen = false;
    /** Where the refinery window was last opened; null shows the active station's. Not saved. */
    public RefinerySite refinerySite = null;
    public boolean factoryOpen = false;
    public String activeFactoryId = null;
    public String activeFactoryTitle = null;
    public int activeFactoryMaxAssemblers = 2;
    public ShipInventory activeFactoryHangar = null;
    public boolean buildMenuOpen = false;
    public StructureType placingStructureType = null;
    public final Vector3f placementPos = new Vector3f();
    public boolean placementValid = false;
    public final List<PlayerStructure> playerStructures = new ArrayList<>();
    public int nextStructureId = 1;
    public int draggingFactoryNodeId = 0;
    public float factoryDragOffX = 0f;
    public float factoryDragOffY = 0f;
    public int factoryWiringFromNodeId = 0;
    public int factoryDropdownNodeId = 0;
    public int draggingRefineryNodeId = 0;
    public float refineryDragOffX = 0f;
    public float refineryDragOffY = 0f;
    public int wiringFromNodeId = 0;
    public int refineryDropdownNodeId = 0;
    public final RefineryView refineryView = new RefineryView();
    public float stationInvX = 520f;
    public float stationInvY = 180f;
    public float stationInvW = 456f;
    public float stationInvH = 356f;
    public boolean draggingStationInv = false;
    public boolean resizingStationInv = false;
    public float stationDragOffX = 0f;
    public float stationDragOffY = 0f;
    public ShipInventory draggingFromInventory = null;
    public ShipInventory draggingScrollInv = null;
    public float draggingScrollWinY = 0f;
    public float draggingScrollTrackH = 208f;

    public String marketMode = null; // null, "BUY", "SELL"
    public float marketX = -1f;
    public float marketY = -1f;
    public float marketW = 540f;
    public float marketH = 340f;
    public int marketScrollRow = 0;
    public boolean draggingMarket = false;
    public boolean resizingMarket = false;
    public boolean draggingMarketScroll = false;
    public float marketDragOffX = 0f;
    public float marketDragOffY = 0f;
    /** Status Banner (HUD toast/notification bar at top-left). */
    public String statusMsg = "";
    public float statusTimer = 0f;
    public int credits = ItemCatalog.get().economy.startingCredits();
    public final MarketDemand marketDemand = new MarketDemand(ItemCatalog.get().economy.demand());
    /** Time played with the world moving. */
    public final PlayClock playClock = new PlayClock();
    /** Weapons, targets, missiles in flight and wrecks. */
    public final CombatWorld combat = new CombatWorld();
    /** Comms, reputation and the systems visited. */
    public final Story story = new Story();
    /** The player's company: its name, livery, rank and contracts. */
    public final Company company = new Company();
    public final spaceinc.discovery.Discoveries discoveries = new spaceinc.discovery.Discoveries();
    /** Surface mines and gas harvesters: what they produce, and news of them. */
    public final spaceinc.structures.Outposts outposts = new spaceinc.structures.Outposts();
    /** Holdout settlements and colonies, and colonists on their way to them. */
    public final spaceinc.structures.Settlements settlements = new spaceinc.structures.Settlements();
    /** Wells, their well-glass, and the choir harm tally. */
    public final spaceinc.wells.Wells wells = new spaceinc.wells.Wells();
    /** Drifters and leviathans here, and which herds fled and leviathans dived elsewhere. */
    public final spaceinc.choir.Choir choir = new spaceinc.choir.Choir();
    /** FOREMAN's directive, and the ending chosen in its place. */
    public final spaceinc.directive.Directive directive = new spaceinc.directive.Directive();
    public String currentSystemId = "SOL";
    public Peril peril = Peril.NONE;
    /** A one-way jump the player has asked for once and must ask for again. */
    public String unconfirmedJumpId = null;
    /**
     * The item shown in a second card under the selected world target: cargo clicked in a hold, or an
     * item on a BUY terminal. The world target stays selected. Null for none; not saved.
     */
    public TargetInfo itemCard = null;
    /** The BUY terminal delivers into the ship's hold when in range; off, into the station hangar. */
    public boolean buyToHold = true;
    /** Play-clock seconds of the first click on CALL FOR TOW, or -1; not saved. */
    public double towAskedAt = -1.0;

    /** The game stands still behind the menus and the license, rescue and game over screens. */
    public boolean isPaused() {
        return atTitle || pauseMenuOpen || peril != Peril.NONE || legal.isOpen() || storyWindows.prologueCard >= 0;
    }

    /** Ends any drag of cargo, returning part of a split stack to where it came from. */
    public void putDownDraggedCargo() {
        if (splitSourceItem != null) {
            ShipInventory from = (draggingFromInventory != null) ? draggingFromInventory : ship.inventory;
            from.putBack(splitSourceItem, draggingItem.count);
        }
        draggingItem = null;
        splitSourceItem = null;
        draggingFromInventory = null;
    }

    /** Takes on a new window size and puts the player's windows where they belong in it. */
    public void resizeWindow(int width, int height) {
        winWidth = Math.max(1, width);
        winHeight = Math.max(1, height);
        WindowLayouts.restore(this);
    }

    /** Posts a timed notification to the HUD Status Banner. */
    public void setStatus(String msg) {
        this.statusMsg = msg;
        this.statusTimer = 3.5f;
    }

    public ShipInventory getHangarFor(StarSystem.MarketStation st) {
        return stationHangars.computeIfAbsent(st.id, k -> new ShipInventory(500_000.0, 250_000.0, false));
    }

    /** Where the refinery window shows: the site last opened, else the active station; null for neither. */
    public RefinerySite refinerySite() {
        if (refinerySite != null) return refinerySite;
        return activeStation == null ? null : RefinerySite.of(this, activeStation);
    }

    public RefineryGraph getRefineryFor(StarSystem.MarketStation st) {
        return stationRefineries.computeIfAbsent(st.id, k -> RefineryGraph.createDefault());
    }

    public FactoryGraph getFactoryFor(String stationId) {
        return stationFactories.computeIfAbsent(stationId, k -> FactoryGraph.createDefault());
    }

    public FactoryGraph getFactoryFor(StarSystem.MarketStation st) {
        return getFactoryFor(st.id);
    }

    public void openFactoryForStation(StarSystem.MarketStation st) {
        activeStation = st;
        activeFactoryId = st.id;
        activeFactoryTitle = st.name;
        activeFactoryMaxAssemblers = 2;
        activeFactoryHangar = getHangarFor(st);
        factoryOpen = true;
        setStatus("OPENED " + st.name + " FACTORY (MAX 2 ASSEMBLERS)");
    }

    public void openFactoryForStructure(PlayerStructure ps) {
        activeFactoryId = ps.id;
        activeFactoryTitle = ps.type.displayName;
        activeFactoryMaxAssemblers = 6;
        activeFactoryHangar = ps.inventory;
        factoryOpen = true;
        setStatus("OPENED " + ps.type.displayName + " FACTORY (MAX 6 ASSEMBLERS)");
    }

    public void jumpToSystem(GalaxyMap.SystemNode node) {
        String leaving = currentSystemId;
        currentSystemId = node.id;
        unconfirmedJumpId = null;
        ship.setWarping(false);
        OffscreenDrones.leave(this, leaving);
        starSystem.loadSystem(node, galaxyMap);
        spaceinc.wells.PlayerGates.sync(this);
        if (asteroidField != null) {
            asteroidField.setCoreFederation(node.isCoreFederation);
        }
        for (Drone d : deployedDrones) {
            d.targetPosSupplier = null;
        }
        fleet.reset();
        combat.threat.noteDeparture(this);
        combat.leaveSystem();
        combat.threat.arrive(this);
        selectedTarget = null;
        objectList.scroll = 0;
        activeStation = null;
        stationHangarOpen = false;
        openStructure = null;
        refineryOpen = false;
        refinerySite = null;
        wiringFromNodeId = 0;
        draggingRefineryNodeId = 0;
        refineryDropdownNodeId = 0;
        marketMode = null;
        cameraFocus.returnToShip();
        ship.position.set(Ship.arrivalPoint());
        ship.velocity.set(0f, 0f, 0f);
        ship.autopilot.disengage();
        OffscreenDrones.arrive(this);
        DroneJump.followShip(this, leaving);
        setStatus("JUMPED TO " + node.name + " SYSTEM");
        String news = combat.threat.takeArrivalNews();
        if (news != null) setStatus(news);
        StoryEvents.arrive(this, node);
    }
}
