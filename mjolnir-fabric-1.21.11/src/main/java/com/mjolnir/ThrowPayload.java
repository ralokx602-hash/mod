package com.mjolnir;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ThrowPayload() implements CustomPacketPayload {
    public static final Type<ThrowPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("mjolnir", "throw"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ThrowPayload> CODEC =
            StreamCodec.unit(new ThrowPayload());

    @Override
    public Type<ThrowPayload> type() {
        return TYPE;
    }
}
