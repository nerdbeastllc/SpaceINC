package spaceinc;

/**
 * Extensible node kinds for the station refinery automation graph.
 * Future MODIFIER nodes can be added here with input/output ports.
 */
public enum RefineryNodeKind {
    INPUT("INPUT", false, true, 0.28f, 0.78f, 0.96f),
    REFINERY("REFINERY", true, true, 1.00f, 0.72f, 0.22f),
    OUTPUT("OUTPUT", true, false, 0.30f, 0.90f, 0.56f);

    public final String label;
    public final boolean hasInputPort;
    public final boolean hasOutputPort;
    public final float accentR;
    public final float accentG;
    public final float accentB;

    RefineryNodeKind(String label, boolean hasInputPort, boolean hasOutputPort,
                     float accentR, float accentG, float accentB) {
        this.label = label;
        this.hasInputPort = hasInputPort;
        this.hasOutputPort = hasOutputPort;
        this.accentR = accentR;
        this.accentG = accentG;
        this.accentB = accentB;
    }
}
