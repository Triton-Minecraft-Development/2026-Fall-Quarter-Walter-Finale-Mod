package net.tritonmc.walterfinale.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.tritonmc.walterfinale.WalterFinale;
import net.tritonmc.walterfinale.entity.GoalRegistry;
import net.tritonmc.walterfinale.entity.WaveMarkerManager;
import net.tritonmc.walterfinale.entity.pathfind.MarkerPathfinder;
import net.tritonmc.walterfinale.entity.pathfind.WalterPassengerPathfinder;
import net.tritonmc.walterfinale.util.NameUtils;
import net.tritonmc.walterfinale.util.tag.WFEntityTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Unique
    private boolean isValidRemovableMarker(Marker marker)
    {
        Entity entity = (Entity) (Object) this;
        return WaveMarkerManager.hasTag(marker) && !entity.getUUID().equals(marker.getUUID());
    }

    @Inject(method = "addTag", at = @At("RETURN"))
    private void addTag(String tag, CallbackInfoReturnable<Boolean> cir)
    {
        Entity entity = (Entity) (Object) this;
        Level level = entity.level();
        if (entity.level().isClientSide())
        {
            return;
        }
        if (!cir.getReturnValue())
        {
            return;
        }
        if (entity instanceof LivingEntity livingEntity)
        {
            NameUtils.updateName(livingEntity);
        }
        if (tag.equals(WalterFinale.MOD_ID))
        {
            if (!(entity instanceof Mob mob))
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
        else if (tag.equals(WaveMarkerManager.MARKER_ID) && level instanceof ServerLevel serverLevel)
        {
            // Markers marked with the "wave_marker" tag will mark the
            // position for wave mobs to converge in on.

            // All previous markers used for marking
            // wave positions will be overridden and removed

            serverLevel.getEntities(EntityTypes.MARKER, this::isValidRemovableMarker).forEach(marker ->
            {
                marker.remove(Entity.RemovalReason.DISCARDED);
            });

        }

    }

}
