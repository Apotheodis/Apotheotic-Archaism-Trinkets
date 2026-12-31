package dev.apotheotic.archaism.common.state;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Persists source counters in the entity's native scoreboard-tag list.
 * Entity tags are saved as part of the player's NBT by Minecraft, so this avoids
 * introducing a second player-data system on each loader. Only tags with this
 * private prefix are managed here; gameplay/source tags are never modified.
 */
public final class TaggedSourceDynamicPropertyStore implements SourceDynamicPropertyStore {
    private static final String PREFIX = "archaism_dp_";

    private final Supplier<Set<String>> currentTags;
    private final Consumer<String> addTag;
    private final Consumer<String> removeTag;

    public TaggedSourceDynamicPropertyStore(
            Supplier<Set<String>> currentTags,
            Consumer<String> addTag,
            Consumer<String> removeTag
    ) {
        this.currentTags = Objects.requireNonNull(currentTags, "currentTags");
        this.addTag = Objects.requireNonNull(addTag, "addTag");
        this.removeTag = Objects.requireNonNull(removeTag, "removeTag");
    }

    @Override
    public double getNumber(String key, double defaultValue) {
        Double value = getNumberOrNull(key);
        return value == null ? defaultValue : value;
    }

    @Override
    public Double getNumberOrNull(String key) {
        String propertyPrefix = propertyPrefix(key);
        for (String tag : currentTags.get()) {
            if (!tag.startsWith(propertyPrefix)) continue;
            String raw = tag.substring(propertyPrefix.length());
            try {
                double parsed = Double.parseDouble(raw);
                return Double.isFinite(parsed) ? parsed : null;
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    @Override
    public void setNumber(String key, double value) {
        if (!Double.isFinite(value)) {
            remove(key);
            return;
        }
        remove(key);
        addTag.accept(propertyPrefix(key) + Double.toString(value));
    }

    @Override
    public void remove(String key) {
        String propertyPrefix = propertyPrefix(key);
        for (String tag : new HashSet<>(currentTags.get())) {
            if (tag.startsWith(propertyPrefix)) removeTag.accept(tag);
        }
    }

    public static boolean isManagedTag(String tag) {
        return tag != null && tag.startsWith(PREFIX);
    }

    private static String propertyPrefix(String key) {
        Objects.requireNonNull(key, "key");
        if (key.isBlank()) throw new IllegalArgumentException("Dynamic property key must be non-blank");
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(key.getBytes(StandardCharsets.UTF_8));
        return PREFIX + encoded + "=";
    }
}
