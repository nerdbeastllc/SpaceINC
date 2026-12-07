package spaceinc.testsupport;

import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;
import spaceinc.render.AsteroidField;
import spaceinc.world.StarSystem;

/**
 * Ready-made games for tests. None of this needs a window or a graphics card.
 */
public final class TestGames {
    public static final int WIDTH = 1440;
    public static final int HEIGHT = 900;

    private TestGames() {}

    /** A new game in the Sol system, as the player first sees it. */
    public static GameState sol() {
        return in("SOL");
    }

    /** A new game moved to the system with this id. */
    public static GameState in(String systemId) {
        GameState s = new GameState();
        s.asteroidField = new AsteroidField(1150, 1500);
        s.resizeWindow(WIDTH, HEIGHT);
        s.fbWidth = WIDTH;
        s.fbHeight = HEIGHT;
        s.jumpToSystem(s.galaxyMap.findById(systemId));
        s.statusMsg = "";
        s.statusTimer = 0f;
        return s;
    }

    public static StarSystem.Planet planet(GameState s, String name) {
        return s.starSystem.planets.stream().filter(p -> p.name.equals(name)).findFirst()
            .orElseThrow(() -> new AssertionError("No planet " + name + " in " + s.starSystem.systemName));
    }

    /** Puts this many of a configured item into an inventory, which must have room. */
    public static void give(ShipInventory inventory, String itemId, int count) {
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(itemId);
        if (spec == null || !inventory.addOrStack(spec, count)) {
            throw new AssertionError("Could not add " + count + " " + itemId);
        }
    }

    /** Empties an inventory of every unit of an item, such as the starter kit's spare xenon. */
    public static void takeAll(ShipInventory inventory, String itemId) {
        inventory.items.removeIf(i -> i.id.equals(itemId));
    }

    /** How many units of an item an inventory holds, over all its stacks. */
    public static int count(ShipInventory inventory, String itemId) {
        return inventory.items.stream().filter(i -> i.id.equals(itemId)).mapToInt(i -> i.count).sum();
    }
}
