package dev.apotheotic.archaism.common.combat;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure source-derived placement offsets for the Evoker Mask's two fang patterns.
 * Platform adapters raycast each offset down to a valid block surface and spawn
 * the native Evoker Fangs entity there.
 */
public final class StaffFangPattern {
    private StaffFangPattern() {}

    /** Eight fangs on a 2-block ring, rotated around the player's horizontal view vector. */
    public static List<FangPosition> circle(double directionX, double directionZ) {
        List<FangPosition> positions = new ArrayList<>(8);
        for (int index = 0; index < 8; index++) {
            double angle = (Math.PI * 2.0D / 8.0D) * index;
            double cosine = Math.cos(angle);
            double sine = Math.sin(angle);
            double rotatedX = directionX * cosine - directionZ * sine;
            double rotatedZ = directionX * sine + directionZ * cosine;
            positions.add(new FangPosition(rotatedX * 2.0D, -0.1D, rotatedZ * 2.0D, 0));
        }
        return List.copyOf(positions);
    }

    /** Nine fangs, 1.1 blocks apart, beginning one block along the full view vector. */
    public static List<FangPosition> line(double directionX, double directionY, double directionZ) {
        List<FangPosition> positions = new ArrayList<>(9);
        for (int index = 0; index < 9; index++) {
            double distance = 1.0D + index * 1.1D;
            positions.add(new FangPosition(
                    directionX * distance,
                    directionY * distance - 0.1D,
                    directionZ * distance,
                    index * 2
            ));
        }
        return List.copyOf(positions);
    }

    public record FangPosition(double x, double y, double z, int warmupTicks) {}
}
