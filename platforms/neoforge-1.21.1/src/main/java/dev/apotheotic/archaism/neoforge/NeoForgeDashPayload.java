package dev.apotheotic.archaism.neoforge;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Empty client-to-server request; movement values are never client supplied. */
public record NeoForgeDashPayload() implements CustomPacketPayload {
    public static final Type<NeoForgeDashPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("archaism_trinkets", "dash"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NeoForgeDashPayload> STREAM_CODEC =
            StreamCodec.unit(new NeoForgeDashPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
