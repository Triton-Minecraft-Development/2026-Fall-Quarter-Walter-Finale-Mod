package net.tritonmc.walterfinale.entity.enemy.iceologer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.tritonmc.walterfinale.damagetypes.WFDamageTypes;
import net.tritonmc.walterfinale.entity.spell.IceSpikeAttack;
import net.tritonmc.walterfinale.entity.spell.IceSpikeManager;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

/**
 * Ice-themed take on the Evoker's fang attack. After a short windup, the caster summons a line of ice spikes
 * toward its target, or two rings of spikes around itself if the target is close.
 * <p>
 *     This goal only decides where spikes go. The spikes themselves (block displays, hit detection and cleanup)
 *     are handed off to {@link IceSpikeManager}, so they finish and are discarded even if the caster
 *     dies or is removed mid-attack.
 * </p>
 */
public class IceologerIceSpikeGoal extends Goal {

    private static final int CAST_TIME = 30;
    private static final int LINE_SPIKES = 16;
    private static final double LINE_SPACING = 1.25;
    private static final double CLOSE_RANGE_SQR = 9.0;

    private final Iceologer iceologer;
    private final double maxRangeSqr;
    private final float damage;
    private final int cooldownTicks;

    private int castTicksRemaining;
    private int nextCastTick;

    /**
     * @param maxRange Max distance to the target for the spell to be cast
     * @param damage Damage dealt by each spike hit
     * @param cooldownTicks Ticks between casts, counted from the end of the windup
     */
    public IceologerIceSpikeGoal(Iceologer iceologer, double maxRange, float damage, int cooldownTicks)
    {
        this.iceologer = iceologer;
        this.maxRangeSqr = maxRange * maxRange;
        this.damage = damage;
        this.cooldownTicks = cooldownTicks;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse()
    {
        if (this.iceologer.tickCount < this.nextCastTick)
        {
            return false;
        }
        LivingEntity target = this.iceologer.getTarget();
        if (target == null)
        {
            return false;
        }
        if (!IceSpikeManager.canAffect(target, this.iceologer))
        {
            return false;
        }
        return this.iceologer.distanceToSqr(target) <= this.maxRangeSqr && this.iceologer.getSensing().hasLineOfSight(target);
    }

    @Override
    public boolean canContinueToUse()
    {
        LivingEntity target = this.iceologer.getTarget();
        if (target == null)
        {
            return false;
        }
        return this.castTicksRemaining > 0 && IceSpikeManager.canAffect(target, this.iceologer);
    }

    @Override
    public boolean requiresUpdateEveryTick()
    {
        return true;
    }

    @Override
    public void start()
    {
        this.castTicksRemaining = CAST_TIME;
        this.nextCastTick = this.iceologer.tickCount + CAST_TIME + this.cooldownTicks;
        this.iceologer.getNavigation().stop();
        this.iceologer.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.0f, 0.8f);
    }

    @Override
    public void stop()
    {
        this.castTicksRemaining = 0;
    }

    @Override
    public void tick()
    {
        LivingEntity target = this.iceologer.getTarget();
        if (target == null)
        {
            return;
        }
        this.iceologer.getLookControl().setLookAt(target, 30.0f, 30.0f);

        if (!(this.iceologer.level() instanceof ServerLevel level))
        {
            return;
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, this.iceologer.getX(), this.iceologer.getY() + 1.2, this.iceologer.getZ(), 3, 0.4, 0.6, 0.4, 0.02);

        if (--this.castTicksRemaining == 0)
        {
            this.cast(level, target);
        }
    }

    private void cast(ServerLevel level, LivingEntity target)
    {
        double minY = Math.min(target.getY(), this.iceologer.getY());
        double maxY = Math.max(target.getY(), this.iceologer.getY()) + 1.0;
        float angle = (float) Mth.atan2(target.getZ() - this.iceologer.getZ(), target.getX() - this.iceologer.getX());
        List<IceSpikeAttack.Placement> placements = new ArrayList<>();

        if (this.iceologer.distanceToSqr(target) < CLOSE_RANGE_SQR)
        {
            for (int i = 0; i < 5; i++)
            {
                float a = angle + i * Mth.PI * 0.4f;
                this.addPlacement(level, placements, this.iceologer.getX() + Mth.cos(a) * 1.5, this.iceologer.getZ() + Mth.sin(a) * 1.5, minY, maxY, 0);
            }
            for (int i = 0; i < 8; i++)
            {
                float a = angle + i * Mth.PI * 2.0f / 8.0f + 1.2566371f;
                this.addPlacement(level, placements, this.iceologer.getX() + Mth.cos(a) * 2.5, this.iceologer.getZ() + Mth.sin(a) * 2.5, minY, maxY, 3);
            }
        } else
        {
            for (int i = 0; i < LINE_SPIKES; i++)
            {
                double reach = LINE_SPACING * (i + 1);
                this.addPlacement(level, placements, this.iceologer.getX() + Mth.cos(angle) * reach, this.iceologer.getZ() + Mth.sin(angle) * reach, minY, maxY, i);
            }
        }

        this.iceologer.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
        this.iceologer.playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0f, 0.8f);
        if (!placements.isEmpty())
        {
            IceSpikeManager.start(new IceSpikeAttack(level, this.iceologer, placements, WFDamageTypes.FROZEN_AURA_MAGIC, this.damage));
        }
    }

    private void addPlacement(ServerLevel level, List<IceSpikeAttack.Placement> placements, double x, double z, double minY, double maxY, int delay)
    {
        this.findGround(level, x, z, minY, maxY).ifPresent(y -> placements.add(new IceSpikeAttack.Placement(new Vec3(x, y, z), delay)));
    }

    /**
     * Same ground search the Evoker uses for its fangs: scan down from maxY for a block with a sturdy top face.
     */
    private Optional<Double> findGround(ServerLevel level, double x, double z, double minY, double maxY)
    {
        BlockPos pos = BlockPos.containing(x, maxY, z);
        int bottom = Mth.floor(minY) - 1;
        do
        {
            BlockPos below = pos.below();
            if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP))
            {
                double topOffset = 0.0;
                if (!level.isEmptyBlock(pos))
                {
                    BlockState state = level.getBlockState(pos);
                    VoxelShape shape = state.getCollisionShape(level, pos);
                    if (!shape.isEmpty())
                    {
                        topOffset = shape.max(Direction.Axis.Y);
                    }
                }
                return Optional.of(pos.getY() + topOffset);
            }
            pos = pos.below();
        } while (pos.getY() >= bottom);
        return Optional.empty();
    }
}
