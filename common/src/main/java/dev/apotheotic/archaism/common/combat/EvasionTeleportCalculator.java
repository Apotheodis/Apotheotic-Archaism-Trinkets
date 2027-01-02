package dev.apotheotic.archaism.common.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Deterministic coordinate projection for the Bedrock evasion and evasive-fire searches.
 * Loader adapters supply the sampled offsets and perform native block/collision checks.
 */
public final class EvasionTeleportCalculator {
    public static final int EVASION_ATTEMPTS = 8;
    public static final int EVASION_OFFSET_RANGE = 6; // [-6, 6)
    public static final int FIRE_ATTEMPTS = 4;
    public static final int FIRE_OFFSET_RANGE = 20; // [-20, 20)

    private EvasionTeleportCalculator() {}

    /**
     * Projects the Bedrock eight-attempt evasion samples to candidate feet blocks.
     * The adapter should choose the first candidate with air at feet and non-air below.
     */
    public static Candidate evasionCandidate(
            double originX, double originY, double originZ, Offset sample
    ) {
        if (!validOrigin(originX, originY, originZ) || !validOffset(sample)) return null;
        int blockX = floor(originX + sample.x());
        int blockY = floor(originY);
        int blockZ = floor(originZ + sample.z());
        return new Candidate(blockX, blockY, blockZ,
                blockX + 0.5D, blockY, blockZ + 0.5D,
                squaredDistance(originX, originY, originZ, blockX, blockY, blockZ));
    }

    public static List<Candidate> evasionCandidates(
            double originX, double originY, double originZ, List<Offset> samples
    ) {
        if (samples == null || samples.isEmpty() || samples.size() > EVASION_ATTEMPTS) return List.of();
        List<Candidate> candidates = new ArrayList<>(samples.size());
        for (Offset sample : samples) {
            Candidate candidate = evasionCandidate(originX, originY, originZ, sample);
            if (candidate != null) candidates.add(candidate);
        }
        return List.copyOf(candidates);
    }

    /**
     * Projects the Bedrock four-attempt water search. Candidates are returned nearest-first,
     * preserving original attempt/Y scan order for equal distances. The adapter should select
     * the first whose block is water and whose block above is air.
     */
    public static List<Candidate> fireEscapeCandidates(
            double originX, double originY, double originZ, List<Offset> samples
    ) {
        if (!validOrigin(originX, originY, originZ) || samples == null || samples.isEmpty()
                || samples.size() > FIRE_ATTEMPTS) return List.of();
        List<Candidate> candidates = new ArrayList<>(samples.size() * 8);
        for (Offset sample : samples) {
            if (!validOffset(sample)) continue;
            int blockX = floor(originX + sample.x());
            int blockZ = floor(originZ + sample.z());
            for (int blockY = floor(originY + 4.0D); blockY > originY - 4.0D; blockY--) {
                candidates.add(new Candidate(blockX, blockY, blockZ,
                        blockX + 0.5D, blockY, blockZ + 0.5D,
                        squaredDistance(originX, originY, originZ, blockX, blockY, blockZ)));
            }
        }
        candidates.sort(Comparator.comparingDouble(Candidate::distanceSquared));
        return List.copyOf(candidates);
    }

    private static boolean validOrigin(double x, double y, double z) {
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)
                && Math.abs(x) <= Integer.MAX_VALUE / 2.0D
                && Math.abs(y) <= Integer.MAX_VALUE / 2.0D
                && Math.abs(z) <= Integer.MAX_VALUE / 2.0D;
    }

    private static boolean validOffset(Offset offset) {
        return offset != null && Double.isFinite(offset.x()) && Double.isFinite(offset.z());
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }

    private static double squaredDistance(
            double originX, double originY, double originZ,
            double blockX, double blockY, double blockZ
    ) {
        double dx = originX - blockX;
        double dy = originY - blockY;
        double dz = originZ - blockZ;
        return dx * dx + dy * dy + dz * dz;
    }

    public record Offset(double x, double z) {}

    public record Candidate(
            int blockX, int blockY, int blockZ,
            double destinationX, double destinationY, double destinationZ,
            double distanceSquared
    ) {}
}
