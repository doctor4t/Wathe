package dev.doctor4t.wathe.network;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.index.WatheCosmetics;
import dev.doctor4t.wathe.util.WeaponSkinsSupporterData;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public record WeaponSkinSyncS2CPayload(String playerUUID, String serialized) implements CustomPayload {
    public static final Id<WeaponSkinSyncS2CPayload> ID = new Id<>(Wathe.id("weapon_skin_sync_s2c"));
    public static final PacketCodec<PacketByteBuf, WeaponSkinSyncS2CPayload> CODEC = PacketCodec.tuple(PacketCodecs.STRING, WeaponSkinSyncS2CPayload::playerUUID, PacketCodecs.STRING, WeaponSkinSyncS2CPayload::serialized, WeaponSkinSyncS2CPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static class Receiver implements ClientPlayNetworking.PlayPayloadHandler<WeaponSkinSyncS2CPayload> {
        @Override
        public void receive(@NotNull WeaponSkinSyncS2CPayload payload, ClientPlayNetworking.@NotNull Context context) {
            MinecraftClient client = MinecraftClient.getInstance();
            client.execute(() -> {
                if (client.world == null || client.player == null) return;
                PlayerEntity player = client.world.getPlayerByUuid(UUID.fromString(payload.playerUUID));
                if (player == null || player.getUuid() == client.player.getUuid()) {
                    return;
                }

                WatheCosmetics.WEAPON_SKINS_CACHE.put(player.getUuid(), new WeaponSkinsSupporterData(payload.serialized));
            });
        }
    }
}
