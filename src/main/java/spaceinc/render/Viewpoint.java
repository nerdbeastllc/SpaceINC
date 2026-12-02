package spaceinc.render;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A camera to draw from: its matrices and where it is. */
public record Viewpoint(Matrix4f view, Matrix4f projection, Vector3f eye) {}
