package net.tritonmc.walterfinale.entity.miniboss.frostbittenassassin;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.tritonmc.walterfinale.WalterFinale;
import net.tritonmc.walterfinale.damagetypes.WFDamageTypes;
import net.tritonmc.walterfinale.entity.AbstractPlayerMonster;
import net.tritonmc.walterfinale.entity.WFEntities;
import net.tritonmc.walterfinale.entity.pathfind.MarkerPathfinder;
import net.tritonmc.walterfinale.entity.pathfind.WalterPassengerPathfinder;
import net.tritonmc.walterfinale.util.ItemUtils;

import java.util.EnumSet;
import java.util.UUID;

public class FrostbittenAssassin extends AbstractPlayerMonster<FrostbittenAssassin> {

    private static final String SKIN_TEXTURE = "ewogICJ0aW1lc3RhbXAiIDogMTYyMjk0Nzg2Njc2NCwKICAicHJvZmlsZUlkIiA6ICJmOTJiZDcxNGE0NmE0MmQ0OTQ1ZjdiMGNmNzExMDllNiIsCiAgInByb2ZpbGVOYW1lIiA6ICJzaGlrb2xpbmsiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTgxZWMxNGQ0YmRmODlmNzBmOTA2ZGY1NzJhOWI0OGVkYzYzMDE4ODYwNzQ0OWE5ODIyMTY3MGJmYmNiODFiNiIKICAgIH0KICB9Cn0=";
    private static final String SKIN_SIGNATURE = "v6LM6Yc9FHQLmoYqMMWhYc7k0flkDP7Hi2D32XwH7lhouZ7hEFBE4p5DNX5kGnSqTSreIW7skDn9+PZgmktOIluuWV5rNY0KJazNbvfs3szmvZWIqdjJZwRXtVLNIGl3YZDCJmcBx3BrV838UdiZhE9CgaaCV2yg0Wq39cw0VEh6MCvJwdPuX1MyvBnIsXk/1e/hYi1sPbfnguQwIqWQj8t7YtTsYXdl3/gF9NR9JemPNz7gl4O30IhjxBtz/zI6ThAViaDNxf2rBhg+KGvZV1vTZyv0yRWDuk3vuSTyFyzgXyF04oheX7vIxkR9f8fjbO9RZUEYAJ04JFcSeTvJAneUYbZuK9HpSdpBEa+duEsK5kkOwdTjqjUqlpYr+GBhkvtWaxT0wBhpLaBbwY+SeGXEcMXD2EOvOtB0lh6J+082zm2I0AdNrml9Xod4R7ZvL93dIi70Wl4/8A/joCsr0QbL/COX2sZpGSTBfKT00v44kdk9gKLCHyI5bo+1UZlPr6pwbMwgq4WLJ/Z2O7XLXbg7grqdMVHW4BiLuItegu1af/MlaQl42iyaiw+Qjz5QANBnlxT32Sq95E5OkrjVD85LMD8YhiEJokkYTRN97xt8A2j/QaGb0Vi14vXejqtHkM2ikI20tB7gqiVcwFUjWxUhckeFK8Vg7G7I22C/I10=";
    private static final UUID PROFILE_UUID = UUID.fromString("cd678011-e88f-498a-b8e6-6060c426b0f3");
    private static final int BOOTS_COLOR = 0x4287F5;

    private static final int JUMP_COOLDOWN_TICKS = 1200;

    public static AttributeSupplier.Builder createAttributes()
    {
        return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 120)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.FOLLOW_RANGE, MarkerPathfinder.DEFAULT_TARGET_DISTANCE_THRESHOLD)
                .add(Attributes.KNOCKBACK_RESISTANCE, 10);
    }

    private static void afterKill(LivingEntity killer, DamageSource source)
    {
        if (source.getEntity() == null)
        {
            return;
        }
        if (!(source.getEntity() instanceof FrostbittenAssassin assassin))
        {
            return;
        }
        assassin.setJumpCooldown(0);
    }

    private static void afterDamage(LivingEntity victim, DamageSource source, float baseDamageTaken, float damageTaken, boolean blocked)
    {
        if (source.getEntity() == null)
        {
            return;
        }
        if (!(source.getEntity() instanceof FrostbittenAssassin assassin))
        {
            return;
        }
        assassin.removeEffect(MobEffects.INVISIBILITY);
    }

    public static void initEvents()
    {
        ServerLivingEntityEvents.AFTER_DEATH.register(FrostbittenAssassin::afterKill);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(FrostbittenAssassin::afterDamage);
    }

    private int jumpCooldown;

    public FrostbittenAssassin(EntityType<? extends FrostbittenAssassin> type, Level level)
    {
        super(type, level);
    }

    @Override
    protected void registerGoals()
    {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(0, new MarkerPathfinder(this, 1.25f, MarkerPathfinder.DEFAULT_TARGET_DISTANCE_THRESHOLD, 200));
        this.goalSelector.addGoal(0, new WalterPassengerPathfinder(this, 1.25, MarkerPathfinder.DEFAULT_TARGET_DISTANCE_THRESHOLD));

        this.goalSelector.addGoal(0, new JumpAttackGoal(20)); // This move should be used once available
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25f, true));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, ServerPlayer.class, 8));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, WFEntities.createWalterHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, ServerPlayer.class, false));
    }

    @Override
    protected void customServerAiStep(ServerLevel level)
    {
        if (this.jumpCooldown > 0)
        {
            this.jumpCooldown--;
        }
        if (this.jumpCooldown == 0)
        {
            this.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60));
        }
        this.setCustomNameVisible(this.hasEffect(MobEffects.INVISIBILITY));
    }

    @Override
    protected String skinValue()
    {
        return SKIN_TEXTURE;
    }

    @Override
    protected String skinSignature()
    {
        return SKIN_SIGNATURE;
    }

    @Override
    protected String name()
    {
        return "FrostAssassin"; // Name is slightly different here since this maxes at 16 characters
    }

    @Override
    protected UUID profileUUID()
    {
        return PROFILE_UUID;
    }

    @Override
    public Component getBaseName()
    {
        return Component.literal("Frostbitten Assassin").withStyle(ChatFormatting.BOLD, ChatFormatting.LIGHT_PURPLE);
    }

    @Override
    public FrostbittenAssassin getInstance()
    {
        return this;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty)
    {
        this.setItemSlot(EquipmentSlot.FEET, ItemUtils.dyed(Items.LEATHER_BOOTS, BOOTS_COLOR, true));

        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));

        for (EquipmentSlot slot : EquipmentSlot.values())
        {
            this.setDropChance(slot, 0);
        }
    }

    /**
     * Mirrors {@link net.minecraft.world.entity.Mob#doHurtTarget}, but swaps the weapon/mob-attack
     * damage source for {@link WFDamageTypes#FROSTBITTEN_ASSASSIN_DAMAGE}. Damage amount, enchantment
     * modifiers, knockback and post-attack effects are otherwise identical to vanilla.
     */
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target)
    {
        float dmg = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        ItemStack weaponItem = this.getWeaponItem();
        DamageSource damageSource = WFDamageTypes.getDamageSource(WFDamageTypes.FROSTBITTEN_ASSASSIN_DAMAGE, level, this);
        dmg = EnchantmentHelper.modifyDamage(level, weaponItem, target, damageSource, dmg);
        dmg += weaponItem.getItem().getAttackDamageBonus(target, dmg, damageSource);
        Vec3 oldMovement = target.getDeltaMovement();
        boolean wasHurt = target.hurtServer(level, damageSource, dmg);
        if (wasHurt)
        {
            this.causeExtraKnockback(target, this.getKnockback(target, damageSource), oldMovement, damageSource, dmg, true);
            if (target instanceof LivingEntity livingTarget)
            {
                weaponItem.hurtEnemy(livingTarget, this);
            }
            EnchantmentHelper.doPostAttackEffects(level, target, damageSource);
            this.setLastHurtMob(target);
            this.playAttackSound();
        }
        this.postPiercingAttack();
        return wasHurt;
    }

    @Override
    public boolean canFreeze()
    {
        return false;
    }

    public void setJumpCooldown(int cooldown)
    {
        this.jumpCooldown = cooldown;
    }

    public int getJumpCooldown()
    {
        return this.jumpCooldown;
    }

    private class JumpAttackGoal extends Goal
    {
        private static final int JUMP_DELAY = 10;

        private final double jumpRadius;
        private int delayTicks = JUMP_DELAY;

        public JumpAttackGoal(double radius)
        {
            this.jumpRadius = radius;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            Level level = FrostbittenAssassin.this.level();
            if (level.isClientSide() || !(level instanceof ServerLevel serverLevel))
            {
                return false;
            }
            Entity target = FrostbittenAssassin.this.getTarget();
            if (target == null)
            {
                Player player = serverLevel.getNearestPlayer(FrostbittenAssassin.this, this.jumpRadius);
                FrostbittenAssassin.this.setTarget(player);
                return FrostbittenAssassin.this.getJumpCooldown() <= 0;
            }
            return FrostbittenAssassin.this.distanceTo(target) <= this.jumpRadius && FrostbittenAssassin.this.getJumpCooldown() <= 0;
        }

        @Override
        public void start()
        {
            this.delayTicks = 0;
            FrostbittenAssassin.this.removeEffect(MobEffects.INVISIBILITY);
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            if (!this.canUse())
            {
                return;
            }
            LivingEntity target = FrostbittenAssassin.this.getTarget();
            if (target == null)
            {
                return;
            }
            FrostbittenAssassin.this.getLookControl().setLookAt(target, 30f, 30f);

            if (this.delayTicks < JUMP_DELAY)
            {
                this.delayTicks++;
            }
            if (this.delayTicks == JUMP_DELAY)
            {
                this.jumpTarget(target);
                FrostbittenAssassin.this.setJumpCooldown(JUMP_COOLDOWN_TICKS);
            }
        }

        @Override
        public boolean isInterruptable()
        {
            return false;
        }

        private void jumpTarget(LivingEntity target)
        {
            if (target.level().isClientSide() || !(target.level() instanceof ServerLevel level))
            {
                return;
            }
            Vec3 targetLookVec = target.getLookAngle();
            Vec3 targetPos = target.position();
            Vec3 targetHorizontalLook = new Vec3(targetLookVec.x, 0, targetLookVec.z).normalize().scale(1.15);

            // Check if position behind the player is available
            // If not, teleport in front of the player

            Vec3 destination = targetPos.subtract(targetHorizontalLook);
            if (this.isInvalidTpSpot(level, destination))
            {
                destination = targetPos.add(targetHorizontalLook); // Go front
                if (this.isInvalidTpSpot(level, destination))
                {
                    destination = target.position();
                }
            }
            FrostbittenAssassin.this.teleportTo(destination.x, destination.y, destination.z);
        }

        private boolean isInvalidTpSpot(ServerLevel level, Vec3 destination)
        {
            return level.getBlockState(WalterFinale.toBlockPos(destination)).isSolid() && level.getBlockState(WalterFinale.toBlockPos(destination).above()).isSolid();
        }
    }
}
