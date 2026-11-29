package net.tritonmc.walterfinale.entity.miniboss.frozenadventurer;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

public class FrozenAdventurerMeleeGoal extends MeleeAttackGoal {

    private static final int UNSEEN_GRACE_TICKS = 20;
    private final FrozenAdventurer adventurer;
    private final double engageDistSqr;
    private final double disengageDistSqr;
    private final double chaseStartSqr;
    private final double chaseStopSqr;

    private int lastSeenTick = Integer.MIN_VALUE / 2;

    /**
     *
     * @param mob The Frozen Adventurer
     * @param speedModifier Speed modifier while the mob is moving
     * @param engageDistSqr Start melee attack inside this distance
     * @param disengageDistSqr Keep melee active until the target is beyond this
     * @param chaseStartSqr Start chasing beyond this (bow's max range)
     * @param chaseStopSqr Stop chasing once back inside this
     */
    public FrozenAdventurerMeleeGoal(FrozenAdventurer mob, double speedModifier, double engageDistSqr, double disengageDistSqr, double chaseStartSqr, double chaseStopSqr)
    {
        super(mob, speedModifier, true); // Should follow even without line of sight
        this.adventurer = mob;
        this.engageDistSqr = engageDistSqr;
        this.disengageDistSqr = disengageDistSqr;
        this.chaseStartSqr = chaseStartSqr;
        this.chaseStopSqr = chaseStopSqr;
    }

    @Override
    public boolean canUse()
    {
        LivingEntity target = this.adventurer.getTarget();
        if (target == null || !target.isAlive())
        {
            return false;
        }
        double distSqr = this.adventurer.distanceToSqr(target);
        boolean wanted = distSqr <= this.engageDistSqr || distSqr >= this.chaseStartSqr || this.targetHidden(target);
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
        double distSqr = this.adventurer.distanceToSqr(target);
        boolean wanted = distSqr <= this.disengageDistSqr || distSqr >= this.chaseStopSqr || this.targetHidden(target);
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
