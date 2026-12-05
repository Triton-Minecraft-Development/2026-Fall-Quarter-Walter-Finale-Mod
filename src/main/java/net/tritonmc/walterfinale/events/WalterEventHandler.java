package net.tritonmc.walterfinale.events;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ServerItemCooldowns;
import net.tritonmc.walterfinale.WalterFinale;
import net.tritonmc.walterfinale.attachments.WFDataAttachments;
import net.tritonmc.walterfinale.codec.ShieldBlockData;
import net.tritonmc.walterfinale.entity.GoalRegistry;
import net.tritonmc.walterfinale.entity.pathfind.MarkerPathfinder;
import net.tritonmc.walterfinale.entity.pathfind.WalterPassengerPathfinder;
import net.tritonmc.walterfinale.mixin.MobGoalsAccessor;
import net.tritonmc.walterfinale.util.NameUtils;
import net.tritonmc.walterfinale.util.tag.WFEntityTags;
import org.jspecify.annotations.NonNull;

import java.util.Optional;
import java.util.function.BiConsumer;

public class WalterEventHandler implements ServerEntityEvents.Load, ServerLivingEntityEvents.AfterDamage,
        ServerLivingEntityEvents.AllowDamage, ServerEntityLevelChangeEvents.AfterPlayerChange {

    private static final Component UNBREAKABLE_TOOL_NOTIFICATION = Component.literal(ChatFormatting.AQUA + "The frigid air freezes over your gear, making them unbreakable during the event.");
    private static final Component UNBREAKABLE_TOOL_WARNING = Component.literal(ChatFormatting.RED + "You have left the event area. Your tools begin to thaw, returning to a breakable state.");

    public WalterEventHandler()
    {
        ServerEntityEvents.ENTITY_LOAD.register(this);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(this);
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(this);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(this);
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

    /**
     * Tools are unbreakable during while in the event area
     */
    @Override
    public void afterChangeLevel(ServerPlayer player, ServerLevel origin, ServerLevel destination)
    {
        if (WalterFinale.isFinaleDimension(destination))
        {
            player.sendSystemMessage(UNBREAKABLE_TOOL_NOTIFICATION);
            return;
        }
        if (WalterFinale.isFinaleDimension(origin) && !WalterFinale.isFinaleDimension(destination))
        {
            player.sendSystemMessage(UNBREAKABLE_TOOL_WARNING);
        }
    }

    @Override
    public void afterDamage(LivingEntity entity, DamageSource source, float baseDamageTaken, float damageTaken, boolean blocked)
    {
        if (entity.level().isClientSide() || !(entity.level() instanceof ServerLevel level) || !blocked || !(entity instanceof ServerPlayer player))
        {
            return;
        }
        if (!WalterFinale.isFinaleDimension(level))
        {
            return;
        }
        player.getAttachedOrCreate(WFDataAttachments.HITS_BLOCKED);
        player.modifyAttached(WFDataAttachments.HITS_BLOCKED, ShieldBlockData::incrementBlock);
        ShieldBlockData shieldBlockData = player.getAttachedOrCreate(WFDataAttachments.HITS_BLOCKED);
        int hitsBlocked = shieldBlockData.getHitsBlocked();
        if (hitsBlocked >= WalterFinale.MAX_HITS_BLOCKED)
        {
            player.getCooldowns().addCooldown(new ItemStack(Items.SHIELD), 100);
            player.modifyAttached(WFDataAttachments.HITS_BLOCKED, data -> data.resetHitsBlocked().resetTick());
            level.playSound(null, player, SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1f, 1f);
        }
    }



}
