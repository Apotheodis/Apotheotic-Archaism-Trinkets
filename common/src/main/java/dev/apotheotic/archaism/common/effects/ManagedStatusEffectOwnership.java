package dev.apotheotic.archaism.common.effects;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Persistent ownership metadata for status effects granted by equipped accessories.
 *
 * The first claim snapshots any pre-existing effect. When the last granting
 * accessory is removed, the platform adapter removes only the effect instance
 * this mod maintained and restores an unexpired previous instance.
 */
public final class ManagedStatusEffectOwnership {
    public static final String TAG_PREFIX = "archaism_trinkets:managed_effect|";

    private ManagedStatusEffectOwnership() {}

    public static List<Ownership> readAll(Collection<String> entityTags) {
        List<Ownership> values = new ArrayList<>();
        if (entityTags == null) return List.of();
        for (String tag : entityTags) {
            parse(tag).ifPresent(values::add);
        }
        return List.copyOf(values);
    }

    public static Optional<Ownership> find(Collection<String> entityTags, String effectId) {
        if (effectId == null || effectId.isBlank()) return Optional.empty();
        return readAll(entityTags).stream()
                .filter(ownership -> ownership.effectId().equals(effectId))
                .findFirst();
    }

    public static Optional<Ownership> parse(String tag) {
        if (tag == null || !tag.startsWith(TAG_PREFIX)) return Optional.empty();
        String[] fields = tag.substring(TAG_PREFIX.length()).split("\\|", -1);
        if (fields.length != 9 || fields[0].isBlank()) return Optional.empty();
        if (!isBoolean(fields[1]) || !isBoolean(fields[4])
                || !isBoolean(fields[5]) || !isBoolean(fields[6])) return Optional.empty();
        try {
            return Optional.of(new Ownership(
                    fields[0],
                    Boolean.parseBoolean(fields[1]),
                    Integer.parseInt(fields[2]),
                    Integer.parseInt(fields[3]),
                    Boolean.parseBoolean(fields[4]),
                    Boolean.parseBoolean(fields[5]),
                    Boolean.parseBoolean(fields[6]),
                    Long.parseLong(fields[7]),
                    Integer.parseInt(fields[8])
            ));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public static String encode(Ownership ownership) {
        Objects.requireNonNull(ownership, "ownership");
        return TAG_PREFIX + ownership.effectId()
                + "|" + ownership.hadPreviousEffect()
                + "|" + ownership.previousAmplifier()
                + "|" + ownership.previousDuration()
                + "|" + ownership.previousAmbient()
                + "|" + ownership.previousShowParticles()
                + "|" + ownership.previousShowIcon()
                + "|" + ownership.startedAtTick()
                + "|" + ownership.appliedAmplifier();
    }

    /**
     * Returns the previous effect's remaining duration at the current tick.
     * -1 is Minecraft's infinite-duration sentinel; 0 means it expired.
     */
    public static int remainingPreviousDuration(Ownership ownership, long currentTick) {
        if (!ownership.hadPreviousEffect()) return 0;
        if (ownership.previousDuration() < 0) return -1;
        long elapsed = Math.max(0L, currentTick - ownership.startedAtTick());
        long remaining = Math.max(0L, (long) ownership.previousDuration() - elapsed);
        return (int) Math.min(Integer.MAX_VALUE, remaining);
    }

    private static boolean isBoolean(String value) {
        return "true".equals(value) || "false".equals(value);
    }

    public record Ownership(
            String effectId,
            boolean hadPreviousEffect,
            int previousAmplifier,
            int previousDuration,
            boolean previousAmbient,
            boolean previousShowParticles,
            boolean previousShowIcon,
            long startedAtTick,
            int appliedAmplifier
    ) {
        public Ownership {
            Objects.requireNonNull(effectId, "effectId");
            if (effectId.isBlank()) throw new IllegalArgumentException("effectId must be non-blank");
            if (hadPreviousEffect && previousAmplifier < 0) {
                throw new IllegalArgumentException("A previous effect must have a non-negative amplifier");
            }
            if (previousDuration < -1) throw new IllegalArgumentException("Invalid previous effect duration");
            if (startedAtTick < 0) throw new IllegalArgumentException("startedAtTick must be non-negative");
            if (appliedAmplifier < 0) throw new IllegalArgumentException("appliedAmplifier must be non-negative");
        }

        public Ownership withAppliedAmplifier(int amplifier) {
            return new Ownership(effectId, hadPreviousEffect, previousAmplifier, previousDuration,
                    previousAmbient, previousShowParticles, previousShowIcon, startedAtTick, amplifier);
        }
    }
}
