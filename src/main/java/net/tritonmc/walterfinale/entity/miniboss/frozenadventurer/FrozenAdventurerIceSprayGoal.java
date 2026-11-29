package net.tritonmc.walterfinale.entity.miniboss.frozenadventurer;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;
import net.tritonmc.walterfinale.damagetypes.WFDamageTypes;

import java.util.EnumSet;

public class FrozenAdventurerIceSprayGoal extends Goal {

    private static final int WINDUP_TICKS = 10;
    private static final int RECOVERY_TICKS = 10;

    private static Vec3[] perpendicularBasis(Vec3 forward)
    {
        Vec3 helper = Math.abs(forward.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = forward.cross(helper).normalize();
        Vec3 v = forward.cross(u).normalize();
        return new Vec3[] {u, v};
    }

    private final FrozenAdventurer mob;
    private final double range;
    private final double halfAngleRad;
    private final double cosHalfAngle;
    private final float damage;
    private final int cooldownTicks;
    private final int freezeTicks;

    private int ticks;

    public FrozenAdventurerIceSprayGoal(FrozenAdventurer mob, double range, double coneHalfAngleDegrees, float damage, int cooldownTicks, int freezeTicks)
    {
        this.mob = mob;
        this.range = range;
        this.halfAngleRad = Math.toRadians(coneHalfAngleDegrees);
        this.cosHalfAngle = Math.cos(this.halfAngleRad);
        this.damage = damage;
        this.cooldownTicks = cooldownTicks;
        this.freezeTicks = freezeTicks;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse()
    {
        if (this.mob.getIceSprayCooldown() > 0)
        {
            return false;
        }
        LivingEntity target = this.mob.getTarget();
        if (target == null)
        {
            return false;
        }
        return target.isAlive() && this.mob.distanceToSqr(target) <= (this.range * 0.8) * (this.range * 0.8) && this.mob.getSensing().hasLineOfSight(target);
    }

    @Override
    public boolean canContinueToUse()
    {
        return this.ticks < WINDUP_TICKS + RECOVERY_TICKS && this.mob.getTarget() != null;
    }

    @Override
    public boolean isInterruptable()
    {
        return false;
    }

    @Override
    public void start()
    {
        this.ticks = 0;
//        this.mob.getNavigation().stop();
        this.mob.setItemSlot(EquipmentSlot.MAINHAND, FrozenAdventurer.createIceSpray());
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

//        this.mob.getNavigation().stop();
        if (this.ticks < WINDUP_TICKS)
        {
            this.mob.getLookControl().setLookAt(target, 30.0f, 30.0f);
        }

        if (this.ticks == WINDUP_TICKS && this.mob.level() instanceof ServerLevel level)
        {
            this.cast(level, target);
        }
        this.ticks++;
    }

    private void cast(ServerLevel level, LivingEntity target)
    {
        Vec3 origin = this.mob.getEyePosition();
        Vec3 forward = target.getBoundingBox().getCenter().subtract(origin).normalize();

        this.mob.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
        this.mob.playSound(SoundEvents.ENDER_DRAGON_GROWL);
        this.spawnCone(level, origin, forward);
        this.hitPlayersInCone(level, origin, forward);

        this.mob.setIceSprayCooldown(this.cooldownTicks);
    }

    private void spawnCone(ServerLevel level, Vec3 origin, Vec3 forward)
    {
        RandomSource randomSource = this.mob.getRandom();
        Vec3[] basis = perpendicularBasis(forward);
        DustParticleOptions whiteDust = new DustParticleOptions(0xFFFFFF, 1.2f);

        for (int i = 0; i < 120; i++)
        {
            Vec3 dir = this.randomDirectionInCone(forward, basis, randomSource);
            double dist = 0.5 + randomSource.nextDouble() * this.range;
            Vec3 p = origin.add(dir.scale(dist));
            level.sendParticles(whiteDust, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }

        for (int i = 0; i < 60; i++)
        {
            Vec3 dir = this.randomDirectionInCone(forward, basis, randomSource);
            double speed = 0.4 + randomSource.nextDouble() * 0.4f;
            level.sendParticles(ParticleTypes.SNOWFLAKE, origin.x, origin.y, origin.z, 0, dir.x, dir.y, dir.z, speed);
        }
    }

    private Vec3 randomDirectionInCone(Vec3 forward, Vec3[] basis, RandomSource source)
    {
        double theta = this.halfAngleRad * Math.sqrt(source.nextDouble());
        double phi = source.nextDouble() * Mth.TWO_PI;
        Vec3 side = basis[0].scale(Math.cos(phi)).add(basis[1].scale(Math.sin(phi)));
        return forward.scale(Math.cos(theta)).add(side.scale(Math.sin(theta)));
    }

    private void hitPlayersInCone(ServerLevel level, Vec3 origin, Vec3 forward)
    {
        double rangeSqr = this.range * this.range;
        var candidates = level.getEntitiesOfClass(Player.class, this.mob.getBoundingBox().inflate(this.range), EntitySelector.NO_CREATIVE_OR_SPECTATOR);

        for (Player player : candidates)
        {
            Vec3 toPlayer = player.getBoundingBox().getCenter().subtract(origin);
            if (toPlayer.lengthSqr() > rangeSqr)
            {
                continue;
            }
            if (toPlayer.normalize().dot(forward) < this.cosHalfAngle)
            {
                continue;
            }
            if (!this.mob.hasLineOfSight(player))
            {
                continue;
            }

            player.hurtServer(level, WFDamageTypes.getDamageSource(WFDamageTypes.ICE_SPRAY_MAGIC, level, this.mob), this.damage);

            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, this.freezeTicks / 2, 100), this.mob);
            player.setTicksFrozen(Math.max(player.getTicksFrozen(), player.getTicksRequiredToFreeze() + this.freezeTicks));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_HURT_FREEZE, this.mob.getSoundSource(), 1.0f, 1.0f);
        }
    }

}
