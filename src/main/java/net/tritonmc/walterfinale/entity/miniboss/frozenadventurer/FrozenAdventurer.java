package net.tritonmc.walterfinale.entity.miniboss.frozenadventurer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.tritonmc.walterfinale.WalterFinale;
import net.tritonmc.walterfinale.damagetypes.WFDamageTypes;
import net.tritonmc.walterfinale.entity.AbstractPlayerMonster;
import net.tritonmc.walterfinale.entity.WFEntities;
import net.tritonmc.walterfinale.entity.miniboss.EatGoldenAppleGoal;
import net.tritonmc.walterfinale.entity.pathfind.MarkerPathfinder;
import net.tritonmc.walterfinale.entity.pathfind.WalterPassengerPathfinder;
import net.tritonmc.walterfinale.util.ItemUtils;

import java.util.UUID;

/**
 * Frozen Adventurer miniboss from Hypixel Skyblock's Catacombs Dungeon
 * <p>
 *     Appearance is a near 1:1 copy (minus the ice spray wand, which is now displayed as a breeze rod
 *     for its stronger appearance to something ice-related). Pathfinding, aggro, and abilities are all
 *     also basically the same, including the ice spray ability, golden apple healing, and bow/melee
 *     attacking.
 * </p>
 * This is intended to be a very strong miniboss that should require at least 2 people to take down, or at
 * least one skilled player
 */
public class FrozenAdventurer extends AbstractPlayerMonster<FrozenAdventurer> implements EatGoldenAppleGoal.IGoldenAppleMob {

    private static final String SKIN_TEXTURE = "ewogICJ0aW1lc3RhbXAiIDogMTc1Mzk2ODUyNDY5OSwKICAicHJvZmlsZUlkIiA6ICI5MWYwNGZlOTBmMzY0M2I1OGYyMGUzMzc1Zjg2ZDM5ZSIsCiAgInByb2ZpbGVOYW1lIiA6ICJTdG9ybVN0b3JteSIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS8zZGVlNTAxODFkYmMzMzZkMGQ5MDM1ZjYyMjQ0OGM0M2RhYTdmZGI1ZDdjYWFhOTFmNjdiM2JjNjQ4NmMzMjEwIgogICAgfQogIH0KfQ==";
    private static final String SKIN_SIGNATURE = "kpxCgHLMKiC8wmGzNdCb82CA+Z0T+ayMHBNJg26x3vxQxe73VE4WC2MdqX57FbwqvNHEdvWl6dzbyr+VKuHFLFgRVLCx6SmEdsed19mfOTwWVOFmljoCyy18B9x4k4BeRV/2SQv/HLSdRPOGaoEhxKlWBomV8Epl5oBiDq5fsasg2b9xA3OMzST0bscxFhkgQseSjRygrkzdQL604kqJERfWj5B1uJWGuttWgyOXI4pJIpR/2tWfL5N+P+I9StlvTHGOzq8h+0ajkDo1GXCf2mqsin/SpQTPR2s18WCOjI1MkgvvgtMxEMXZjdHCDB044coj3EfRzJw+zcjjiQw/NThw3Rjp6qJQs4ulyqXp9rKjU9MOML42nfk1utJZhFyAe6ZqY5APNfpgAt9yCYOWQpwqKezmN08eWaGRNwOvxUAZ/XwYmi7Istg0NCW6558WhdZ6ZWM8ctxNN+WPP+aUBkJ+rcUSdNhVJByrjOc+qesM09dYTCQgdt7SxtllzbnKndNmYK+CTj30aOh3ck2rfO2UpNTRtLiaG/44zt5797bO+wFpdpZ7Id50qH0MA7gbdIWPyD6u11ky1pxNdjR3LrvCMoD0GF0Qadj3Zxg4Ke1blK9IIPslTYV5GqGVk4rP82JyFdS+LS4dBl2WBOevyI4ouQt9gVoMUHktSiSzOEo=";
    private static final UUID PROFILE_UUID = UUID.fromString("6f1b2a3c-4d5e-2f60-8a7b-9c0d1e2f3a4b");
    private static final String HELMET_SKIN_HASH = "55a13bb48e3595b55de8dd6943fc38db5235371278c695bd453e49a0999";
    private static final int ARMOR_COLOR = 0xA0DAEF;
    private static final int AURA_TICK_INTERVAL = 20;
    private static final double AURA_DISTANCE = 4;
    private static final int GOLDEN_APPLE_COOLDOWN_TICKS = 1200;

    private static final float ICE_SPRAY_DAMAGE = 6;
    private static final float BOW_DAMAGE = 4;
    private static final float AURA_DAMAGE = 2;

    private static final double BOW_MIN_RANGE = 10;
    private static final double BOW_MAX_RANGE = 25;

    private static final int MAX_BOW_SHOTS = 5;
    private static final int BOW_SHOT_RECOVERY_INTERVAL = 40;

    public static ItemStack createIceSpray()
    {
        return ItemUtils.createModifiedItem(Items.BREEZE_ROD, itemStack ->
        {
            itemStack.set(DataComponents.ITEM_NAME, Component.literal("Ice Spray Wand"));
            itemStack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            return itemStack;
        });
    }

    public static ItemStack createBow()
    {
        return new ItemStack(Items.BOW);
    }

    public static AttributeSupplier.Builder createAttributes()
    {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 150)
                .add(Attributes.ATTACK_DAMAGE, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, MarkerPathfinder.DEFAULT_TARGET_DISTANCE_THRESHOLD)
                .add(Attributes.KNOCKBACK_RESISTANCE, 10);
    }

    private int iceSprayCooldown;
    private int goldenAppleCooldown;
    private int remainingBowShots;
    private boolean bowExhausted;
    private boolean bowActive;

    public FrozenAdventurer(EntityType<? extends FrozenAdventurer> type, Level level)
    {
        super(type, level);
        this.iceSprayCooldown = 60;
        this.goldenAppleCooldown = 0;
        this.remainingBowShots = MAX_BOW_SHOTS;
    }

    @Override
    protected String skinValue() {
        return SKIN_TEXTURE;
    }

    @Override
    protected String skinSignature() {
        return SKIN_SIGNATURE;
    }

    @Override
    protected String name() {
        return "FrozenAdventurer";
    }

    @Override
    protected UUID profileUUID() {
        return PROFILE_UUID;
    }

    @Override
    protected void registerGoals()
    {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(0, new EatGoldenAppleGoal<>(this, 0.3f, 0.5f));
        this.goalSelector.addGoal(0, new MarkerPathfinder(this, 1.25f, MarkerPathfinder.DEFAULT_TARGET_DISTANCE_THRESHOLD, 200));
        this.goalSelector.addGoal(0, new WalterPassengerPathfinder(this, 1.25f, MarkerPathfinder.DEFAULT_TARGET_DISTANCE_THRESHOLD));

        // Ice spray sits above melee/bow so it can cut in as soon as it's off cooldown (melee now runs at every
        // distance the bow doesn't cover, so at the same priority the spray would never get a chance to start)
        this.goalSelector.addGoal(0, new FrozenAdventurerIceSprayGoal(this, 8, 30, ICE_SPRAY_DAMAGE, 300, 300));
        // Melee covers everything the bow doesn't (closer than BOW_MIN_RANGE, farther than BOW_MAX_RANGE, or no line of sight)
        this.goalSelector.addGoal(1, new FrozenAdventurerMeleeGoal(this, 1.2, BOW_MIN_RANGE, BOW_MAX_RANGE, 1.0));
        this.goalSelector.addGoal(1, new FrozenAdventurerBowGoal(this, BOW_MIN_RANGE, BOW_MAX_RANGE, 10, 10, BOW_DAMAGE, 3.0f, 1.0f));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, ServerPlayer.class, 8.0f));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, WFEntities.createWalterHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, ServerPlayer.class, false));
    }

    @Override
    protected void customServerAiStep(ServerLevel level)
    {
        super.customServerAiStep(level);
        if (this.iceSprayCooldown > 0)
        {
            this.iceSprayCooldown--;
        }
        if (this.goldenAppleCooldown > 0)
        {
            this.goldenAppleCooldown--;
        }
        if (this.tickCount % BOW_SHOT_RECOVERY_INTERVAL == 0 && !this.bowActive)
        {
            this.setRemainingBowShots(this.remainingBowShots + 1);
        }
        if (!this.isAlive())
        {
            return;
        }
        if (this.tickCount % AURA_TICK_INTERVAL == 0)
        {
            for (ServerPlayer player : WalterFinale.getEntitiesInRadius(this, ServerPlayer.class, AURA_DISTANCE))
            {
                if (player.isCreative() || player.isSpectator())
                {
                    continue;
                }
                player.hurtServer(level, WFDamageTypes.getDamageSource(WFDamageTypes.FROZEN_AURA_MAGIC, level, this), AURA_DAMAGE);
                LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
                if (bolt == null)
                {
                    continue;
                }
                bolt.setVisualOnly(true);
                bolt.setPos(player.position());
                level.addFreshEntity(bolt);
                if (!player.hasEffect(MobEffects.SLOWNESS))
                {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60));
                }
            }
        }

    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty)
    {
        this.setItemSlot(EquipmentSlot.HEAD, ItemUtils.createCustomHead(HELMET_SKIN_HASH));
        this.setItemSlot(EquipmentSlot.CHEST, ItemUtils.dyed(Items.LEATHER_CHESTPLATE, ARMOR_COLOR, true));
        this.setItemSlot(EquipmentSlot.LEGS, ItemUtils.dyed(Items.LEATHER_LEGGINGS, ARMOR_COLOR, true));
        this.setItemSlot(EquipmentSlot.FEET, ItemUtils.dyed(Items.LEATHER_BOOTS, ARMOR_COLOR, true));

        this.setItemSlot(EquipmentSlot.MAINHAND, createIceSpray());

        for (EquipmentSlot slot : EquipmentSlot.values())
        {
            this.setDropChance(slot, 0.0f);
        }
    }

    @Override
    public boolean canFreeze()
    {
        return false;
    }

    @Override
    public Component getBaseName()
    {
        return Component.literal("Frozen Adventurer").withStyle(ChatFormatting.BOLD, ChatFormatting.LIGHT_PURPLE);
    }

    @Override
    public FrozenAdventurer getInstance()
    {
        return this;
    }

    public int getIceSprayCooldown()
    {
        return this.iceSprayCooldown;
    }

    public void setIceSprayCooldown(int cooldown)
    {
        this.iceSprayCooldown = cooldown;
    }

    public int getRemainingBowShots()
    {
        return this.remainingBowShots;
    }

    public void setRemainingBowShots(int remainingBowShots)
    {
        this.remainingBowShots = Math.clamp(remainingBowShots, 0, MAX_BOW_SHOTS);
        if (this.remainingBowShots <= 0)
        {
            this.bowExhausted = true;
        } else if (this.remainingBowShots >= MAX_BOW_SHOTS)
        {
            this.bowExhausted = false;
        }
    }

    public void decrementBowShot()
    {
        this.setRemainingBowShots(this.remainingBowShots - 1);
    }

    /**
     * Once the bow capacity is emptied, the bow stays locked until it has fully recovered, forcing the
     * Frozen Adventurer to close in instead of trickling out a shot every time one recovers
     * @return True if the bow can currently be used
     */
    public boolean canUseBow()
    {
        return !this.bowExhausted && this.remainingBowShots > 0;
    }

    public void setBowActive(boolean active)
    {
        this.bowActive = active;
    }

    @Override
    public int getGoldenAppleCooldown()
    {
        return this.goldenAppleCooldown;
    }

    @Override
    public void setGoldenAppleCooldown(int cooldown)
    {
        this.goldenAppleCooldown = cooldown;
    }

    @Override
    public int goldenAppleCooldown()
    {
        return GOLDEN_APPLE_COOLDOWN_TICKS;
    }
}
