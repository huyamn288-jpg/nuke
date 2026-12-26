package com.skybomb;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BlastPayload(float strength) implements CustomPacketPayload {
    public static final Type<BlastPayload> TYPE = new Type<>(SkyBomb.id("blast"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BlastPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.FLOAT, BlastPayload::strength, BlastPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
