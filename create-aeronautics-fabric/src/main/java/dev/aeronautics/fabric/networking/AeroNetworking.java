package dev.aeronautics.fabric.networking;

import dev.aeronautics.fabric.CreateAeronauticsFabric;
import dev.aeronautics.fabric.controls.VehicleControlInput;
import dev.aeronautics.fabric.entities.ContraptionEntity;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;

/**
 * Fabric Networking API payloads for client-to-server vehicle control synchronization.
 */
public final class AeroNetworking {
    public record VehicleControlPayload(
            int entityId,
            float throttle,
            float pitch,
            float yaw,
            float roll,
            float burner,
            boolean brakeOrVent
    ) implements CustomPacketPayload {
        public static final Type<VehicleControlPayload> TYPE =
                new Type<>(CreateAeronauticsFabric.id("vehicle_control"));

        public static final StreamCodec<RegistryFriendlyByteBuf, VehicleControlPayload> STREAM_CODEC =
                StreamCodec.of(
                        (buf, payload) -> {
                            buf.writeVarInt(payload.entityId);
                            buf.writeFloat(payload.throttle);
                            buf.writeFloat(payload.pitch);
                            buf.writeFloat(payload.yaw);
                            buf.writeFloat(payload.roll);
                            buf.writeFloat(payload.burner);
                            buf.writeBoolean(payload.brakeOrVent);
                        },
                        buf -> new VehicleControlPayload(
                                buf.readVarInt(),
                                buf.readFloat(),
                                buf.readFloat(),
                                buf.readFloat(),
                                buf.readFloat(),
                                buf.readFloat(),
                                buf.readBoolean()
                        )
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private AeroNetworking() {}

    public static void registerCommon() {
        PayloadTypeRegistry.serverboundPlay().register(VehicleControlPayload.TYPE, VehicleControlPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(VehicleControlPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                Entity vehicle = context.player().getVehicle();
                if (vehicle instanceof ContraptionEntity contraption && contraption.getId() == payload.entityId()) {
                    contraption.applyPilotInput(new VehicleControlInput(
                            payload.throttle(),
                            payload.pitch(),
                            payload.yaw(),
                            payload.roll(),
                            payload.burner(),
                            payload.brakeOrVent()
                    ));
                }
            });
        });
    }
}
