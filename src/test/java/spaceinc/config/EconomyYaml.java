package spaceinc.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;

/**
 * Throwaway config files for the config loaders. The loaders read class path resources,
 * so each file is written beside the compiled tests and removed once it has been read.
 */
public final class EconomyYaml {
    /** The sections every item config must have, with a little of everything in them. */
    static final String REQUIRED = """
        economy:
          startingCredits: 5
          demand: { floor: 0.5, depthCredits: 100, recoveryMinutes: 2 }
          refinery:
            maxRefineries: 2
            feePerOre: 3
            rarityYield: { COMMON: 1.0, UNCOMMON: 0.5, RARE: 0.25 }
        survival:
          fuel: { OXYGEN: EL_O, HYDROGEN: EL_H, XENON: EL_XE }
          oxygenTankSeconds: 60
          hydrogenTankSeconds: 100
          afterburnerRate: 2.5
          lowOxygenUnits: 4
          criticalOxygenUnits: 2
          lowHydrogenUnits: 3
          gateRange: 12
          warp: { speed: 300, acceleration: 200, xenonTankSeconds: 4 }
          rescue: { creditsShare: 0.25, forfeits: [ORE, ELEMENT] }
        defaultSellPrice: 7
        defaultTileColor: [0.1, 0.2, 0.3]
        categories:
          ELEMENT: { massKg: 0.5, volumeM3: 0.25, color: [0.4, 0.5, 0.6] }
          ORE: { massKg: 4.0, volumeM3: 1.5 }
        elements:
          H: { name: "HYDROGEN", rarity: common }
          O: { name: "OXYGEN", rarity: COMMON }
          XE: { name: "XENON", rarity: UNCOMMON, massKg: 0.9 }
        ores:
          ICE: { name: "ICE", code: "IC", yields: [H, O] }
        drones:
          DIGGER: { name: "DIGGER", code: "DG", massKg: 3.0, volumeM3: 2.0, abilities: [mine, BUILD], model: mining, color: [1.0, 0.0, 0.5] }
        goods:
          TRINKET: { name: "TRINKET", code: "TR", category: JUNK, massKg: 1.5, volumeM3: 2.5 }
        market:
          - { item: EL_H, buy: 10, sell: 4 }
          - { item: ORE_ICE, sell: 0 }
        starterCargo:
          - { item: EL_O, count: 3, slot: [1, 2] }
        """;

    /** The sections a config may leave out. */
    static final String OPTIONAL = """
        mods:
          PLATE: { name: "PLATE", code: "PL", slotType: shield, summary: "ARMOR", hullHp: 10, massKg: 2.0, volumeM3: 1.0 }
        subcomponents:
          PART: { name: "PART", code: "PT", massKg: 2.0, volumeM3: 1.0 }
        blueprints:
          PART:
            name: "BP: PART"
            code: "BP"
            massKg: 0.1
            volumeM3: 0.2
            output: SUB_PART
            outputCount: 2
            buildTimeSec: 3.5
            inputs:
              - { item: EL_H, count: 6 }
        factoryMarket:
          - { item: BP_PART, buy: 100, sell: 50 }
        logistics:
          bufferJobs: 3
        """;

    private EconomyYaml() {}

    /** Reads this text as though it were a config resource. */
    static <T> T read(String text, Function<String, T> loader) {
        try {
            Path root = Path.of(EconomyYaml.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path file = Files.createTempFile(root, "economy-test-", ".yaml");
            try {
                Files.writeString(file, text);
                return loader.apply("/" + file.getFileName());
            } finally {
                Files.delete(file);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    public static YamlSection section(String text) {
        return read(text, YamlSection::fromResource);
    }

    /** The text with one part of it, which must be there exactly once, changed. */
    static String change(String text, String from, String to) {
        int at = text.indexOf(from);
        if (at < 0 || text.indexOf(from, at + 1) >= 0) {
            throw new AssertionError("Not in the config exactly once: " + from);
        }
        return text.replace(from, to);
    }
}
