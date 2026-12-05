package net.tritonmc.walterfinale.entity.spell;

import com.mojang.math.Transformation;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tritonmc.walterfinale.damagetypes.WFDamageTypes;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * One cast of the ice spike spell: a group of spikes that erupt from the ground on staggered delays,
 * launching and freezing the living entities they hit.
 * <p>
 *     Each spike is built from {@link #SEGMENTS 4 block displays} stacked into a tapering spike.
 *     Attacks are ticked and cleaned up by {@link IceSpikeManager}, never by the caster.
 * </p>
 */
public final class IceSpikeAttack {

    /**
     * Ticks between a spike's displays spawning (hidden underground) and erupting. Gives clients time to
     * receive the hidden state so the eruption interpolates instead of popping in.
     */
    private static final int ERUPT_OFFSET = 2;
    private static final int RISE_TICKS = 3;
    private static final int HOLD_TICKS = 20;
    private static final int RETRACT_TICKS = 5;

    /**
     * Upward velocity applied to hit entities. Under vanilla gravity and drag this peaks at ~4.5 blocks.
     */
    private static final double LAUNCH_VELOCITY = 0.86;
    private static final int FREEZE_TICKS = 200;

    private static final Segment[] SEGMENTS = {
            new Segment(Blocks.PACKED_ICE.defaultBlockState(), 0.9f, 0.9f, 0.0f),
            new Segment(Blocks.PACKED_ICE.defaultBlockState(), 0.65f, 0.8f, 0.8f),
            new Segment(Blocks.BLUE_ICE.defaultBlockState(), 0.42f, 0.7f, 1.5f),
            new Segment(Blocks.ICE.defaultBlockState(), 0.2f, 0.6f, 2.1f)
    };
    private static final float SPIKE_HEIGHT = 2.7f;
    private static final float HIDDEN_OFFSET = -(SPIKE_HEIGHT + 0.3f);
    private static final BlockParticleOption ICE_PARTICLE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());

    /**
     * Where a single spike erupts, and how many ticks after the cast it erupts.
     */
    public record Placement(Vec3 position, int delayTicks) {}

    private record Segment(BlockState state, float width, float height, float yOffset) {}

    private final ServerLevel level;
    private final @Nullable LivingEntity caster;
    private final ResourceKey<DamageType> damageType;
    private final float damage;
    private final List<Spike> spikes = new ArrayList<>();

    /**
     * Entities already hit by this cast. Shared across spikes so overlapping spikes in the
     * same cast cannot launch or freeze an entity more than once.
     */
    private final Set<UUID> hitEntities = new HashSet<>();
    private final int lifetime;
    private int age;

    /**
     * @param caster The entity credited with the damage. May die or be removed before the attack ends.
     * @param damageType Should be {@link WFDamageTypes#ICE_SPRAY_MAGIC} or {@link WFDamageTypes#FROZEN_AURA_MAGIC}
     */
    public IceSpikeAttack(ServerLevel level, @Nullable LivingEntity caster, List<Placement> placements, ResourceKey<DamageType> damageType, float damage)
    {
        this.level = level;
        this.caster = caster;
        this.damageType = damageType;
        this.damage = damage;

        RandomSource random = level.getRandom();
        int maxDelay = 0;
        for (Placement placement : placements)
        {
            float yaw = random.nextFloat() * Mth.TWO_PI;
            float tiltX = (random.nextFloat() - 0.5f) * 0.3f;
            float tiltZ = (random.nextFloat() - 0.5f) * 0.3f;
            this.spikes.add(new Spike(placement.position(), Math.max(0, placement.delayTicks()), yaw, tiltX, tiltZ));
            maxDelay = Math.max(maxDelay, placement.delayTicks());
        }
        this.lifetime = maxDelay + ERUPT_OFFSET + HOLD_TICKS + RETRACT_TICKS + 1;
    }

    ServerLevel level()
    {
        return this.level;
    }

    /**
     * @return true once the attack has finished and should be removed
     */
    boolean tick()
    {
        for (Spike spike : this.spikes)
        {
            spike.tick(this.age - spike.delay);
        }
        this.age++;
        return this.age > this.lifetime;
    }

    /**
     * Discards every block display spawned by this attack. Safe to call more than once.
     */
    void discardAll()
    {
        for (Spike spike : this.spikes)
        {
            spike.discard();
        }
    }

    private DamageSource createDamageSource(Vec3 position)
    {
        if (this.caster != null)
        {
            return WFDamageTypes.getDamageSource(this.damageType, this.level, this.caster);
        }
        return WFDamageTypes.getDamageSource(this.damageType, this.level, position);
    }

    private void hit(LivingEntity target, Vec3 spikePos)
    {
        if (!this.hitEntities.add(target.getUUID()))
        {
            return;
        }
        target.hurtServer(this.level, this.createDamageSource(spikePos), this.damage);

        // Cancel all vertical movement, then launch upward
//        Vec3 motion = target.getDeltaMovement();
        target.setDeltaMovement(0, LAUNCH_VELOCITY, 0); // Cancel all horizontal motion and launch the target up
        target.resetFallDistance();
        target.syncVelocity = true; // Sends the new motion to the target itself (needed for players) and to trackers

        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 100));
        target.setTicksFrozen(target.getTicksFrozen() + FREEZE_TICKS);
        this.level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.HOSTILE, 1.0f, 1.0f);
    }

    private final class Spike {

        private final Vec3 position;
        private final int delay;
        private final float yaw;
        private final float tiltX;
        private final float tiltZ;
        private final List<Display.BlockDisplay> displays = new ArrayList<>(SEGMENTS.length);

        private Spike(Vec3 position, int delay, float yaw, float tiltX, float tiltZ)
        {
            this.position = position;
            this.delay = delay;
            this.yaw = yaw;
            this.tiltX = tiltX;
            this.tiltZ = tiltZ;
        }

        /**
         * @param t Ticks since this spike's delay elapsed (negative while still waiting)
         */
        private void tick(int t)
        {
            if (t == 0)
            {
                this.spawn();
            } else if (t == ERUPT_OFFSET)
            {
                this.setRaised(true, RISE_TICKS);
                this.playEruptEffects();
            } else if (t == ERUPT_OFFSET + HOLD_TICKS)
            {
                this.setRaised(false, RETRACT_TICKS);
            } else if (t == ERUPT_OFFSET + HOLD_TICKS + RETRACT_TICKS)
            {
                this.discard();
            }

            // Hit anything caught while the spike is rising
            if (t >= ERUPT_OFFSET && t <= ERUPT_OFFSET + RISE_TICKS)
            {
                this.hitEntities();
            }
        }

        private void spawn()
        {
            for (Segment segment : SEGMENTS)
            {
                Display.BlockDisplay display = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, IceSpikeAttack.this.level);
                display.snapTo(this.position.x, this.position.y, this.position.z, 0.0f, 0.0f);
                display.setBlockState(segment.state());
                display.setTransformation(this.transformation(segment, HIDDEN_OFFSET));
                display.setTransformationInterpolationDuration(0);
                display.setShadowRadius(0.0f);
                display.addTag(IceSpikeManager.ICE_SPIKE_TAG);

                if (IceSpikeAttack.this.level.addFreshEntity(display))
                {
                    this.displays.add(display);
                }
            }
        }

        private void setRaised(boolean raised, int interpolationTicks)
        {
            float offset = raised ? 0.0f : HIDDEN_OFFSET;
            for (int i = 0; i < this.displays.size(); i++)
            {
                Display.BlockDisplay display = this.displays.get(i);
                if (display.isRemoved())
                {
                    continue;
                }
                display.setTransformationInterpolationDuration(interpolationTicks);
                display.setTransformationInterpolationDelay(0);
                display.setTransformation(this.transformation(SEGMENTS[i], offset));
            }
        }

        private Transformation transformation(Segment segment, float verticalOffset)
        {
            float halfWidth = segment.width() / 2.0f;
            Matrix4f matrix = new Matrix4f()
                    .translate(0.0f, verticalOffset, 0.0f)
                    .rotateY(this.yaw)
                    .rotateX(this.tiltX)
                    .rotateZ(this.tiltZ)
                    .translate(-halfWidth, segment.yOffset(), -halfWidth)
                    .scale(segment.width(), segment.height(), segment.width());
            return new Transformation(matrix);
        }

        private void playEruptEffects()
        {
            ServerLevel level = IceSpikeAttack.this.level;
            RandomSource random = level.getRandom();
            level.sendParticles(ICE_PARTICLE, this.position.x, this.position.y + 0.2, this.position.z, 14, 0.3, 0.2, 0.3, 0.15);
            level.sendParticles(ParticleTypes.SNOWFLAKE, this.position.x, this.position.y + 0.5, this.position.z, 6, 0.3, 0.5, 0.3, 0.05);
            level.playSound(null, this.position.x, this.position.y, this.position.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.6f, 1.1f + random.nextFloat() * 0.4f);
        }

        private void hitEntities()
        {
            AABB box = new AABB(
                    this.position.x - 0.5, this.position.y, this.position.z - 0.5,
                    this.position.x + 0.5, this.position.y + SPIKE_HEIGHT, this.position.z + 0.5
            ).inflate(0.2, 0.0, 0.2);

            List<LivingEntity> targets = IceSpikeAttack.this.level.getEntitiesOfClass(LivingEntity.class, box,
                    entity -> IceSpikeManager.canAffect(entity, IceSpikeAttack.this.caster));
            for (LivingEntity target : targets)
            {
                IceSpikeAttack.this.hit(target, this.position);
            }
        }

        private void discard()
        {
            for (Display.BlockDisplay display : this.displays)
            {
                if (!display.isRemoved())
                {
                    display.discard();
                }
            }
            this.displays.clear();
        }
    }
}
