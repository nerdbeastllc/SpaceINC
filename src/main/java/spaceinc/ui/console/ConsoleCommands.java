package spaceinc.ui.console;

import spaceinc.config.ItemCatalog;
import spaceinc.config.TipRules;
import spaceinc.game.GameState;
import spaceinc.items.ShipInventory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** The console's commands. Names are not case sensitive; cheats need cheatMode first. */
final class ConsoleCommands {
    /** The most items findItem lists. */
    static final int MAX_FOUND = 8;

    private interface Action {
        List<String> run(GameState s, DevConsole console, List<String> args);
    }

    private record Command(String name, String usage, boolean cheat, Action action) {}

    private static final List<Command> COMMANDS = List.of(
        new Command("help", "help", false, ConsoleCommands::help),
        new Command("cheatMode", "cheatMode  - turn cheats on or off", false, ConsoleCommands::cheatMode),
        new Command("grantCredits", "grantCredits <amount>", true, ConsoleCommands::grantCredits),
        new Command("grantItem", "grantItem <item id> [count]  - into the cargo hold", true, ConsoleCommands::grantItem),
        new Command("findItem", "findItem <text>  - item ids by id or name", false, ConsoleCommands::findItem),
        new Command("startTour", "startTour <tour id>", true, ConsoleCommands::startTour),
        new Command("tip", "tip <tip id>  - LEDGER says a tip now", true, ConsoleCommands::tip),
        new Command("resetTips", "resetTips  - forget which tips were said", true, ConsoleCommands::resetTips),
        new Command("raid", "raid  - a raid on this system at once", true, ConsoleCommands::raid),
        new Command("clear", "clear", false, ConsoleCommands::clear));

    private ConsoleCommands() {}

    /** Runs one typed line and returns what the console should print. */
    static List<String> run(GameState s, DevConsole console, String line) {
        List<String> words = Arrays.asList(line.trim().split("\\s+"));
        Command command = find(words.getFirst());
        if (command == null) return List.of("UNKNOWN COMMAND: " + words.getFirst() + ". TYPE help");
        if (command.cheat() && !console.cheatsOn()) return List.of("CHEATS ARE OFF. TYPE cheatMode FIRST");
        return command.action().run(s, console, words.subList(1, words.size()));
    }

    private static Command find(String name) {
        return COMMANDS.stream().filter(c -> c.name().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    private static List<String> help(GameState s, DevConsole console, List<String> args) {
        List<String> out = new ArrayList<>();
        out.add("CHEATS ARE " + (console.cheatsOn() ? "ON" : "OFF") + ". ~ OR ESC CLOSES. UP AND DOWN RECALL.");
        COMMANDS.forEach(c -> out.add("  " + c.usage() + (c.cheat() ? "  (CHEAT)" : "")));
        return out;
    }

    private static List<String> cheatMode(GameState s, DevConsole console, List<String> args) {
        console.setCheats(!console.cheatsOn());
        return List.of(console.cheatsOn() ? "CHEATS ON" : "CHEATS OFF");
    }

    private static List<String> grantCredits(GameState s, DevConsole console, List<String> args) {
        Long amount = number(args, 0);
        if (amount == null) return List.of("USAGE: grantCredits <amount>");
        s.credits = Math.clamp(s.credits + amount, 0, Integer.MAX_VALUE);
        return List.of(String.format(Locale.ROOT, "CREDITS: %,d CR", s.credits));
    }

    private static List<String> grantItem(GameState s, DevConsole console, List<String> args) {
        if (args.isEmpty()) return List.of("USAGE: grantItem <item id> [count]");
        String id = args.getFirst().toUpperCase(Locale.ROOT);
        ShipInventory.ItemSpec spec = ItemCatalog.get().items.get(id);
        if (spec == null) return List.of("NO ITEM " + id + ". TRY findItem");
        Long count = args.size() > 1 ? number(args, 1) : Long.valueOf(1);
        if (count == null || count < 1 || count > Integer.MAX_VALUE) return List.of("USAGE: grantItem <item id> [count]");
        if (!s.ship.inventory.addOrStack(spec, count.intValue())) return List.of("NOT ENOUGH ROOM IN THE CARGO HOLD");
        return List.of("ADDED " + count + " " + spec.name + " TO THE CARGO HOLD");
    }

    private static List<String> findItem(GameState s, DevConsole console, List<String> args) {
        String text = String.join(" ", args).toUpperCase(Locale.ROOT);
        List<String> found = ItemCatalog.get().items.values().stream()
            .filter(i -> i.id.contains(text) || i.name.toUpperCase(Locale.ROOT).contains(text))
            .map(i -> "  " + i.id + "  " + i.name)
            .toList();
        if (found.isEmpty()) return List.of("NO ITEMS MATCH " + text);
        if (found.size() <= MAX_FOUND) return found;
        List<String> out = new ArrayList<>(found.subList(0, MAX_FOUND));
        out.add("  AND " + (found.size() - MAX_FOUND) + " MORE");
        return out;
    }

    private static List<String> startTour(GameState s, DevConsole console, List<String> args) {
        if (args.isEmpty()) return List.of("USAGE: startTour <" + String.join(" | ", s.story.tours.saved().keySet()) + ">");
        String id = args.getFirst().toLowerCase(Locale.ROOT);
        if (!s.story.tours.start(s, id)) return List.of("NO TOUR " + id);
        return List.of("STARTED " + id);
    }

    private static List<String> tip(GameState s, DevConsole console, List<String> args) {
        if (args.isEmpty()) return List.of("USAGE: tip <" + String.join(" | ", TipRules.get().tips().stream().map(TipRules.Tip::id).toList()) + ">");
        String id = args.getFirst().toLowerCase(Locale.ROOT);
        if (!s.story.tips.sayNow(s, id)) return List.of("NO TIP " + id);
        return List.of("SAID " + id);
    }

    private static List<String> resetTips(GameState s, DevConsole console, List<String> args) {
        s.story.tips.forgetAll(s);
        return List.of("TIPS FORGOTTEN: EACH CAN COME AGAIN");
    }

    private static List<String> raid(GameState s, DevConsole console, List<String> args) {
        s.combat.threat.raid(s);
        return List.of("RAID LAUNCHED ON " + s.starSystem.systemName);
    }

    private static List<String> clear(GameState s, DevConsole console, List<String> args) {
        console.clear();
        return List.of();
    }

    /** The argument at this place as a whole number, with any commas or underscores left out; null if it is not one. */
    private static Long number(List<String> args, int at) {
        if (args.size() <= at) return null;
        try {
            return Long.parseLong(args.get(at).replace(",", "").replace("_", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
