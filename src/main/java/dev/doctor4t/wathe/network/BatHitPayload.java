package dev.doctor4t.wathe.network;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheSounds;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.NotNull;

public record BatHitPayload(int target) implements CustomPayload {
    public static final Id<BatHitPayload> ID = new Id<>(Wathe.id("bathit"));
    public static final PacketCodec<PacketByteBuf, BatHitPayload> CODEC = PacketCodec.tuple(PacketCodecs.INTEGER, BatHitPayload::target, BatHitPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static class Receiver implements ServerPlayNetworking.PlayPayloadHandler<BatHitPayload> {
        @Override
        public void receive(@NotNull BatHitPayload payload, ServerPlayNetworking.@NotNull Context context) {
            ServerPlayerEntity player = context.player();
            if (!(player.getServerWorld().getEntityById(payload.target()) instanceof PlayerEntity target)) return;
            if (target.distanceTo(player) > 5.0) return;
            GameFunctions.killPlayer(target, true, player, GameConstants.DeathReasons.BAT);
            target.playSound(WatheSounds.ITEM_BAT_HIT, 3.0f, 1.0f);
        }
    }
}