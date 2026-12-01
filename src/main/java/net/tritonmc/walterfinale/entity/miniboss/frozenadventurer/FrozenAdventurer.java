package net.tritonmc.walterfinale.entity.miniboss.frozenadventurer;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.tritonmc.walterfinale.WalterFinale;
import net.tritonmc.walterfinale.damagetypes.WFDamageTypes;
import net.tritonmc.walterfinale.entity.NamedEntity;
import net.tritonmc.walterfinale.entity.WFEntities;
import net.tritonmc.walterfinale.entity.miniboss.EatGoldenAppleGoal;
import net.tritonmc.walterfinale.entity.pathfind.MarkerPathfinder;
import net.tritonmc.walterfinale.entity.pathfind.WalterPassengerPathfinder;
import net.tritonmc.walterfinale.util.ItemUtils;
import net.tritonmc.walterfinale.util.ProfileUtils;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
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
public class FrozenAdventurer extends Monster implements PolymerEntity, NamedEntity<FrozenAdventurer>, EatGoldenAppleGoal.IGoldenAppleMob {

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
    private static final String TAG_INITIALIZED = "walter_finale_initialized";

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
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 10);
    }

    private int iceSprayCooldown;
    private int goldenAppleCooldown;
    private boolean initialized;

    public FrozenAdventurer(EntityType<? extends FrozenAdventurer> type, Level level)
    {
        super(type, level);
        this.iceSprayCooldown = 60;
        this.goldenAppleCooldown = 0;
    }

    @Override
    public EntityType<?> getPolymerEntityType(PacketContext context)
    {
        return EntityTypes.MANNEQUIN;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData groupData)
    {
        groupData = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
        this.initializeSpawn(level.getRandom(), difficulty);
        return groupData;
    }

    /**
     * Applies this mob's spawn setup (equipment, name, health, persistence).
     * <p>
     *     Normally run from {@link #finalizeSpawn}, but vanilla skips that method when an entity is
     *     summoned with NBT (e.g. {@code /summon ... {Tags:[...]}}), so {@link #tick()} also runs this
     *     once if it has never been applied.
     * </p>
     */
    private void initializeSpawn(RandomSource random, DifficultyInstance difficulty)
    {
        this.populateDefaultEquipmentSlots(random, difficulty);
        this.setCustomName(this.updateName());
        this.setCustomNameVisible(true);

        // Since the server is lying to the client about this entity, we must manually
        // set its max health as well.
        // Mannequins by default have 20 health, so not doing this will make client-side
        // entity health viewers think the mob has 20 health, when it actually has 100.
        AttributeInstance instance = this.getAttribute(Attributes.MAX_HEALTH);
        if (instance != null)
        {
            instance.setBaseValue(this.getAttributeBaseValue(Attributes.MAX_HEALTH));
        }
        this.setPersistenceRequired();
        this.initialized = true;
    }

    @Override
    public void tick()
    {
        if (!this.initialized && this.level() instanceof ServerLevel serverLevel)
        {
            this.initializeSpawn(serverLevel.getRandom(), serverLevel.getCurrentDifficultyAt(this.blockPosition()));
        }
        super.tick();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output)
    {
        super.addAdditionalSaveData(output);
        output.putBoolean(TAG_INITIALIZED, this.initialized);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input)
    {
        super.readAdditionalSaveData(input);
        this.initialized = input.getBooleanOr(TAG_INITIALIZED, false);
    }

    @Override
    public void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data, ServerPlayer player, boolean initial)
    {
        // Mob's flags byte sits at the same index as Avatar's main-hand field on the client.
        // Different serializer type = client decode error, so never send it.
        data.removeIf(dataValue -> dataValue.id() == Mob.DATA_MOB_FLAGS_ID.id());

        if (!initial)
        {
            return;
        }
        data.add(SynchedEntityData.DataValue.create(Mannequin.DATA_PROFILE, ProfileUtils.createProfile(PROFILE_UUID, "FrozenAdventurer", SKIN_TEXTURE, SKIN_SIGNATURE)));
        data.add(SynchedEntityData.DataValue.create(Mannequin.DATA_DESCRIPTION, Optional.empty())); // Hide the "NPC" label
        data.add(SynchedEntityData.DataValue.create(Avatar.DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7F)); // All skin layers on
    }

    @Override
    protected void registerGoals()
    {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(0, new EatGoldenAppleGoal<>(this, 0.3f, 0.5f));
        this.goalSelector.addGoal(0, new MarkerPathfinder(this, 1.25f, 50, 200));
        this.goalSelector.addGoal(0, new WalterPassengerPathfinder(this, 1.25f, 50));

        this.goalSelector.addGoal(1, new FrozenAdventurerIceSprayGoal(this, 8, 30, ICE_SPRAY_DAMAGE, 300, 300));
        this.goalSelector.addGoal(2, new FrozenAdventurerMeleeGoal(this, 1.2, 5, 7, 20, 16));
        this.goalSelector.addGoal(2, new FrozenAdventurerBowGoal(this, 4, 20, 10, 20, 10, BOW_DAMAGE, 3.0f, 1.0f));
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
