package com.example.mcarecruits;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** Server to client: the MCA look of one recruit. */
public record LookPayload(UUID recruit, CompoundTag look) implements CustomPacketPayload {
    public static final Type<LookPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(McaRecruits.MOD_ID, "look"));

    public static final StreamCodec<ByteBuf, LookPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, LookPayload::recruit,
            ByteBufCodecs.COMPOUND_TAG, LookPayload::look,
            LookPayload::new);

    @Override
    public Type<LookPayload> type() {
        return TYPE;
    }
}
