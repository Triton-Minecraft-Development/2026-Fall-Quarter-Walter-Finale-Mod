package net.tritonmc.walterfinale.entity.miniboss;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

public class EatGoldenAppleGoal<T extends Mob & EatGoldenAppleGoal.IGoldenAppleMob> extends Goal {

    private static final int EAT_TICKS = 30;
    private final T mob;
    private final float healthTriggerThreshold;
    private final float healthRecoverThreshold;
    private int ticks;

    @Nullable
    private ItemStack previousMainHand;

    public EatGoldenAppleGoal(T mob, float healthTriggerThreshold, float healthRecoverThreshold)
    {
        this.mob = mob;
        this.healthTriggerThreshold = healthTriggerThreshold;
        this.healthRecoverThreshold = healthRecoverThreshold;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse()
    {
        return this.mob.getHealth() <= this.mob.getMaxHealth() * this.healthTriggerThreshold && this.mob.getGoldenAppleCooldown() <= 0;
    }

    @Override
    public boolean canContinueToUse()
    {
        return this.ticks < EAT_TICKS && this.mob.isAlive();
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
        this.mob.getNavigation().stop();
        this.previousMainHand = this.mob.getMainHandItem().copy();
        this.mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_APPLE));

        this.mob.startUsingItem(InteractionHand.MAIN_HAND);
    }

    @Override
    public void stop()
    {
        this.mob.stopUsingItem();
        if (this.previousMainHand != null)
        {
            this.mob.setItemSlot(EquipmentSlot.MAINHAND, this.previousMainHand);
            this.previousMainHand = null;
        }
    }

    @Override
    public boolean requiresUpdateEveryTick()
    {
        return true;
    }

    @Override
    public void tick()
    {
        this.mob.getNavigation().stop();
        LivingEntity target = this.mob.getTarget();
        if (target != null)
        {
            this.mob.getLookControl().setLookAt(target, 30.0f, 30.0f);
        }

        this.ticks++;
        if (this.ticks >= EAT_TICKS && this.mob.getGoldenAppleCooldown() <= 0)
        {
            this.mob.stopUsingItem();
            this.mob.heal(this.mob.getMaxHealth() * this.healthRecoverThreshold);
            this.mob.playSound(SoundEvents.PLAYER_BURP, 0.5f, this.mob.getRandom().nextFloat() * 0.1f + 0.9f);
            this.mob.setGoldenAppleCooldown(this.mob.goldenAppleCooldown());

        }
    }

    public interface IGoldenAppleMob
    {
        int getGoldenAppleCooldown();

        void setGoldenAppleCooldown(int cooldown);

        int goldenAppleCooldown();
    }
}
