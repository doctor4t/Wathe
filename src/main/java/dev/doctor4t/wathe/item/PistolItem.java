package dev.doctor4t.wathe.item;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.client.particle.HandParticle;
import dev.doctor4t.wathe.client.render.WatheRenderLayers;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheDataComponentTypes;
import dev.doctor4t.wathe.network.GunShootPayload;
import dev.doctor4t.wathe.util.HitboxUtil;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public abstract class PistolItem extends Item implements AttackUseItem {
    /**
     * the registry ID of the revolver item
     */
    public static final Identifier ITEM_ID = Wathe.id("revolver");

    public PistolItem(Settings settings) {
        super(settings);
    }

    @Override
    public void triggerAttackUseClient(PlayerEntity player) {
        ItemStack stackInHand = player.getMainHandStack();
        usePistol(player, stackInHand);
    }

    @Override
    public void triggerAttackUseServer(ServerPlayerEntity player) {
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stackInHand = player.getStackInHand(hand);

        if (!world.isClient) {
            return TypedActionResult.fail(stackInHand);
        }

        usePistol(player, stackInHand);
        return TypedActionResult.fail(stackInHand);
    }

    protected void usePistol(PlayerEntity player, ItemStack itemStack) {
        if (!player.getItemCooldownManager().isCoolingDown(itemStack.getItem())) {
            boolean used = itemStack.getOrDefault(WatheDataComponentTypes.USED, false);

            HitResult collision = getGunTarget(player);
            if (collision instanceof EntityHitResult entityHitResult) {
                Entity target = entityHitResult.getEntity();
                ClientPlayNetworking.send(new GunShootPayload(target.getId()));
            } else {
                ClientPlayNetworking.send(new GunShootPayload(-1));
            }
            if (!used) {
                player.setPitch(player.getPitch() - 4);
                spawnHandParticle(itemStack);
            }
        }
    }

    protected void spawnHandParticle(ItemStack stack) {
        HandParticle handParticle = new HandParticle()
                .setTexture(Wathe.id("textures/particle/gunshot.png"))
                .setPos(0.1f, 0.275f, -0.25f)
                .setMaxAge(3)
                .setSize(0.5f)
                .setVelocity(0f, 0f, 0f)
                .setLight(15, 15)
                .setAlpha(1f, 0.1f)
                .setRenderLayer(WatheRenderLayers::additive);
        WatheClient.handParticleManager.spawn(handParticle);
    }

    public static HitResult getGunTarget(PlayerEntity user) {
        return HitboxUtil.getCollision(user, entity -> entity instanceof PlayerEntity player && GameFunctions.isPlayerAliveAndSurvival(player), 15f);
    }

    @Override
    public boolean canMine(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
        return false;
    }

}