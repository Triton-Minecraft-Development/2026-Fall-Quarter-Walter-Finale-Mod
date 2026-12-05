package net.tritonmc.walterfinale.entity.miniboss.frozenadventurer;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

public class FrozenAdventurerBowGoal extends Goal {

    private static final double GRAVITY = 0.05;
    private static final double DRAG = 0.99;

    private final FrozenAdventurer mob;
    private final double minRangeSqr;
    private final double maxRangeSqr;
    private final int bowAnimationTicks; // Interval between bow shots
    private final int cooldownTicks;
    private final double arrowDamage;
    private final float arrowSpeed;
    private final float inaccuracy;

    private int attackTimer;
    private int lostSightTicks;

    @Nullable
    private ItemStack previousMainHand;

    @Nullable
    private Vec3 lastTargetPos;

    private Vec3 targetVelocity = Vec3.ZERO;

    public FrozenAdventurerBowGoal(FrozenAdventurer mob, double minRange, double maxRange, int bowAnimationTicks, int cooldownTicks, double arrowDamage, float arrowSpeed, float inaccuracy)
    {
        this.mob = mob;
        this.minRangeSqr = minRange * minRange;
        this.maxRangeSqr = maxRange * maxRange;
        this.bowAnimationTicks = bowAnimationTicks;
        this.cooldownTicks = cooldownTicks;
        this.arrowDamage = arrowDamage;
        this.arrowSpeed = arrowSpeed;
        this.inaccuracy = inaccuracy;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse()
    {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive())
        {
            return false;
        }
        if (!this.mob.canUseBow())
        {
            return false;
        }
        double distSqr = this.mob.distanceToSqr(target);
        return distSqr >= this.minRangeSqr && distSqr <= this.maxRangeSqr && this.mob.getSensing().hasLineOfSight(target);
    }

    @Override
    public boolean canContinueToUse()
    {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive())
        {
            return false;
        }
        if (this.lostSightTicks > 40 || !this.mob.canUseBow())
        {
            return false;
        }
        double distSqr = this.mob.distanceToSqr(target);
        return distSqr >= this.minRangeSqr && distSqr <= this.maxRangeSqr;
    }

    @Override
    public void start()
    {
        this.mob.getNavigation().stop();
        this.previousMainHand = this.mob.getMainHandItem().copy();
        this.mob.setItemSlot(EquipmentSlot.MAINHAND, FrozenAdventurer.createBow());
        this.mob.setAggressive(true);
        this.attackTimer = 10;
        this.lostSightTicks = 0;
        this.lastTargetPos = null;
        this.targetVelocity = Vec3.ZERO;
        this.mob.setBowActive(true);
    }

    @Override
    public void stop()
    {
        this.mob.stopUsingItem();
        this.mob.setAggressive(false);
        if (this.previousMainHand != null)
        {
            this.mob.setItemSlot(EquipmentSlot.MAINHAND, this.previousMainHand);
            this.previousMainHand = null;
        }
        this.mob.setBowActive(false);
    }

    @Override
    public boolean requiresUpdateEveryTick()
    {
        return true;
    }

    @Override
    public void tick()
    {
        LivingEntity target = this.mob.getTarget();
        if (target == null)
        {
            return;
        }
        this.trackTargetVelocity(target);
        this.mob.getNavigation().stop();
        this.mob.getLookControl().setLookAt(target, 30.0f, 30.0f);

        boolean canSee = this.mob.getSensing().hasLineOfSight(target);
        this.lostSightTicks = canSee ? 0 : this.lostSightTicks + 1;

        if (this.mob.isUsingItem())
        {
            if (!canSee)
            {
                this.mob.stopUsingItem();
                return;
            }
            int ticksUsed = this.mob.getTicksUsingItem();
            if (ticksUsed >= this.bowAnimationTicks)
            {
                this.mob.stopUsingItem();
                this.shoot(target);
                this.attackTimer = this.cooldownTicks;
            }
        } else if (this.attackTimer-- <= 0 && canSee)
        {
            this.mob.startUsingItem(InteractionHand.MAIN_HAND);
        }
    }

    private void trackTargetVelocity(LivingEntity target)
    {
        Vec3 now = target.position();
        if (this.lastTargetPos != null)
        {
            Vec3 measured = now.subtract(this.lastTargetPos);
            this.targetVelocity = this.targetVelocity.scale(0.6).add(measured.scale(0.4));
        }
        this.lastTargetPos = now;
    }

    private void shoot(LivingEntity target) {
        ItemStack bow = this.mob.getMainHandItem();
        Arrow arrow = new Arrow(this.mob.level(), this.mob, new ItemStack(Items.ARROW), bow);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        // Arrow damage = base damage x speed, so divide here to get the configured damage on hit.
        arrow.setBaseDamage(this.arrowDamage / this.arrowSpeed);

        Vec3 origin = arrow.position();
        Vec3 aimPoint = target.position().add(0, target.getBbHeight() * 0.5, 0);
        Vec3 direction = aimPoint.subtract(origin).normalize();

        // Lead the target: guess flight time, predict where it'll be, re-solve. Three passes converge.
        int flightTicks = 0;
        for (int i = 0; i < 3; i++) {
            Vec3 predicted = aimPoint.add(this.targetVelocity.x * flightTicks, 0, this.targetVelocity.z * flightTicks);
            double dx = predicted.x - origin.x;
            double dz = predicted.z - origin.z;
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            if (horizontal < 1.0E-4) break; // directly above/below: just aim straight at it

            Trajectory solution = this.solvePitch(horizontal, predicted.y - origin.y);
            flightTicks = solution.ticks();
            double cos = Math.cos(solution.pitch());
            direction = new Vec3(dx / horizontal * cos, Math.sin(solution.pitch()), dz / horizontal * cos);
        }

        arrow.shoot(direction.x, direction.y, direction.z, this.arrowSpeed, this.inaccuracy);
        this.mob.playSound(SoundEvents.ARROW_SHOOT, 1.0F,
                1.0F / (this.mob.getRandom().nextFloat() * 0.4F + 0.8F));
        this.mob.level().addFreshEntity(arrow);
        this.mob.decrementBowShot();
    }

    private record Trajectory(double pitch, int ticks) {}

    private record SimResult(boolean reached, double heightAtTarget, int ticks) {}

    /**
     * Binary-searches the lowest launch angle whose simulated arc passes through
     * (horizontal, dy). Below the max-range angle, a higher pitch always means a higher arc,
     * so the search is well-behaved. Falls back to the max-range angle if the target is out of reach.
     */
    private Trajectory solvePitch(double horizontal, double dy) {
        double lo = Math.toRadians(-80);
        double hi = Math.toRadians(40);
        for (int i = 0; i < 24; i++) {
            double mid = (lo + hi) * 0.5;
            SimResult r = this.simulate(mid, horizontal);
            if (r.reached() && r.heightAtTarget() >= dy) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        SimResult r = this.simulate(hi, horizontal);
        return new Trajectory(hi, r.reached() ? r.ticks() : 40);
    }

    /** Steps the arrow the same way AbstractArrow does: move, then drag, then gravity. */
    private SimResult simulate(double pitch, double horizontal) {
        double vh = this.arrowSpeed * Math.cos(pitch);
        double vy = this.arrowSpeed * Math.sin(pitch);
        double x = 0;
        double y = 0;
        for (int tick = 1; tick <= 120; tick++) {
            x += vh;
            y += vy;
            if (x >= horizontal) {
                double frac = (horizontal - (x - vh)) / vh; // interpolate inside this tick
                return new SimResult(true, y - vy * (1.0 - frac), tick);
            }
            vh *= DRAG;
            vy = vy * DRAG - GRAVITY;
            if (y < -64) break; // fell far below; it'll never get there
        }
        return new SimResult(false, Double.NEGATIVE_INFINITY, 120);
    }
}
