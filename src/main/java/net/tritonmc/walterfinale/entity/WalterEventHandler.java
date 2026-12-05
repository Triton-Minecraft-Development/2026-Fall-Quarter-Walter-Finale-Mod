package net.tritonmc.walterfinale.entity;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.tritonmc.walterfinale.WalterFinale;
import net.tritonmc.walterfinale.entity.pathfind.MarkerPathfinder;
import net.tritonmc.walterfinale.entity.pathfind.WalterPassengerPathfinder;
import net.tritonmc.walterfinale.mixin.MobGoalsAccessor;
import net.tritonmc.walterfinale.util.NameUtils;
import net.tritonmc.walterfinale.util.tag.WFEntityTags;
import org.jspecify.annotations.NonNull;

import java.util.Optional;
import java.util.function.BiConsumer;

public class WalterEventHandler implements ServerEntityEvents.Load, ServerLivingEntityEvents.AllowDamage {


    public WalterEventHandler()
    {
        ServerEntityEvents.ENTITY_LOAD.register(this);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(this);
    }

    @Override
    public void onLoad(Entity entity, @NonNull ServerLevel level)
    {
        if (entity instanceof LivingEntity livingEntity)
        {
            NameUtils.updateName(livingEntity);
        }
        if (!entity.entityTags().contains(WalterFinale.MOD_ID) || !(entity instanceof Mob mob))
        {
            return;
        }
        if (mob.is(WFEntityTags.WALTER_MOB))
        {
            return;
        }
        Optional<BiConsumer<? extends Mob, MobGoalsAccessor>> op = GoalRegistry.get(mob.getType());
        if (op.isEmpty())
        {
            MobGoalsAccessor goalsAccessor = (MobGoalsAccessor) mob;
            goalsAccessor.goalSelector().addGoal(0, new MarkerPathfinder(mob, 1.25f));
            goalsAccessor.goalSelector().addGoal(0, new WalterPassengerPathfinder(mob, 1.25f, MarkerPathfinder.DEFAULT_TARGET_DISTANCE_THRESHOLD));
            return;
        }
        GoalRegistry.acceptMob(mob, op.get());

    }

    /**
     * Prevent Walter-related mobs from damaging each other
     */
    @Override
    public boolean allowDamage(LivingEntity entity, DamageSource source, float amount)
    {
        if (source.getEntity() != null && (entity.entityTags().contains(WalterFinale.MOD_ID) || entity.is(WFEntityTags.WALTER_MOB)))
        {
            return !source.getEntity().entityTags().contains(WalterFinale.MOD_ID) && !source.getEntity().is(WFEntityTags.WALTER_MOB);
        }
        return true;
    }
}
