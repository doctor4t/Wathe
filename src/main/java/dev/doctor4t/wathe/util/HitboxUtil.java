package dev.doctor4t.wathe.util;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Optional;
import java.util.function.Predicate;

public final class HitboxUtil {
    private static final double BODY_LENGTH = 1.8;
    private static final double BODY_WIDTH = 0.6;
    private static final double BODY_HEIGHT = 0.5;
    private static final double BED_TOP_OFFSET = 0.5625;

    private HitboxUtil() {
    }

    public static Box getHitbox(Entity entity) {
        Box normal = entity.getBoundingBox().expand(entity.getTargetingMargin());

        if (!(entity instanceof PlayerEntity player) || !player.isSleeping()) {
            return normal;
        }

        Optional<BlockPos> sleepingPos = player.getSleepingPosition();
        if (sleepingPos.isEmpty()) {
            return normal;
        }

        BlockPos pos = sleepingPos.get();
        World world = player.getWorld();
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) {
            return normal;
        }

        Direction facing = state.get(BedBlock.FACING);

        double shift = state.get(BedBlock.PART) == BedPart.HEAD ? -0.5 : 0.5;
        double centerX = pos.getX() + 0.5 + facing.getOffsetX() * shift;
        double centerZ = pos.getZ() + 0.5 + facing.getOffsetZ() * shift;

        double bedTop = pos.getY() + BED_TOP_OFFSET;

        boolean alongX = facing.getAxis() == Direction.Axis.X;
        double halfX = alongX ? BODY_LENGTH / 2.0 : BODY_WIDTH / 2.0;
        double halfZ = alongX ? BODY_WIDTH / 2.0 : BODY_LENGTH / 2.0;

        return new Box(
                centerX - halfX, bedTop, centerZ - halfZ,
                centerX + halfX, bedTop + BODY_HEIGHT, centerZ + halfZ
        );
    }

    public static EntityHitResult getCollision(Entity shooter, Predicate<Entity> predicate, double range) {
        Vec3d start = shooter.getEyePos();
        Vec3d look = shooter.getRotationVec(1.0F);
        Vec3d end = start.add(look.multiply(range));

        Box search = shooter.getBoundingBox()
                .stretch(look.multiply(range))
                .expand(2.0);

        World world = shooter.getWorld();

        EntityHitResult closest = null;
        double closestDistSq = Double.MAX_VALUE;

        for (Entity candidate : world.getOtherEntities(shooter, search, predicate)) {
            Box box = getHitbox(candidate);

            Vec3d hitPos;
            if (box.contains(start)) {
                hitPos = start;
            } else {
                Optional<Vec3d> hit = box.raycast(start, end);
                if (hit.isEmpty()) {
                    continue;
                }
                hitPos = hit.get();
            }

            double distSq = start.squaredDistanceTo(hitPos);
            if (distSq < closestDistSq) {
                closestDistSq = distSq;
                closest = new EntityHitResult(candidate, hitPos);
            }
        }

        return closest;
    }
}

