package spaceinc.render.fx;

/**
 * Something that lays out effects for the effects renderer: soft things such as smoke
 * into the solid batch, and anything that shines into the glow batch.
 */
interface FxPainter {
    /** @return true if there is nothing to draw this frame */
    boolean isEmpty();

    void paint(FxBatch solid, FxBatch glow);
}
