package com.gammastudio.nineheavenspagoda.network;

import com.gammastudio.nineheavenspagoda.NineHeavensPagodaMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Uuids;

import java.util.UUID;

public final class ModPayloads {
    private ModPayloads() {}

    // ---------------- C2S ----------------
    public record ActivateUltimatePayload() implements CustomPayload {
        public static final Id<ActivateUltimatePayload> ID = new Id<>(NineHeavensPagodaMod.id("activate_ultimate"));
        public static final PacketCodec<RegistryByteBuf, ActivateUltimatePayload> CODEC =
            PacketCodec.unit(new ActivateUltimatePayload());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record DivineSuppressionPayload() implements CustomPayload {
        public static final Id<DivineSuppressionPayload> ID = new Id<>(NineHeavensPagodaMod.id("divine_suppression"));
        public static final PacketCodec<RegistryByteBuf, DivineSuppressionPayload> CODEC =
            PacketCodec.unit(new DivineSuppressionPayload());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record HeavenlyBarrierPayload() implements CustomPayload {
        public static final Id<HeavenlyBarrierPayload> ID = new Id<>(NineHeavensPagodaMod.id("heavenly_barrier"));
        public static final PacketCodec<RegistryByteBuf, HeavenlyBarrierPayload> CODEC =
            PacketCodec.unit(new HeavenlyBarrierPayload());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record CaptureOrGuiPayload(int targetEntityId) implements CustomPayload {
        public static final Id<CaptureOrGuiPayload> ID = new Id<>(NineHeavensPagodaMod.id("capture_or_gui"));
        public static final PacketCodec<RegistryByteBuf, CaptureOrGuiPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, CaptureOrGuiPayload::targetEntityId, CaptureOrGuiPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record ReleaseCapturedMobPayload(int slotIndex, boolean releaseAll) implements CustomPayload {
        public static final Id<ReleaseCapturedMobPayload> ID = new Id<>(NineHeavensPagodaMod.id("release_captured"));
        public static final PacketCodec<RegistryByteBuf, ReleaseCapturedMobPayload> CODEC =
            PacketCodec.tuple(
                PacketCodecs.VAR_INT, ReleaseCapturedMobPayload::slotIndex,
                PacketCodecs.BOOL, ReleaseCapturedMobPayload::releaseAll,
                ReleaseCapturedMobPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SkipCinematicPayload() implements CustomPayload {
        public static final Id<SkipCinematicPayload> ID = new Id<>(NineHeavensPagodaMod.id("skip_cinematic"));
        public static final PacketCodec<RegistryByteBuf, SkipCinematicPayload> CODEC =
            PacketCodec.unit(new SkipCinematicPayload());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    // ---------------- S2C ----------------
    public record SyncUltimateStatePayload(
        UUID casterUuid,
        String dimensionId,
        double x, double y, double z,
        float casterYaw,
        int elapsedTicks,
        long randomSeed,
        int stateCode, // 0=START, 1=SYNC/LATE_JOIN, 2=COMPLETE, 3=CANCEL, 4=SKIP
        boolean previewMode
    ) implements CustomPayload {
        public static final Id<SyncUltimateStatePayload> ID = new Id<>(NineHeavensPagodaMod.id("sync_ultimate"));
        public static final PacketCodec<RegistryByteBuf, SyncUltimateStatePayload> CODEC =
            new PacketCodec<>() {
                @Override
                public SyncUltimateStatePayload decode(RegistryByteBuf buf) {
                    return new SyncUltimateStatePayload(
                        Uuids.PACKET_CODEC.decode(buf),
                        buf.readString(),
                        buf.readDouble(), buf.readDouble(), buf.readDouble(),
                        buf.readFloat(),
                        buf.readVarInt(),
                        buf.readLong(),
                        buf.readVarInt(),
                        buf.readBoolean()
                    );
                }

                @Override
                public void encode(RegistryByteBuf buf, SyncUltimateStatePayload val) {
                    Uuids.PACKET_CODEC.encode(buf, val.casterUuid());
                    buf.writeString(val.dimensionId());
                    buf.writeDouble(val.x());
                    buf.writeDouble(val.y());
                    buf.writeDouble(val.z());
                    buf.writeFloat(val.casterYaw());
                    buf.writeVarInt(val.elapsedTicks());
                    buf.writeLong(val.randomSeed());
                    buf.writeVarInt(val.stateCode());
                    buf.writeBoolean(val.previewMode());
                }
            };
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SuppressionEffectPayload(
        double startX, double startY, double startZ,
        double targetX, double targetY, double targetZ,
        int durationTicks
    ) implements CustomPayload {
        public static final Id<SuppressionEffectPayload> ID = new Id<>(NineHeavensPagodaMod.id("suppression_fx"));
        public static final PacketCodec<RegistryByteBuf, SuppressionEffectPayload> CODEC =
            new PacketCodec<>() {
                @Override
                public SuppressionEffectPayload decode(RegistryByteBuf buf) {
                    return new SuppressionEffectPayload(
                        buf.readDouble(), buf.readDouble(), buf.readDouble(),
                        buf.readDouble(), buf.readDouble(), buf.readDouble(),
                        buf.readVarInt()
                    );
                }
                @Override
                public void encode(RegistryByteBuf buf, SuppressionEffectPayload val) {
                    buf.writeDouble(val.startX()); buf.writeDouble(val.startY()); buf.writeDouble(val.startZ());
                    buf.writeDouble(val.targetX()); buf.writeDouble(val.targetY()); buf.writeDouble(val.targetZ());
                    buf.writeVarInt(val.durationTicks());
                }
            };
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record BarrierEffectPayload(
        UUID ownerUuid,
        double x, double y, double z,
        float radius,
        int durationTicks
    ) implements CustomPayload {
        public static final Id<BarrierEffectPayload> ID = new Id<>(NineHeavensPagodaMod.id("barrier_fx"));
        public static final PacketCodec<RegistryByteBuf, BarrierEffectPayload> CODEC =
            PacketCodec.tuple(
                Uuids.PACKET_CODEC, BarrierEffectPayload::ownerUuid,
                PacketCodecs.DOUBLE, BarrierEffectPayload::x,
                PacketCodecs.DOUBLE, BarrierEffectPayload::y,
                PacketCodecs.DOUBLE, BarrierEffectPayload::z,
                PacketCodecs.FLOAT, BarrierEffectPayload::radius,
                PacketCodecs.VAR_INT, BarrierEffectPayload::durationTicks,
                BarrierEffectPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record OpenCaptureGuiPayload(NbtCompound capturedListNbt) implements CustomPayload {
        public static final Id<OpenCaptureGuiPayload> ID = new Id<>(NineHeavensPagodaMod.id("open_capture_gui"));
        public static final PacketCodec<RegistryByteBuf, OpenCaptureGuiPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.NBT_COMPOUND, OpenCaptureGuiPayload::capturedListNbt, OpenCaptureGuiPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SyncEnergyPayload(int energy) implements CustomPayload {
        public static final Id<SyncEnergyPayload> ID = new Id<>(NineHeavensPagodaMod.id("sync_energy"));
        public static final PacketCodec<RegistryByteBuf, SyncEnergyPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, SyncEnergyPayload::energy, SyncEnergyPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static void registerPayloadTypes() {
        PayloadTypeRegistry.playC2S().register(ActivateUltimatePayload.ID, ActivateUltimatePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(DivineSuppressionPayload.ID, DivineSuppressionPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(HeavenlyBarrierPayload.ID, HeavenlyBarrierPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(CaptureOrGuiPayload.ID, CaptureOrGuiPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ReleaseCapturedMobPayload.ID, ReleaseCapturedMobPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SkipCinematicPayload.ID, SkipCinematicPayload.CODEC);

        PayloadTypeRegistry.playS2C().register(SyncUltimateStatePayload.ID, SyncUltimateStatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SuppressionEffectPayload.ID, SuppressionEffectPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BarrierEffectPayload.ID, BarrierEffectPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenCaptureGuiPayload.ID, OpenCaptureGuiPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncEnergyPayload.ID, SyncEnergyPayload.CODEC);
    }
}
