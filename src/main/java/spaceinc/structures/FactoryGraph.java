package spaceinc.structures;

import java.util.ArrayList;
import java.util.List;

/**
 * Node-and-wire manufacturing graph owned by a Factory station or Orbital Factory.
 */
public class FactoryGraph {
    public static class Wire {
        public final int fromNodeId;
        public final int toNodeId;
        public final int toPort;

        public Wire(int fromNodeId, int toNodeId, int toPort) {
            this.fromNodeId = fromNodeId;
            this.toNodeId = toNodeId;
            this.toPort = toPort;
        }
    }

    public final List<FactoryNode> nodes = new ArrayList<>();
    public final List<Wire> wires = new ArrayList<>();
    public int nextNodeId = 1;
    public boolean running = true;
    /** Jobs finished since the game began; not saved. */
    public int jobsDone = 0;
    /** Jobs' worth of each input logistics drones fill this factory to; 0 uses the game-wide default. */
    public int bufferJobs = 0;

    public static FactoryGraph createDefault() {
        FactoryGraph g = new FactoryGraph();
        FactoryNode in1 = g.addNode(FactoryNodeKind.INPUT, 70f, 120f);
        FactoryNode in2 = g.addNode(FactoryNodeKind.INPUT, 70f, 250f);
        FactoryNode asm = g.addNode(FactoryNodeKind.ASSEMBLER, 360f, 140f);
        FactoryNode out = g.addNode(FactoryNodeKind.OUTPUT, 680f, 165f);
        g.addWire(in1.id, asm.id, 0);
        g.addWire(in2.id, asm.id, 1);
        g.addWire(asm.id, out.id, 0);
        return g;
    }

    public FactoryNode addNode(FactoryNodeKind kind, float x, float y) {
        FactoryNode node = new FactoryNode(nextNodeId++, kind, x, y);
        nodes.add(node);
        return node;
    }

    public void removeNode(int nodeId) {
        nodes.removeIf(n -> n.id == nodeId);
        wires.removeIf(w -> w.fromNodeId == nodeId || w.toNodeId == nodeId);
    }

    public boolean addWire(int fromId, int toId, int toPort) {
        FactoryNode from = findNode(fromId);
        FactoryNode to = findNode(toId);
        if (!isValidWire(from, to, toPort)) return false;
        wires.removeIf(w -> w.toNodeId == toId && w.toPort == toPort);
        wires.add(new Wire(fromId, toId, toPort));
        return true;
    }

    private static boolean isValidWire(FactoryNode from, FactoryNode to, int toPort) {
        if (from == null || to == null || from.id == to.id) return false;
        return from.kind.rightPorts > 0 && toPort >= 0 && toPort < to.kind.leftPorts;
    }

    public FactoryNode findNode(int id) {
        for (FactoryNode n : nodes) {
            if (n.id == id) return n;
        }
        return null;
    }
}
