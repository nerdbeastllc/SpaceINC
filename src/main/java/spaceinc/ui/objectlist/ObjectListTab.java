package spaceinc.ui.objectlist;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.allies.AlliedShip;
import spaceinc.combat.allies.Allies;
import spaceinc.combat.Wreck;
import spaceinc.discovery.Site;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.ship.PlayerWreck;
import spaceinc.structures.PlayerStructure;
import spaceinc.world.StarSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The tabs of the object list panel, and what each one lists for the current system.
 */
public enum ObjectListTab {
    PLANETS("PLANETS", "NO PLANETS IN THIS SYSTEM") {
        @Override
        public List<Row> rows(GameState s) {
            List<Row> rows = new ArrayList<>();
            for (StarSystem.Planet p : s.starSystem.planets) addPlanet(rows, s, p);
            return rows;
        }
    },
    STATIONS("STATIONS", "NO STATIONS IN THIS SYSTEM") {
        /** The market stations, then the player's own structures here, unfinished ones marked. */
        @Override
        public List<Row> rows(GameState s) {
            StarSystem system = s.starSystem;
            List<Row> rows = new ArrayList<>();
            for (StarSystem.MarketStation st : system.marketStations) {
                rows.add(Row.plain(st.name, () -> system.describe(st)));
            }
            for (PlayerStructure ps : s.playerStructures) {
                if (ps.systemId.equals(s.currentSystemId)) rows.add(structureRow(ps));
            }
            return rows;
        }
    },
    SHIPS("SHIPS", "NO SHIPS IN THIS SYSTEM") {
        /** The player's ship, then what there is to shoot at, then allies, then the wrecks to salvage. */
        @Override
        public List<Row> rows(GameState s) {
            TargetInfo player = TargetInfo.forPlayerShip(s.ship);
            List<Row> rows = new ArrayList<>();
            rows.add(Row.plain(player.name, () -> player));
            for (CombatTarget t : s.combat.targets(s)) rows.add(targetRow(s, t));
            for (AlliedShip ally : Allies.all(s)) rows.add(new Row(ally.name(), Style.PLAIN, null, () -> TargetInfo.forAlly(ally), ALLY));
            for (Wreck w : s.combat.wrecks.inSystem(s.currentSystemId)) {
                rows.add(new Row(w.name, Style.PLAIN, null, w::toTarget, WRECK));
            }
            for (PlayerWreck w : s.combat.playerWrecks.inSystem(s.currentSystemId)) {
                rows.add(new Row(PlayerWreck.NAME, Style.PLAIN, null, w::toTarget, WRECK));
            }
            return rows;
        }
    },
    DRONES("DRONES", "NO DRONES DEPLOYED IN THIS SYSTEM") {
        @Override
        public List<Row> rows(GameState s) {
            return s.deployedDrones.stream()
                .filter(d -> d.systemId.equals(s.currentSystemId))
                .map(d -> {
                    TargetInfo drone = TargetInfo.forDrone(d);
                    return Row.plain(drone.name, () -> drone);
                })
                .toList();
        }
    },
    SITES("SITES", "NO SITES OR SIGNALS FOUND HERE") {
        /** Points of interest here: identified sites by name, and signals still to scan. */
        @Override
        public List<Row> rows(GameState s) {
            List<Row> rows = new ArrayList<>();
            for (Site site : s.discoveries.sites.shownIn(s.currentSystemId)) {
                rows.add(new Row(site.displayName(), Style.PLAIN, null,
                    () -> site.toTarget(s.starSystem, s.discoveries.rules), siteNote(site)));
            }
            TargetInfo well = s.wells.wellHere(s);
            if (well != null) {
                rows.add(Row.plain(well.name, () -> s.wells.wellHere(s)));
                rows.add(Row.plain(s.wells.fieldHere(s).name, () -> s.wells.fieldHere(s)));
            }
            if (spaceinc.directive.Relay.isHere(s)) rows.add(Row.plain(spaceinc.directive.Relay.NAME, () -> spaceinc.directive.Relay.target(s)));
            if (spaceinc.directive.Eldest.isHere(s)) rows.add(Row.plain(spaceinc.directive.Eldest.NAME, () -> s.directive.eldest.target(s)));
            return rows;
        }
    };

    /** How a row is laid out: where its name starts and what fold marker it carries. */
    enum Style {
        PLAIN("", 14f),
        EXPANDED("[-]", 44f),
        COLLAPSED("[+]", 44f),
        /** A planet with no moons, lined up with the planets that have them. */
        NO_CHILDREN("", 44f),
        CHILD("", 66f);

        final String marker;
        final float indent;

        Style(String marker, float indent) {
            this.marker = marker;
            this.indent = indent;
        }
    }

    /**
     * One line of the list. The target is only built when it is needed.
     *
     * @param foldKey identifies a row whose children can be hidden, otherwise null
     */
    public record Row(String name, Style style, String foldKey, Supplier<TargetInfo> target, String note) {
        Row(String name, Style style, String foldKey, Supplier<TargetInfo> target) {
            this(name, style, foldKey, target, null);
        }

        static Row plain(String name, Supplier<TargetInfo> target) {
            return new Row(name, Style.PLAIN, null, target);
        }
    }

    /** Shown after the name of a structure that is still being built. */
    static final String UNFINISHED = "(UNFINISHED)";

    /** Shown after a target the weapons are locked onto, or after one that is not. */
    static final String LOCKED = "(LOCKED)";
    static final String TARGET = "(TARGET)";
    /** Shown after a hostile ship that is not locked onto. */
    static final String HOSTILE = "(HOSTILE)";
    static final String CHOIR = "(CHOIR)";
    /** Shown after a ship on the company's side. */
    static final String ALLY = "(ALLY)";
    /** Shown after a wreck that can be salvaged. */
    static final String WRECK = "(WRECK)";

    /** Shown after a planet or moon that has been surveyed. */
    static final String SURVEYED = "(SURVEYED)";

    static String surveyNote(GameState s, String body) {
        return s.discoveries.surveys.isSurveyed(s.currentSystemId, body) ? SURVEYED : null;
    }

    /** After a signal, an unsalvaged site, or a salvaged one. */
    static String siteNote(Site site) {
        return switch (site.state()) {
            case SIGNAL -> "(SCAN)";
            case SALVAGED -> "(DONE)";
            default -> "(" + site.def.kind().label() + ")";
        };
    }

    private static Row targetRow(GameState s, CombatTarget t) {
        return new Row(t.name(), Style.PLAIN, null, () -> TargetInfo.forCombatTarget(t), targetNote(s, t));
    }

    private static String targetNote(GameState s, CombatTarget t) {
        if (s.combat.lock.isOn(t)) return LOCKED;
        if (t.isChoir()) return CHOIR;
        return t.isHostile() ? HOSTILE : TARGET;
    }

    /** A player's structure, named as its info panel names it, with a note while it is unfinished. */
    private static Row structureRow(PlayerStructure ps) {
        if (ps.settlement != null) {
            return new Row(ps.settlement.name, Style.PLAIN, null, () -> TargetInfo.forStructure(ps), "(" + ps.settlement.level + ")");
        }
        return new Row(ps.type.displayName, Style.PLAIN, null, () -> TargetInfo.forStructure(ps),
            ps.proto ? UNFINISHED : null);
    }

    final String label;
    final String emptyMessage;

    ObjectListTab(String label, String emptyMessage) {
        this.label = label;
        this.emptyMessage = emptyMessage;
    }

    public abstract List<Row> rows(GameState s);

    /** A planet's row, followed by its moons unless the player has folded them away. */
    private static void addPlanet(List<Row> rows, GameState s, StarSystem.Planet p) {
        StarSystem system = s.starSystem;
        Supplier<TargetInfo> planet = () -> system.describe(p);
        if (p.moons.isEmpty()) {
            rows.add(new Row(p.name, Style.NO_CHILDREN, null, planet, surveyNote(s, p.name)));
            return;
        }
        String key = s.currentSystemId + "/" + p.name;
        boolean collapsed = s.objectList.isCollapsed(key);
        rows.add(new Row(p.name, collapsed ? Style.COLLAPSED : Style.EXPANDED, key, planet, surveyNote(s, p.name)));
        if (collapsed) return;
        for (StarSystem.Moon m : p.moons) {
            rows.add(new Row(m.name, Style.CHILD, null, () -> system.describe(m), surveyNote(s, m.name)));
        }
    }
}
