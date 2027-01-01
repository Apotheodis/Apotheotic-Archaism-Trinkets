package dev.apotheotic.archaism.neoforge;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Empty client-to-server request; all movement values are derived server-side. */
public record NeoForgeExtraJumpPayload() implements CustomPacketPayload {
    public static final Type<NeoForgeExtraJumpPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("archaism_trinkets", "extra_jump"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NeoForgeExtraJumpPayload> STREAM_CODEC =
            StreamCodec.unit(new NeoForgeExtraJumpPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
