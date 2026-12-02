package spaceinc.structures;

/**
 * Node kinds for the station/orbital Factory automation graph.
 * ASSEMBLER has 7 left-side input ports to wire to INPUT nodes.
 */
public enum FactoryNodeKind {
    INPUT("INPUT", 0, 1, 0.28f, 0.78f, 0.96f),
    ASSEMBLER("ASSEMBLER", 7, 1, 1.00f, 0.72f, 0.22f),
    OUTPUT("OUTPUT", 1, 0, 0.30f, 0.90f, 0.56f);

    public final String label;
    public final int leftPorts;
    public final int rightPorts;
    public final float accentR;
    public final float accentG;
    public final float accentB;

    FactoryNodeKind(String label, int leftPorts, int rightPorts,
                    float accentR, float accentG, float accentB) {
        this.label = label;
        this.leftPorts = leftPorts;
        this.rightPorts = rightPorts;
        this.accentR = accentR;
        this.accentG = accentG;
        this.accentB = accentB;
    }
}
