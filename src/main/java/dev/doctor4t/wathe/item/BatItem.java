package dev.doctor4t.wathe.item;

import dev.doctor4t.wathe.cca.PlayerPsychoComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.network.BatHitPayload;
import dev.doctor4t.wathe.util.HitboxUtil;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

import java.util.List;

public class BatItem extends Item implements AttackUseItem {
    public BatItem(Settings settings) {
        super(settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
    }

    @Override
    public void triggerAttackUseClient(PlayerEntity player) {
        if (isOnAttackCooldown(player)) {
            return;
        }

        player.resetLastAttackedTicks();
        player.swingHand(Hand.MAIN_HAND);

        swingBat(player);
    }

    @Override
    public void triggerAttackUseServer(ServerPlayerEntity player) {
        if (isOnAttackCooldown(player)) {
            return;
        }

        player.resetLastAttackedTicks();
        player.swingHand(Hand.MAIN_HAND, true);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stackInHand = user.getStackInHand(hand);

        if (user.isCreative()) {
            PlayerPsychoComponent playerPsychoComponent = PlayerPsychoComponent.KEY.get(user);
            if (playerPsychoComponent.getPsychoTicks() > 0) {
                playerPsychoComponent.stopPsycho();
            } else {
                playerPsychoComponent.startPsycho();
            }
            return TypedActionResult.success(stackInHand);
        }

        if (isOnAttackCooldown(user)) {
            return TypedActionResult.fail(stackInHand);
        }

        user.resetLastAttackedTicks();

        if (world.isClient) {
            swingBat(user);
        }

        return TypedActionResult.success(stackInHand, true);
    }

    private static boolean isOnAttackCooldown(PlayerEntity player) {
        return player.getAttackCooldownProgress(0f) < 1f;
    }

    private static void swingBat(PlayerEntity player) {
        HitResult collision = getBatTarget(player);
        if (collision instanceof EntityHitResult entityHitResult) {
            Entity target = entityHitResult.getEntity();
            ClientPlayNetworking.send(new BatHitPayload(target.getId()));
        }
    }

    public static HitResult getBatTarget(PlayerEntity user) {
        return HitboxUtil.getCollision(user, entity -> entity instanceof PlayerEntity player && GameFunctions.isPlayerAliveAndSurvival(player), 4f);
    }
}
