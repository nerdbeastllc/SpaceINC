package spaceinc.structures;

/**
 * Node kinds for the station refinery automation graph. A MODIFIER node has no input
 * port: its output is wired to the optional modifier port of a refinery.
 */
public enum RefineryNodeKind {
    INPUT("INPUT", false, true, true, 0.28f, 0.78f, 0.96f),
    REFINERY("REFINERY", true, true, false, 1.00f, 0.72f, 0.22f),
    OUTPUT("OUTPUT", true, false, false, 0.30f, 0.90f, 0.56f),
    MODIFIER("MODIFIER", false, true, true, 0.80f, 0.50f, 0.98f);

    public final String label;
    public final boolean hasInputPort;
    public final boolean hasOutputPort;
    /** True if the node has a slot under its title that opens a list of choices. */
    public final boolean hasDropdown;
    public final float accentR;
    public final float accentG;
    public final float accentB;

    RefineryNodeKind(String label, boolean hasInputPort, boolean hasOutputPort, boolean hasDropdown,
                     float accentR, float accentG, float accentB) {
        this.label = label;
        this.hasInputPort = hasInputPort;
        this.hasOutputPort = hasOutputPort;
        this.hasDropdown = hasDropdown;
        this.accentR = accentR;
        this.accentG = accentG;
        this.accentB = accentB;
    }
}
