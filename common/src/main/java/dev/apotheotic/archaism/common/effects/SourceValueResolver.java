package dev.apotheotic.archaism.common.effects;

/**
 * Resolves a Bedrock condition path against a current player/world snapshot.
 * Implementations must return null for unavailable optional values and must
 * never execute the supplied path as JavaScript or another scripting language.
 */
@FunctionalInterface
public interface SourceValueResolver {
    Object resolve(String sourcePath);
}
