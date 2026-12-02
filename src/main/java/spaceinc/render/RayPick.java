package spaceinc.render;

import org.joml.Vector3f;

/**
 * Whether a click's ray passes through a small object, with a reach that grows with
 * distance so that far objects stay clickable.
 */
public final class RayPick {
    /** The least part of the distance to the camera an object's reach is. */
    private static final float REACH_PER_DISTANCE = 0.025f;

    private RayPick() {}

    /**
     * How far along the ray the object is, or {@link Float#MAX_VALUE} if the ray misses it
     * or it is behind the ray's start.
     */
    public static float distanceAlong(Vector3f center, float radius, Vector3f rayOrigin, Vector3f rayDir) {
        Vector3f oc = new Vector3f(center).sub(rayOrigin);
        float proj = oc.dot(rayDir);
        if (proj <= 0f) return Float.MAX_VALUE;
        float reach = Math.max(radius, center.distance(rayOrigin) * REACH_PER_DISTANCE);
        float d2 = oc.lengthSquared() - proj * proj;
        return d2 <= reach * reach ? proj : Float.MAX_VALUE;
    }
}
