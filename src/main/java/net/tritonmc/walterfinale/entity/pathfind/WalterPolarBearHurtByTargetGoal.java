package net.tritonmc.walterfinale.entity.pathfind;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.polarbear.PolarBear;

public class WalterPolarBearHurtByTargetGoal extends HurtByTargetGoal {

    private final PolarBear bear;

    public WalterPolarBearHurtByTargetGoal(PolarBear bear, Class<?>... ignoreDamageFromTheseTypes)
    {
        super(bear, ignoreDamageFromTheseTypes);
        this.bear = bear;
    }

    @Override
    public void start()
    {
        super.start();
        if (this.bear.isBaby())
        {
            this.alertOthers();
            this.stop();
        }
    }

    @Override
    protected void alertOther(Mob other, LivingEntity hurtByMob)
    {
        if (other instanceof PolarBear && !other.isBaby())
        {
            super.alertOther(other, hurtByMob);
        }
    }
}
