package spaceinc.world;

/**
 * How jump gates look, from the jumpGates section of star_system.yaml.
 *
 * @param radius          radius of the dark centre, in km
 * @param minScreenRadius smallest on-screen radius in pixels, so far gates stay visible
 * @param lensRadius      radius of the Einstein ring, in gate radii
 * @param lensReach       how far out light is bent, in gate radii
 * @param glow            brightness of the rim
 */
public record JumpGateStyle(float radius, float minScreenRadius, float lensRadius, float lensReach, float glow) {}
