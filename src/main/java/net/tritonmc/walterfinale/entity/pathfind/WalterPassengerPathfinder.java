package net.tritonmc.walterfinale.entity.pathfind;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class WalterPassengerPathfinder extends Goal {

    private final Mob mob;

    @Nullable
    private Mob vehicle;
    private final double speedModifier;
    private final double targetDistanceThreshold;

    private Path path;
    private int ticksUntilNextPathRecalculation;

    public WalterPassengerPathfinder(Mob mob, double speedModifier, double targetDistanceThreshold)
    {
        this.mob = mob;
        this.speedModifier = speedModifier;
        this.targetDistanceThreshold = targetDistanceThreshold;
    }

    @Override
    public boolean canUse()
    {
        Level level = this.mob.level();
        if (level.isClientSide() || !(level instanceof ServerLevel))
        {
            return false;
        }
        Entity vehicle = this.mob.getRootVehicle();
        if (vehicle.getUUID() == this.mob.getUUID())
        {
            return false;
        }
        if (!(vehicle instanceof Mob mobVehicle))
        {
            return false;
        }
        this.vehicle = mobVehicle;
        Entity target = this.getTarget();
        if (target == null)
        {
            return false;
        }
        if (this.isInfiniteDistance())
        {
            this.path = mobVehicle.getNavigation().createPath(target.getOnPos(), 0);
            return path != null;
        }
        if (this.mob.distanceTo(target) <= this.targetDistanceThreshold || mobVehicle.distanceTo(target) <= this.targetDistanceThreshold)
        {
            this.path = mobVehicle.getNavigation().createPath(target.getOnPos(), 0);
        }
        return path != null;
    }

    @Override
    public void start()
    {
        if (this.vehicle == null)
        {
            return;
        }
        this.vehicle.getNavigation().moveTo(this.path, this.speedModifier);
        this.ticksUntilNextPathRecalculation = 0;
    }

    @Override
    public void stop()
    {
        if (this.vehicle == null)
        {
            return;
        }
        this.vehicle.getNavigation().stop();
    }

    @Override
    public void tick()
    {
        Level level = this.mob.level();
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel))
        {
            return;
        }
        this.ticksUntilNextPathRecalculation = Math.max(this.ticksUntilNextPathRecalculation - 1, 0);
        Entity target = this.getTarget();
        if (this.ticksUntilNextPathRecalculation <= 0 && target != null)
        {
            this.ticksUntilNextPathRecalculation = 4 + this.mob.getRandom().nextInt(7);
            Vec3 targetPos = target.position();
            double distSqr = this.mob.distanceToSqr(targetPos);
            if (distSqr > 1024)
            {
                this.ticksUntilNextPathRecalculation += 10;
            } else if (distSqr > 256)
            {
                this.ticksUntilNextPathRecalculation += 5;
            }

            if (!this.mob.getNavigation().moveTo(targetPos.x, targetPos.y, targetPos.z, this.speedModifier))
            {
                this.ticksUntilNextPathRecalculation += 15;
            }
            this.ticksUntilNextPathRecalculation = this.adjustedTickDelay(this.ticksUntilNextPathRecalculation);
        }
        this.ticksUntilNextPathRecalculation = Math.max(this.ticksUntilNextPathRecalculation - 1, 0);
    }

    private Entity getTarget()
    {
        Entity target = this.mob.getTarget();
        if (target == null)
        {
            if (this.vehicle == null)
            {
                return null;
            }
            target = this.vehicle.getTarget();
            if (target == null)
            {
                Player player = this.vehicle.level().getNearestPlayer(this.vehicle, this.targetDistanceThreshold);
                if (player == null)
                {
                    return null;
                }
                if (player.isCreative() || player.isSpectator())
                {
                    return null;
                }
                this.vehicle.setTarget(player);
                this.mob.setTarget(player);
                target = player;
            }
            return target;
        }
        return target;
    }

    private boolean isInfiniteDistance()
    {
        return this.targetDistanceThreshold <= -1;
    }
}
