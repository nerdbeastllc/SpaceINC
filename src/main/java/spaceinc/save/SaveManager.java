package spaceinc.save;

import spaceinc.combat.Wreck;
import spaceinc.combat.allies.DroneOrder;
import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.economy.MarketDemand;
import spaceinc.game.DataFolder;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;
import spaceinc.ship.Ship;
import spaceinc.ship.ShipTanks;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.RefineryGraph;
import spaceinc.structures.RefineryNode;
import spaceinc.structures.RefineryNodeKind;
import spaceinc.world.StarSystemConfig;

import org.joml.Vector3f;
import spaceinc.proto.CargoItemState;
import spaceinc.proto.DeployedDroneState;
import spaceinc.proto.FactoryGraphState;
import spaceinc.proto.FittedModState;
import spaceinc.proto.InventoryState;
import spaceinc.proto.MarketGlutState;
import spaceinc.proto.PlayerStructureState;
import spaceinc.proto.RefineryGraphState;
import spaceinc.proto.RefineryNodeState;
import spaceinc.proto.RefineryWireState;
import spaceinc.proto.SaveGame;
import spaceinc.proto.ShipState;
import spaceinc.proto.TankState;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Versioned Protocol Buffers Save/Load Manager.
 *
 * BACKWARD COMPATIBILITY CONTRACT:
 * - Every save file includes schema_version (currently 1) in save_game.proto.
 * - Protobuf field numbers must never be changed or reused.
 * - Future fields default safely when reading older save files.
 */
public final class SaveManager {
    public static final int CURRENT_SCHEMA_VERSION = 1;
    private static final String SAVE_EXT = ".pb";
    private static final Path SAVE_DIR = DataFolder.resolve("saves");

    private SaveManager() {}

    public static List<String> listSaveNames() {
        List<String> names = new ArrayList<>();
        if (!Files.isDirectory(SAVE_DIR)) return names;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(SAVE_DIR, "*" + SAVE_EXT)) {
            for (Path p : stream) {
                String fn = p.getFileName().toString();
                names.add(fn.substring(0, fn.length() - SAVE_EXT.length()));
            }
        } catch (IOException ignored) {}
        Collections.sort(names);
        return names;
    }

    /** The save or autosave written most recently, if there is any. */
    public static Optional<String> newestSaveName() {
        return listSaveNames().stream().max(Comparator.comparing(SaveManager::writtenAt));
    }

    /** A save whose time cannot be read counts as the oldest. */
    private static FileTime writtenAt(String saveName) {
        try {
            return Files.getLastModifiedTime(path(saveName));
        } catch (IOException e) {
            return FileTime.fromMillis(0);
        }
    }

    public static String sanitizeFileName(String raw) {
        if (raw == null) return "quicksave";
        StringBuilder out = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == ' ') out.append('_');
            else if (isSafeFileChar(c)) out.append(c);
        }
        return (out.length() == 0) ? "quicksave" : out.toString();
    }

    private static boolean isSafeFileChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
            || (c >= '0' && c <= '9') || c == '_' || c == '-';
    }

    /** The file a game saved under this name goes in. */
    public static Path path(String rawName) {
        return SAVE_DIR.resolve(sanitizeFileName(rawName) + SAVE_EXT);
    }

    /**
     * The file of a save in the list. A file put in the folder by hand may have a name
     * that saving would change, such as one with a space in it, and it is still found.
     */
    private static Path existingPath(String saveName) {
        boolean plain = !saveName.isEmpty() && saveName.indexOf('/') < 0 && saveName.indexOf('\\') < 0
            && !saveName.contains("..");
        Path asListed = SAVE_DIR.resolve(saveName + SAVE_EXT);
        return plain && Files.isRegularFile(asListed) ? asListed : path(saveName);
    }

    /** True if saving under this name would replace a saved game. */
    public static boolean exists(String rawName) {
        return Files.exists(path(rawName));
    }

    public static void saveGame(String rawName, GameState state) throws IOException {
        write(path(rawName), state);
    }

    static void write(Path target, GameState state) throws IOException {
        Files.createDirectories(SAVE_DIR);
        SaveGame proto = buildSaveProto(state);
        try (OutputStream out = Files.newOutputStream(target)) {
            proto.writeTo(out);
        }
    }

    private static SaveGame buildSaveProto(GameState state) {
        SaveGame.Builder builder = SaveGame.newBuilder()
            .setSchemaVersion(CURRENT_SCHEMA_VERSION)
            .setCurrentSystemId(state.currentSystemId)
            .setCredits(state.credits)
            .setShip(buildShipProto(state.ship))
            .setTanks(toTankProto(state.ship.tanks))
            .setOrbitSeconds(state.starSystem.orbitSeconds())
            .setCombat(HostileSaves.addTo(WreckSaves.toProto(state.combat.wrecks, state.playClock), state.combat))
            .setDistanceScale(StarSystemConfig.distanceScale())
            .setStory(StorySaves.toProto(state.story.saved()))
            .setCompany(CampaignSaves.addTo(CompanySaves.toProto(state.company.saved()), state.company.campaigns.saved()))
            .setDiscoveries(DiscoverySaves.toProto(state.discoveries.saved()));
        SettlementSaves.addLandings(builder, state.settlements);
        builder.setWells(WellSaves.toProto(state.wells.saved()));
        builder.setChoir(ChoirSaves.toProto(state.choir.saved()));
        builder.setDirective(DirectiveSaves.toProto(state.directive.saved()));
        builder.setMissions(MissionSaves.toProto(state.story.missions.saved()));
        builder.setGameMode(state.mode.name());
        for (Map.Entry<String, ShipInventory> entry : state.stationHangars.entrySet()) {
            builder.putStationHangars(entry.getKey(), buildInventoryProto(entry.getValue().items));
        }
        for (Drone d : state.deployedDrones) {
            builder.addDeployedDrones(toDroneProto(d));
        }
        for (Map.Entry<String, RefineryGraph> e : state.stationRefineries.entrySet()) {
            builder.putStationRefineries(e.getKey(), toRefineryProto(e.getValue()));
        }
        for (Map.Entry<String, FactoryGraph> e : state.stationFactories.entrySet()) {
            builder.putStationFactories(e.getKey(), SaveStructureHelper.toFactoryProto(e.getValue()));
        }
        for (PlayerStructure ps : state.playerStructures) {
            builder.addPlayerStructures(SaveStructureHelper.toStructureProto(ps));
        }
        for (MarketDemand.Glut glut : state.marketDemand.snapshot()) {
            builder.addMarketGluts(toGlutProto(glut));
        }
        builder.addAllLogisticsPickupBlocked(new java.util.TreeSet<>(state.logisticsPickupBlocked));
        return builder.build();
    }

    private static TankState toTankProto(ShipTanks tanks) {
        return TankState.newBuilder()
            .setOxygen(tanks.level(ShipTanks.Tank.OXYGEN))
            .setHydrogen(tanks.level(ShipTanks.Tank.HYDROGEN))
            .setXenon(tanks.level(ShipTanks.Tank.XENON))
            .build();
    }

    private static void applyTankProto(TankState saved, ShipTanks tanks) {
        tanks.setLevel(ShipTanks.Tank.OXYGEN, saved.getOxygen());
        tanks.setLevel(ShipTanks.Tank.HYDROGEN, saved.getHydrogen());
        tanks.setLevel(ShipTanks.Tank.XENON, saved.getXenon());
    }

    private static MarketGlutState toGlutProto(MarketDemand.Glut glut) {
        return MarketGlutState.newBuilder()
            .setStationId(glut.stationId())
            .setItemId(glut.itemId())
            .setLevel(glut.level())
            .build();
    }

    private static RefineryGraphState toRefineryProto(RefineryGraph g) {
        RefineryGraphState.Builder b = RefineryGraphState.newBuilder()
            .setBaseEfficiency(g.baseEfficiency)
            .setRunning(g.running)
            .setNextNodeId(g.nextNodeId);
        for (RefineryNode n : g.nodes) b.addNodes(toRefineryNodeProto(n));
        for (RefineryGraph.Wire w : g.wires) {
            b.addWires(RefineryWireState.newBuilder().setFromNodeId(w.fromNodeId).setToNodeId(w.toNodeId).build());
        }
        return b.build();
    }

    private static RefineryNodeState toRefineryNodeProto(RefineryNode n) {
        RefineryNodeState.Builder b = RefineryNodeState.newBuilder()
            .setId(n.id).setKind(n.kind.name()).setX(n.x).setY(n.y).setProgress(n.progress);
        if (n.filterOre != null) b.setFilterOre(n.filterOre.key);
        if (n.processingOre != null) b.setProcessingOre(n.processingOre.key);
        if (n.modItemId != null) b.setModItem(n.modItemId);
        return b.build();
    }

    private static DeployedDroneState toDroneProto(Drone d) {
        DeployedDroneState.Builder b = DeployedDroneState.newBuilder()
            .setId(d.id)
            .setType(d.type.key)
            .setSystemId(d.systemId)
            .setX(d.position.x).setY(d.position.y).setZ(d.position.z)
            .setYaw(d.yaw)
            .setState(d.state.name())
            .setTargetX(d.lastTargetPos.x).setTargetY(d.lastTargetPos.y).setTargetZ(d.lastTargetPos.z)
            .setTargetRadius(d.targetRadius)
            .setSalvaging(d.salvaging)
            .setDepositMode(d.depositMode.name())
            .setDepositX(d.depositStationPos.x).setDepositY(d.depositStationPos.y).setDepositZ(d.depositStationPos.z);
        if (d.targetName != null) b.setTargetName(d.targetName);
        if (d.depositStationId != null) b.setDepositStationId(d.depositStationId);
        if (d.depositStationName != null) b.setDepositStationName(d.depositStationName);
        for (Map.Entry<MineralRegistry.OreType, Integer> e : d.cargoHold.entrySet()) {
            b.putCargoHold(e.getKey().key, e.getValue());
        }
        if (d.buildStructureId != null) b.setBuildStructureId(d.buildStructureId);
        if (d.supplyStationId != null) b.setSupplyStationId(d.supplyStationId);
        b.putAllBuildCargo(d.itemCargo);
        if (d.logisticsSiteId != null) b.setLogisticsSiteId(d.logisticsSiteId);
        if (d.pickupSiteId != null) b.setPickupSiteId(d.pickupSiteId);
        b.putAllPickupPlan(d.pickupPlan);
        b.setShieldDamage((float) d.hitpoints.shieldDamage()).setHullDamage((float) d.hitpoints.hullDamage());
        b.setCombatOrder(d.order.name());
        OffscreenSaves.write(d, b);
        return b.build();
    }

    private static ShipState buildShipProto(Ship ship) {
        ShipState.Builder b = ShipState.newBuilder()
            .setX(ship.position.x)
            .setY(ship.position.y)
            .setZ(ship.position.z)
            .setYaw(ship.yaw)
            .setShieldDamage((float) ship.hitpoints.shieldDamage())
            .setHullDamage((float) ship.hitpoints.hullDamage())
            .setInventory(buildInventoryProto(ship.inventory.items));
        for (ModSlotType type : ModSlotType.values()) {
            for (int i = 0; i < ship.fitting.slotCount(type); i++) {
                ModSpec mod = ship.fitting.get(type, i);
                if (mod != null) {
                    b.addFittedMods(FittedModState.newBuilder()
                        .setSlotType(type.name())
                        .setSlotIndex(i)
                        .setItemId(mod.item().id)
                        .build());
                }
            }
        }
        return b.build();
    }

    static InventoryState buildInventoryProto(List<ShipInventory.CargoItem> items) {
        InventoryState.Builder builder = InventoryState.newBuilder();
        for (ShipInventory.CargoItem it : items) {
            builder.addItems(toItemProto(it));
        }
        return builder.build();
    }

    private static CargoItemState toItemProto(ShipInventory.CargoItem it) {
        return CargoItemState.newBuilder()
            .setId(it.id)
            .setName(it.name)
            .setShortCode(it.shortCode)
            .setKind(it.kind)
            .setCount(it.count)
            .setStackable(it.stackable)
            .setUnitMassKg(it.unitMassKg)
            .setUnitVolumeM3(it.unitVolumeM3)
            .setGridCol(it.gridCol)
            .setGridRow(it.gridRow)
            .build();
    }

    public static LoadedState loadGame(String saveName) throws IOException {
        SaveGame proto;
        try (InputStream in = Files.newInputStream(existingPath(saveName))) {
            proto = SaveGame.parseFrom(in);
        }
        // A file with nothing in it would read as a game with no credits or cargo.
        if (proto.equals(SaveGame.getDefaultInstance())) throw new IOException("The save file is empty");

        LoadedState state = new LoadedState();
        state.schemaVersion = (proto.getSchemaVersion() > 0) ? proto.getSchemaVersion() : 1;
        if (!proto.getCurrentSystemId().isEmpty()) state.currentSystemId = proto.getCurrentSystemId();
        state.credits = proto.getCredits();
        state.orbitSeconds = proto.getOrbitSeconds();
        state.playSeconds = proto.getCombat().getPlaySeconds();
        WreckSaves.read(proto.getCombat(), state);
        state.combat = proto.getCombat();
        state.story = StorySaves.fromProto(proto.getStory());
        state.company = CompanySaves.fromProto(proto);
        state.campaigns = CampaignSaves.fromProto(proto);
        state.discoveries = DiscoverySaves.fromProto(proto);
        state.landings.addAll(SettlementSaves.landings(proto));
        state.wells = WellSaves.fromProto(proto);
        state.choir = ChoirSaves.fromProto(proto);
        state.directive = DirectiveSaves.fromProto(proto);
        state.missions = MissionSaves.fromProto(proto);
        state.mode = spaceinc.game.GameMode.named(proto.getGameMode());
        state.distanceScale = (proto.getDistanceScale() > 0f)
            ? proto.getDistanceScale() : StarSystemConfig.baseDistanceScale();
        if (proto.hasShip()) applyShipProto(proto.getShip(), state);
        // Without a saved ship it starts at the arrival point, which was made for this game's scale.
        else state.shipPos.mul(1f / SavedScale.ratio(state));
        if (proto.hasTanks()) applyTankProto(proto.getTanks(), state.tanks);
        loadStationAndStructureData(proto, state);
        for (MarketGlutState g : proto.getMarketGlutsList()) {
            state.marketGluts.add(new MarketDemand.Glut(g.getStationId(), g.getItemId(), g.getLevel()));
        }
        return state;
    }

    private static void loadStationAndStructureData(SaveGame proto, LoadedState state) {
        for (Map.Entry<String, InventoryState> e : proto.getStationHangarsMap().entrySet()) {
            state.stationHangars.put(e.getKey(), parseItems(e.getValue()));
        }
        for (DeployedDroneState ds : proto.getDeployedDronesList()) {
            Drone drone = fromDroneProto(ds);
            if (drone != null) state.deployedDrones.add(drone);
        }
        for (Map.Entry<String, RefineryGraphState> e : proto.getStationRefineriesMap().entrySet()) {
            state.stationRefineries.put(e.getKey(), fromRefineryProto(e.getValue()));
        }
        for (Map.Entry<String, FactoryGraphState> e : proto.getStationFactoriesMap().entrySet()) {
            state.stationFactories.put(e.getKey(), SaveStructureHelper.fromFactoryProto(e.getValue()));
        }
        for (PlayerStructureState ss : proto.getPlayerStructuresList()) {
            state.playerStructures.add(SaveStructureHelper.fromStructureProto(ss));
        }
        state.logisticsPickupBlocked.addAll(proto.getLogisticsPickupBlockedList());
    }

    private static RefineryGraph fromRefineryProto(RefineryGraphState gs) {
        RefineryGraph g = new RefineryGraph();
        if (gs.getBaseEfficiency() > 0f) g.baseEfficiency = gs.getBaseEfficiency();
        g.running = gs.getRunning();
        g.nextNodeId = Math.max(1, gs.getNextNodeId());
        for (RefineryNodeState ns : gs.getNodesList()) g.nodes.add(fromRefineryNodeProto(ns));
        for (RefineryWireState ws : gs.getWiresList()) g.wires.add(new RefineryGraph.Wire(ws.getFromNodeId(), ws.getToNodeId()));
        return g;
    }

    private static RefineryNode fromRefineryNodeProto(RefineryNodeState ns) {
        RefineryNodeKind kind = RefineryNodeKind.valueOf(ns.getKind().isEmpty() ? "REFINERY" : ns.getKind());
        RefineryNode n = new RefineryNode(Math.max(1, ns.getId()), kind, ns.getX(), ns.getY());
        n.progress = ns.getProgress();
        n.filterOre = MineralRegistry.findOre(ns.getFilterOre());
        n.processingOre = MineralRegistry.findOre(ns.getProcessingOre());
        if (!ns.getModItem().isEmpty()) n.modItemId = ns.getModItem();
        return n;
    }

    /** Returns null when config no longer defines the saved drone's type. */
    private static Drone fromDroneProto(DeployedDroneState ds) {
        DroneType type = DroneType.find(ds.getType().isEmpty() ? "MINING" : ds.getType());
        if (type == null) return null;
        String sysId = ds.getSystemId().isEmpty() ? "SOL" : ds.getSystemId();
        Drone d = new Drone(Math.max(1, ds.getId()), type, sysId, new Vector3f(ds.getX(), ds.getY(), ds.getZ()));
        d.yaw = ds.getYaw();
        if (!ds.getState().isEmpty()) d.state = Drone.State.valueOf(ds.getState());
        if (!ds.getTargetName().isEmpty()) d.targetName = ds.getTargetName();
        d.lastTargetPos.set(ds.getTargetX(), ds.getTargetY(), ds.getTargetZ());
        if (ds.getTargetRadius() > 0f) d.targetRadius = ds.getTargetRadius();
        d.salvaging = ds.getSalvaging();
        applyDroneDepositProto(ds, d);
        applyDroneCargoProto(ds, d);
        applyDroneBuildProto(ds, d);
        applyDroneCombatProto(ds, d);
        OffscreenSaves.read(ds, d);
        return d;
    }

    private static void applyDroneBuildProto(DeployedDroneState ds, Drone d) {
        if (!ds.getBuildStructureId().isEmpty()) d.buildStructureId = ds.getBuildStructureId();
        if (!ds.getSupplyStationId().isEmpty()) d.supplyStationId = ds.getSupplyStationId();
        d.itemCargo.putAll(ds.getBuildCargoMap());
        if (!ds.getLogisticsSiteId().isEmpty()) d.logisticsSiteId = ds.getLogisticsSiteId();
        if (!ds.getPickupSiteId().isEmpty()) d.pickupSiteId = ds.getPickupSiteId();
        d.pickupPlan.putAll(ds.getPickupPlanMap());
    }

    /** An order an attack target was given for is kept as guarding, since the target is not saved. */
    private static void applyDroneCombatProto(DeployedDroneState ds, Drone d) {
        d.hitpoints.restore(ds.getShieldDamage(), ds.getHullDamage());
        DroneOrder order = ds.getCombatOrder().isEmpty() ? DroneOrder.GUARD_SHIP : DroneOrder.valueOf(ds.getCombatOrder());
        d.order = order == DroneOrder.ATTACK_TARGET ? DroneOrder.GUARD_SHIP : order;
    }

    private static void applyDroneDepositProto(DeployedDroneState ds, Drone d) {
        if (!ds.getDepositMode().isEmpty()) d.depositMode = Drone.DepositMode.valueOf(ds.getDepositMode());
        if (!ds.getDepositStationId().isEmpty()) d.depositStationId = ds.getDepositStationId();
        if (!ds.getDepositStationName().isEmpty()) d.depositStationName = ds.getDepositStationName();
        d.depositStationPos.set(ds.getDepositX(), ds.getDepositY(), ds.getDepositZ());
    }

    private static void applyDroneCargoProto(DeployedDroneState ds, Drone d) {
        for (Map.Entry<String, Integer> e : ds.getCargoHoldMap().entrySet()) {
            addSavedOre(d, e.getKey(), Math.max(0, e.getValue()));
        }
        if (d.cargoHold.isEmpty() && ds.getCargoCount() > 0) {
            addSavedOre(d, ds.getCargoOre(), ds.getCargoCount());
        }
    }

    /** Ore that config no longer defines is dropped. */
    private static void addSavedOre(Drone d, String oreKey, int count) {
        MineralRegistry.OreType ore = MineralRegistry.findOre(oreKey);
        if (ore != null) d.cargoHold.put(ore, count);
    }

    private static void applyShipProto(ShipState ship, LoadedState state) {
        state.shipPos.set(ship.getX(), ship.getY(), ship.getZ());
        state.shipYaw = ship.getYaw();
        state.shipShieldDamage = ship.getShieldDamage();
        state.shipHullDamage = ship.getHullDamage();
        if (ship.hasInventory()) {
            state.shipItems = parseItems(ship.getInventory());
        }
        for (FittedModState fm : ship.getFittedModsList()) {
            try {
                state.fittedMods.add(new SavedFit(
                    ModSlotType.valueOf(fm.getSlotType()), fm.getSlotIndex(), fm.getItemId()));
            } catch (IllegalArgumentException ignored) {
                // Unknown slot category from a newer/removed config is skipped safely.
            }
        }
    }

    static List<ShipInventory.CargoItem> parseItems(InventoryState inv) {
        List<ShipInventory.CargoItem> list = new ArrayList<>();
        for (CargoItemState c : inv.getItemsList()) {
            int count = Math.max(1, c.getCount());
            list.add(new ShipInventory.CargoItem(toItemSpec(c), count, c.getGridCol(), c.getGridRow()));
        }
        return list;
    }

    /** Known items take their current config definition; unknown ids keep what was saved. */
    private static ShipInventory.ItemSpec toItemSpec(CargoItemState c) {
        ShipInventory.ItemSpec known = ItemCatalog.get().items.get(c.getId());
        return (known != null) ? known : savedItemSpec(c);
    }

    private static ShipInventory.ItemSpec savedItemSpec(CargoItemState c) {
        return new ShipInventory.ItemSpec(
            c.getId().isEmpty() ? "UNKNOWN" : c.getId(),
            c.getName().isEmpty() ? "UNKNOWN ITEM" : c.getName(),
            c.getShortCode().isEmpty() ? "?" : c.getShortCode(),
            c.getKind().isEmpty() ? "ORE" : c.getKind(),
            c.getStackable(),
            (c.getUnitMassKg() > 0.0) ? c.getUnitMassKg() : 1.0,
            (c.getUnitVolumeM3() > 0.0) ? c.getUnitVolumeM3() : 1.0
        );
    }

    public record SavedFit(ModSlotType slotType, int slotIndex, String itemId) {}

    public static class LoadedState {
        public int schemaVersion = 1;
        public String currentSystemId = "SOL";
        public int credits;
        public double orbitSeconds;
        /** Seconds played with the world moving. */
        public double playSeconds;
        /** The wrecks left lying about, and the number the next one gets. */
        public final List<Wreck> wrecks = new ArrayList<>();
        public int nextWreckId = 1;
        /** The rest of the fight, put back once the system is loaded: hostiles, the threat clock and the player's wrecks. */
        public spaceinc.proto.CombatState combat = spaceinc.proto.CombatState.getDefaultInstance();
        /** Comms and reputation; a new game's for a save made before them. */
        public spaceinc.story.Story.Saved story = spaceinc.story.Story.Saved.NEW_GAME;
        public spaceinc.company.Company.Saved company = spaceinc.company.Company.Saved.NONE;
        public spaceinc.company.Campaigns.Saved campaigns = spaceinc.company.Campaigns.Saved.NONE;
        public spaceinc.discovery.Discoveries.Saved discoveries = spaceinc.discovery.Discoveries.Saved.NONE;
        /** Colonists on their way to found settlements. */
        public final List<spaceinc.structures.Settlements.Landing> landings = new ArrayList<>();
        public spaceinc.wells.Wells.Saved wells = spaceinc.wells.Wells.Saved.NONE;
        public spaceinc.choir.Choir.Saved choir = spaceinc.choir.Choir.Saved.NONE;
        public spaceinc.directive.Directive.Saved directive = spaceinc.directive.Directive.Saved.NONE;
        public spaceinc.story.Missions.Saved missions = spaceinc.story.Missions.Saved.NONE;
        /** STORY or FREE PLAY; STORY for a save made before modes. */
        public spaceinc.game.GameMode mode = spaceinc.game.GameMode.STORY;
        /** The distance scale the game was saved at; a new game is made at the current one. */
        public float distanceScale = StarSystemConfig.distanceScale();
        public final List<MarketDemand.Glut> marketGluts = new ArrayList<>();
        public final Vector3f shipPos = Ship.arrivalPoint();
        public final ShipTanks tanks = new ShipTanks();
        public float shipYaw = (float) Math.PI;
        /** Damage the ship had taken; 0 is undamaged. */
        public float shipShieldDamage;
        public float shipHullDamage;
        public List<ShipInventory.CargoItem> shipItems = new ArrayList<>();
        public final List<SavedFit> fittedMods = new ArrayList<>();
        public final Map<String, List<ShipInventory.CargoItem>> stationHangars = new HashMap<>();
        public final List<Drone> deployedDrones = new ArrayList<>();
        public final Map<String, RefineryGraph> stationRefineries = new HashMap<>();
        public final Map<String, FactoryGraph> stationFactories = new HashMap<>();
        public final List<PlayerStructure> playerStructures = new ArrayList<>();
        public final java.util.Set<String> logisticsPickupBlocked = new java.util.HashSet<>();
    }
}
