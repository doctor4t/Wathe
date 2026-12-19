package dev.doctor4t.wathe.network;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.NotNull;

public record WeaponSkinSyncC2SPayload(String serialized) implements CustomPayload {
    public static final Id<WeaponSkinSyncC2SPayload> ID = new Id<>(Wathe.id("weapon_skin_sync_c2s"));
    public static final PacketCodec<PacketByteBuf, WeaponSkinSyncC2SPayload> CODEC = PacketCodec.tuple(PacketCodecs.STRING, WeaponSkinSyncC2SPayload::serialized, WeaponSkinSyncC2SPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static class Receiver implements ServerPlayNetworking.PlayPayloadHandler<WeaponSkinSyncC2SPayload> {
        @Override
        public void receive(@NotNull WeaponSkinSyncC2SPayload payload, ServerPlayNetworking.@NotNull Context context) {
            PlayerEntity player = context.player();

            GameWorldComponent.KEY.get(player.getWorld()).setWeaponSkinData(player.getUuid(), payload.serialized);

            MinecraftServer server = context.server();
            PlayerManager playerManager = server.getPlayerManager();

            for (PlayerEntity otherPlayer : player.getWorld().getPlayers()) {
                if (player == otherPlayer) continue;

                ServerPlayerEntity serverPlayer = playerManager.getPlayer(otherPlayer.getUuid());
                if (serverPlayer == null) continue;

                ServerPlayNetworking.send(serverPlayer, new WeaponSkinSyncS2CPayload(player.getUuid().toString(), payload.serialized));
            }
        }
    }
}
