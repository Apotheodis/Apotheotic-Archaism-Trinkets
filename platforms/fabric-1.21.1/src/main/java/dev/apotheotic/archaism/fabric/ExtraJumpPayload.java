package dev.apotheotic.archaism.fabric;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Empty client-to-server request for an airborne extra jump. */
public record ExtraJumpPayload() implements CustomPayload {
    public static final Id<ExtraJumpPayload> ID =
            new Id<>(Identifier.of("archaism_trinkets", "extra_jump"));
    public static final PacketCodec<RegistryByteBuf, ExtraJumpPayload> CODEC =
            PacketCodec.unit(new ExtraJumpPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
