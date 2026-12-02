package spaceinc.structures;

import spaceinc.config.LogisticsRules;
import spaceinc.items.BlueprintSpec;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * How much of each input a factory wants in its hangar: enough for a few jobs of every
 * production line that could run. A line counts only if the factory is running, the
 * assembler has a blueprint and an output, and the input is wired to it.
 */
public final class FactoryDemand {
    private FactoryDemand() {}

    /** Units wanted, by item id, in the order the lines use them. Empty for a paused factory. */
    public static Map<String, Integer> targets(FactoryGraph graph) {
        Map<String, Integer> wanted = new LinkedHashMap<>();
        if (graph == null || !graph.running) return wanted;
        int jobs = bufferJobs(graph);
        for (FactoryNode node : graph.nodes) {
            BlueprintSpec bp = FactoryController.liveBlueprint(graph, node);
            if (bp != null) addInputs(wanted, FactoryController.connectedInputs(graph, node.id), bp, jobs);
        }
        return wanted;
    }

    /** The factory's own buffer if it set one, otherwise the game-wide default. */
    public static int bufferJobs(FactoryGraph graph) {
        return graph.bufferJobs > 0 ? LogisticsRules.clampJobs(graph.bufferJobs) : LogisticsRules.get().bufferJobs();
    }

    private static void addInputs(Map<String, Integer> wanted, List<FactoryNode> inputs, BlueprintSpec bp, int jobs) {
        for (BlueprintSpec.Ingredient ing : bp.inputs()) {
            String itemId = ing.item().id;
            if (FactoryController.isWired(inputs, itemId)) wanted.merge(itemId, jobs * ing.count(), Integer::sum);
        }
    }
}
