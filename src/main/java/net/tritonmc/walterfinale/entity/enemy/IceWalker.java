package net.tritonmc.walterfinale.entity.enemy;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.tritonmc.walterfinale.entity.NamedEntity;
import net.tritonmc.walterfinale.entity.WFEntities;
import net.tritonmc.walterfinale.entity.pathfind.MarkerPathfinder;
import net.tritonmc.walterfinale.entity.pathfind.WalterPassengerPathfinder;
import net.tritonmc.walterfinale.util.ItemUtils;
import net.tritonmc.walterfinale.util.ProfileUtils;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class IceWalker extends Monster implements PolymerEntity, NamedEntity<IceWalker> {

    private static final Component IMMUNITY_WARNING = Component.literal("Ice Walkers can only be damaged with a pickaxe!").withStyle(ChatFormatting.RED);

    private static final String SKIN_TEXTURE = "ewogICJ0aW1lc3RhbXAiIDogMTYyMjI3NDE3ODYyMiwKICAicHJvZmlsZUlkIiA6ICI3ZGEyYWIzYTkzY2E0OGVlODMwNDhhZmMzYjgwZTY4ZSIsCiAgInByb2ZpbGVOYW1lIiA6ICJHb2xkYXBmZWwiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYjJiMTJhODE0Y2VkOGFmMDJjZGRmMjlhMzdlN2YzMDExZTQzMGU4YTE4YjM4YjcwNmYyN2M2YmQzMTY1MGI2NSIKICAgIH0KICB9Cn0=";
    private static final String SKIN_SIGNATURE = "qKNGlLZ5ACw2YH18QP7VXjloCM1Zz6ruOwUJ1ZMV7tm5JESAubaOl6h8zjDAyvjjMs9Rh97HkWHHFkVh4zxjNedZ28XMp/i/W+6hnEhU4EzygcVfXa9k+KCL5j2ePJxIj63mFiR5i56jAMRq/E2RaPP2rI/GRL3tjDDX/BieFi0z5Y5g6mmBz1LPciMwKpsrL2Jl0d/TIukm/cEDMHtaE2m/qiv/PIcRkdWqgi+xWdUmBpFE1HITVGi8hy2U6nfZWl5OaiY0gOO8ovpQTcifkRMetDR3ERx/GSU2+kim4olE45GC9rNVURpukWbhex/SGKSZ/LtBIAr7VXP5ejMdp9ZbaRwYfgPIm5ZYWY6ba+O3Xj0NRsiaQknWLKC+Qv6CFAfDWhVoGSZj2y9urXFbsVcTpmPYnmLjxmnO+wl752SL0S5MMrNmpYh28Gh9DBXpoqT1bofFDjGGrkOfj8UGBFhiuW8h1LuU72qqiuotKct6CZqBzl9dx43Hn+lHRr6qmpZgexi+nZRtW8mZgZwkeJJ1cowQO9Vr+pILJhcHcZbheAldHz8wFU5NdJpesQy59kzem4O2PMxj2adBFKKAIG6qz7kzkjZwwd0vlr4UdZBMzdk1U7HlQNSCOP47grykewDgFUIIdisuV7M9QG4YKLRaLLUgc30Mfc2n/v3oToc=";
    private static final UUID PROFILE_UUID = UUID.fromString("17789cc0-f98d-4edd-9db8-155ce6cc4dc6");
    private static final int ARMOR_COLOR = 0x03FCF8;

    private static final int FREEZE_DURATION_TICKS = 100;
    private static final String TAG_INITIALIZED = "walter_finale_initialized";

    private boolean initialized;

    public static AttributeSupplier.Builder createAttributes()
    {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 15)
                .add(Attributes.ATTACK_DAMAGE, 2)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 4);
    }

    public IceWalker(EntityType<? extends IceWalker> type, Level level)
    {
        super(type, level);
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
        data.add(SynchedEntityData.DataValue.create(Mannequin.DATA_PROFILE, ProfileUtils.createProfile(PROFILE_UUID, "IceWalker", SKIN_TEXTURE, SKIN_SIGNATURE)));
        data.add(SynchedEntityData.DataValue.create(Mannequin.DATA_DESCRIPTION, Optional.empty())); // Hide the "NPC" label
        data.add(SynchedEntityData.DataValue.create(Avatar.DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7F)); // All skin layers on
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty)
    {
        this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Blocks.PACKED_ICE));
        this.setItemSlot(EquipmentSlot.CHEST, ItemUtils.dyed(Items.LEATHER_CHESTPLATE, ARMOR_COLOR, true));
        this.setItemSlot(EquipmentSlot.LEGS, ItemUtils.dyed(Items.LEATHER_LEGGINGS, ARMOR_COLOR, true));
        this.setItemSlot(EquipmentSlot.FEET, ItemUtils.dyed(Items.LEATHER_BOOTS, ARMOR_COLOR, true));

        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));

        for (EquipmentSlot slot : EquipmentSlot.values())
        {
            this.setDropChance(slot, 0.0f);
        }
    }

    @Override
    protected void registerGoals()
    {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(0, new MarkerPathfinder(this, 1.25f, 50, 150));
        this.goalSelector.addGoal(0, new WalterPassengerPathfinder(this, 1.25f, 50));

        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25f, true));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, ServerPlayer.class, 8.0f));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, WFEntities.createWalterHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, ServerPlayer.class, false));
    }

    @Override
    public Component getBaseName()
    {
        return Component.literal("Ice Walker").withStyle(ChatFormatting.RED);
    }

    @Override
    public IceWalker getInstance()
    {
        return this;
    }

    @Override
    public boolean canFreeze()
    {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source)
    {
        return SoundEvents.GLASS_BREAK;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage)
    {
        switch (source.getEntity())
        {
            case null ->
            {
                if (damage <= 0)
                {
                    level.playSound(null, this, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0f, 1.0f);
                }
                return super.hurtServer(level, source, damage);
            }
            case ServerPlayer player ->
            {
                boolean canHurt = player.getMainHandItem().is(ItemTags.PICKAXES);
                if (!canHurt)
                {
                    level.playSound(null, this, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0f, 1.0f);
                    player.sendSystemMessage(IMMUNITY_WARNING);
                    return false;
                }
                // Efficiency will behave like sharpness
                int efficiencyLevel = ItemUtils.getEnchantmentLevel(player.getMainHandItem(), Enchantments.EFFICIENCY, level);
                return super.hurtServer(level, source, damage + 0.5f * (efficiencyLevel + 1));
            }
            case AbstractHurtingProjectile projectile ->
            {
                if (projectile.getOwner() instanceof ServerPlayer player)
                {
                    level.playSound(null, this, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0f, 1.0f);
                    player.sendSystemMessage(IMMUNITY_WARNING);
                }
            }
            default ->
            {
            }
        }
        return false;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target)
    {
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt)
        {
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), FREEZE_DURATION_TICKS));
        }
        return hurt;
    }
}
