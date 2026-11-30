package spaceinc;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The tabs of the object list panel, and what each one lists for the current system.
 */
public enum ObjectListTab {
    PLANETS("PLANETS", "NO PLANETS IN THIS SYSTEM") {
        @Override
        List<Row> rows(GameState s) {
            List<Row> rows = new ArrayList<>();
            for (StarSystem.Planet p : s.starSystem.planets) addPlanet(rows, s, p);
            return rows;
        }
    },
    STATIONS("STATIONS", "NO STATIONS IN THIS SYSTEM") {
        @Override
        List<Row> rows(GameState s) {
            StarSystem system = s.starSystem;
            return system.marketStations.stream()
                .map(st -> Row.plain(st.name, () -> system.describe(st)))
                .toList();
        }
    },
    SHIPS("SHIPS", "NO SHIPS IN THIS SYSTEM") {
        @Override
        List<Row> rows(GameState s) {
            TargetInfo player = TargetInfo.forPlayerShip(s.ship);
            return List.of(Row.plain(player.name, () -> player));
        }
    },
    DRONES("DRONES", "NO DRONES DEPLOYED IN THIS SYSTEM") {
        @Override
        List<Row> rows(GameState s) {
            return s.deployedDrones.stream()
                .filter(d -> d.systemId.equals(s.currentSystemId))
                .map(d -> {
                    TargetInfo drone = TargetInfo.forDrone(d);
                    return Row.plain(drone.name, () -> drone);
                })
                .toList();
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
    record Row(String name, Style style, String foldKey, Supplier<TargetInfo> target) {
        static Row plain(String name, Supplier<TargetInfo> target) {
            return new Row(name, Style.PLAIN, null, target);
        }
    }

    final String label;
    final String emptyMessage;

    ObjectListTab(String label, String emptyMessage) {
        this.label = label;
        this.emptyMessage = emptyMessage;
    }

    abstract List<Row> rows(GameState s);

    /** A planet's row, followed by its moons unless the player has folded them away. */
    private static void addPlanet(List<Row> rows, GameState s, StarSystem.Planet p) {
        StarSystem system = s.starSystem;
        Supplier<TargetInfo> planet = () -> system.describe(p);
        if (p.moons.isEmpty()) {
            rows.add(new Row(p.name, Style.NO_CHILDREN, null, planet));
            return;
        }
        String key = s.currentSystemId + "/" + p.name;
        boolean collapsed = s.objectList.isCollapsed(key);
        rows.add(new Row(p.name, collapsed ? Style.COLLAPSED : Style.EXPANDED, key, planet));
        if (collapsed) return;
        for (StarSystem.Moon m : p.moons) {
            rows.add(new Row(m.name, Style.CHILD, null, () -> system.describe(m)));
        }
    }
}
