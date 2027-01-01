package dev.apotheotic.archaism.fabric;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Empty client-to-server request; all movement parameters are derived server-side. */
public record DashPayload() implements CustomPayload {
    public static final Id<DashPayload> ID = new Id<>(Identifier.of("archaism_trinkets", "dash"));
    public static final PacketCodec<RegistryByteBuf, DashPayload> CODEC = PacketCodec.unit(new DashPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
