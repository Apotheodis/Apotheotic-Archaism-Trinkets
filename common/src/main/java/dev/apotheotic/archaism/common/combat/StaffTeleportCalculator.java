package dev.apotheotic.archaism.common.combat;

import java.util.ArrayList;
import java.util.List;

/** Pure forward-candidate scan for source mode 13; world safety checks stay in loader adapters. */
public final class StaffTeleportCalculator {
    public static final int SOURCE_MAX_DISTANCE = 25;
    public static final int SOURCE_STEP = 1;

    private StaffTeleportCalculator() {}

    /**
     * Returns candidates from farthest to nearest, matching the Bedrock scan.
     * The source keeps the player's current block Y and projects only X/Z.
     */
    public static List<Candidate> forwardCandidates(
            double originX,
            double originY,
            double originZ,
            double directionX,
            double directionZ
    ) {
        return forwardCandidates(originX, originY, originZ, directionX, directionZ,
                SOURCE_MAX_DISTANCE, SOURCE_STEP);
    }

    public static List<Candidate> forwardCandidates(
            double originX,
            double originY,
            double originZ,
            double directionX,
            double directionZ,
            int maxDistance,
            int step
    ) {
        if (!Double.isFinite(originX) || !Double.isFinite(originY)
                || !Double.isFinite(originZ) || !Double.isFinite(directionX)
                || !Double.isFinite(directionZ) || maxDistance <= 0 || step <= 0
                || maxDistance > 256) {
            return List.of();
        }

        int blockY = (int) Math.floor(originY);
        List<Candidate> candidates = new ArrayList<>((maxDistance + step - 1) / step);
        for (int distance = maxDistance; distance >= step; distance -= step) {
            int blockX = (int) Math.floor(originX + directionX * distance);
            int blockZ = (int) Math.floor(originZ + directionZ * distance);
            candidates.add(new Candidate(
                    blockX, blockY, blockZ,
                    blockX + 0.5D, blockY, blockZ + 0.5D, distance));
        }
        return List.copyOf(candidates);
    }

    public record Candidate(
            int blockX,
            int blockY,
            int blockZ,
            double destinationX,
            double destinationY,
            double destinationZ,
            int distance
    ) {}
}
