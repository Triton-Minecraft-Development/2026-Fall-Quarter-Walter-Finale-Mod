package net.tritonmc.walterfinale.entity.enemy.iceologer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.tritonmc.walterfinale.WalterFinale;
import net.tritonmc.walterfinale.entity.WFEntities;
import net.tritonmc.walterfinale.entity.enemy.IceWalker;
import net.tritonmc.walterfinale.entity.spell.IceSpikeManager;

import java.util.EnumSet;

/**
 * Ice-themed take on the Evoker's vex summoning spell. After a windup, the Iceologer summons
 * {@link #summonCount} {@linkplain IceWalker Ice Walkers} around itself, which immediately target the
 * Iceologer's current target.
 * <p>
 *     Like the Evoker (which won't summon while too many vexes are nearby), the spell is not cast while
 *     {@link #summonCount} or more Ice Walkers are already within {@link #NEARBY_CHECK_RADIUS} blocks.
 * </p>
 */
public class IceologerSummonGoal extends Goal {

    private static final int CAST_TIME = 30;
    private static final int SUMMON_COUNT = 4;

    private static final double NEARBY_CHECK_RADIUS = 16.0;
    private static final int SPAWN_RADIUS = 3;
    private static final int SPAWN_ATTEMPTS = 10;
    private static final BlockParticleOption ICE_PARTICLE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());

    private final Iceologer iceologer;
    private final double maxRangeSqr; // target must be within this range
    private final int summonCount;
    private final int cooldownTicks;

    private int castTicksRemaining;
    private int nextCastTick;

    /**
     * Summons the default amount ({@value #SUMMON_COUNT}) of Ice Walkers.
     */
    public IceologerSummonGoal(Iceologer iceologer, double maxRangeSqr, int cooldownTicks)
    {
        this(iceologer, maxRangeSqr, SUMMON_COUNT, cooldownTicks);
    }

    /**
     * @param maxRangeSqr <b>Squared</b> max distance to the target for the spell to be cast
     * @param summonCount Number of Ice Walkers summoned per cast
     * @param cooldownTicks Ticks between casts, counted from the end of the windup
     */
    public IceologerSummonGoal(Iceologer iceologer, double maxRangeSqr, int summonCount, int cooldownTicks)
    {
        this.iceologer = iceologer;
        this.maxRangeSqr = maxRangeSqr;
        this.summonCount = summonCount;
        this.cooldownTicks = cooldownTicks;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse()
    {
        if (this.summonCount <= 0 || this.iceologer.tickCount < this.nextCastTick)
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
        if (this.iceologer.distanceToSqr(target) > this.maxRangeSqr || !this.iceologer.getSensing().hasLineOfSight(target))
        {
            return false;
        }
        return this.countNearbyIceWalkers() < this.summonCount;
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
        this.iceologer.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.0f, 0.8f);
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
        level.sendParticles(ParticleTypes.SNOWFLAKE, this.iceologer.getX(), this.iceologer.getY() + 1.2, this.iceologer.getZ(), 4, 0.5, 0.7, 0.5, 0.03);

        if (--this.castTicksRemaining == 0)
        {
            this.cast(level, target);
        }
    }

    private int countNearbyIceWalkers()
    {
        return this.iceologer.level().getEntitiesOfClass(IceWalker.class,
                this.iceologer.getBoundingBox().inflate(NEARBY_CHECK_RADIUS), Entity::isAlive).size();
    }

    private void cast(ServerLevel level, LivingEntity target)
    {
        this.iceologer.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
        this.iceologer.playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0f, 0.8f);

        for (int i = 0; i < this.summonCount; i++)
        {
            this.summonIceWalker(level, target);
        }
    }

    private void summonIceWalker(ServerLevel level, LivingEntity target)
    {
        IceWalker iceWalker = WFEntities.ICE_WALKER.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (iceWalker == null)
        {
            return;
        }
        Vec3 pos = this.findSpawnPosition(level);
        BlockPos blockPos = BlockPos.containing(pos);
        iceWalker.snapTo(pos.x, pos.y, pos.z, this.iceologer.getYRot(), 0.0f);
        iceWalker.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPos), EntitySpawnReason.MOB_SUMMONED, null);

        // Summons share the Iceologer's Walter affiliation
        if (this.iceologer.entityTags().contains(WalterFinale.MOD_ID))
        {
            iceWalker.addTag(WalterFinale.MOD_ID);
        }
        if (this.iceologer.hasEffect(MobEffects.UNLUCK))
        {
            iceWalker.addEffect(new MobEffectInstance(MobEffects.UNLUCK, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        }
        iceWalker.setTarget(target);

        if (level.addFreshEntity(iceWalker))
        {
            level.gameEvent(GameEvent.ENTITY_PLACE, blockPos, GameEvent.Context.of(this.iceologer));
            level.sendParticles(ICE_PARTICLE, pos.x, pos.y + 0.5, pos.z, 20, 0.3, 0.5, 0.3, 0.15);
            level.sendParticles(ParticleTypes.SNOWFLAKE, pos.x, pos.y + 1.0, pos.z, 12, 0.3, 0.6, 0.3, 0.05);
            level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.8f, 0.8f);
        }
    }

    /**
     * Picks a random open spot on solid ground near the Iceologer that an Ice Walker fits in,
     * falling back to the Iceologer's own position if none is found.
     */
    private Vec3 findSpawnPosition(ServerLevel level)
    {
        RandomSource random = this.iceologer.getRandom();
        BlockPos origin = this.iceologer.blockPosition();

        for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++)
        {
            int dx = random.nextIntBetweenInclusive(-SPAWN_RADIUS, SPAWN_RADIUS);
            int dz = random.nextIntBetweenInclusive(-SPAWN_RADIUS, SPAWN_RADIUS);
            if (dx == 0 && dz == 0)
            {
                continue;
            }
            // Scan from slightly above the Iceologer downward for a standable block
            for (int dy = 2; dy >= -3; dy--)
            {
                BlockPos pos = origin.offset(dx, dy, dz);
                BlockPos below = pos.below();
                if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP))
                {
                    continue;
                }
                Vec3 candidate = Vec3.atBottomCenterOf(pos);
                if (level.noCollision(WFEntities.ICE_WALKER.getSpawnAABB(candidate)) && !level.containsAnyLiquid(WFEntities.ICE_WALKER.getSpawnAABB(candidate)))
                {
                    return candidate;
                }
            }
        }
        return this.iceologer.position();
    }
}
