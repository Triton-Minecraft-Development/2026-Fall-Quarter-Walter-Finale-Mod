package net.tritonmc.walterfinale.entity.miniboss.frozenadventurer;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/**
 * Melee/chase goal for the Frozen Adventurer.
 * <p>
 *     This goal is active whenever the {@link FrozenAdventurerBowGoal} can't be: when the target is closer than the
 *     bow's minimum range, farther than the bow's maximum range, or hidden. This guarantees there is no distance
 *     band where neither goal runs (which previously caused the Frozen Adventurer to stand still in front of its
 *     target without attacking).
 * </p>
 */
public class FrozenAdventurerMeleeGoal extends MeleeAttackGoal {

    private static final int UNSEEN_GRACE_TICKS = 20;
    private final FrozenAdventurer adventurer;
    private final double bowMinRangeSqr;
    private final double bowMaxRangeSqr;
    private final double releaseNearSqr;
    private final double releaseFarSqr;

    private int lastSeenTick = Integer.MIN_VALUE / 2;

    /**
     *
     * @param mob The Frozen Adventurer
     * @param speedModifier Speed modifier while the mob is moving
     * @param bowMinRange The bow goal's minimum range. Melee/chase is used closer than this
     * @param bowMaxRange The bow goal's maximum range. Chasing is used beyond this
     * @param hysteresis Extra distance (in blocks) past each bow boundary before this goal hands control back to the
     *                   bow goal, preventing rapid switching right at the boundary
     */
    public FrozenAdventurerMeleeGoal(FrozenAdventurer mob, double speedModifier, double bowMinRange, double bowMaxRange, double hysteresis)
    {
        super(mob, speedModifier, true); // Should follow even without line of sight
        this.adventurer = mob;
        this.bowMinRangeSqr = bowMinRange * bowMinRange;
        this.bowMaxRangeSqr = bowMaxRange * bowMaxRange;
        double releaseNear = bowMinRange + hysteresis;
        double releaseFar = Math.max(releaseNear, bowMaxRange - hysteresis);
        this.releaseNearSqr = releaseNear * releaseNear;
        this.releaseFarSqr = releaseFar * releaseFar;
    }

    @Override
    public boolean canUse()
    {
        LivingEntity target = this.adventurer.getTarget();
        if (target == null || !target.isAlive())
        {
            return false;
        }
        if (!this.adventurer.canUseBow())
        {
            return super.canUse();
        }
        double distSqr = this.adventurer.distanceToSqr(target);
        boolean wanted = distSqr < this.bowMinRangeSqr || distSqr > this.bowMaxRangeSqr || this.targetHidden(target);
        return wanted && super.canUse();
    }

    @Override
    public boolean canContinueToUse()
    {
        LivingEntity target = this.adventurer.getTarget();
        if (target == null || !target.isAlive())
        {
            return false;
        }
        if (!this.adventurer.canUseBow())
        {
            return super.canContinueToUse(); // Bow is out: keep chasing regardless of distance
        }
        double distSqr = this.adventurer.distanceToSqr(target);
        boolean wanted = distSqr < this.releaseNearSqr || distSqr > this.releaseFarSqr || this.targetHidden(target);
        return wanted && super.canContinueToUse();
    }

    @Override
    public void start()
    {
        super.start();
        this.adventurer.setItemSlot(EquipmentSlot.MAINHAND, FrozenAdventurer.createIceSpray());
    }

    private boolean targetHidden(LivingEntity target)
    {
        if (this.adventurer.getSensing().hasLineOfSight(target))
        {
            this.lastSeenTick = this.adventurer.tickCount;
            return false;
        }
        return this.adventurer.tickCount - this.lastSeenTick > UNSEEN_GRACE_TICKS;
    }
}
