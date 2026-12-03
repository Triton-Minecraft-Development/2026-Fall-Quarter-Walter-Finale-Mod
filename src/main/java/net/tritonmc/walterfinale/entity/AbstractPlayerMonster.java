package net.tritonmc.walterfinale.entity;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.tritonmc.walterfinale.util.ProfileUtils;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Class that represents all {@linkplain Mannequin player-based} monsters.
 * Player monsters require 4 values for their skin:
 * <li>Skin value (String)</li>
 * <li>Skin signature (String)</li>
 * <li>name (String; can be basically anything)</li>
 * <li>profile UUID (UUID)</li>
 * @param <T>
 * @see <a href="https://mineskin.org/">MineSkin - generate the Skin Value and Signature here for your desired skin</a>
 */
public abstract class AbstractPlayerMonster<T extends AbstractPlayerMonster<T>>  extends Monster implements PolymerEntity, NamedEntity<T> {

    private static final String TAG_INITIALIZED = "walter_finale_initialized";

    private boolean initialized;

    protected AbstractPlayerMonster(EntityType<? extends T> type, Level level)
    {
        super(type, level);
    }

    protected abstract String skinValue();
    protected abstract String skinSignature();
    protected abstract String name();
    protected abstract UUID profileUUID();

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
        this.setCustomNameVisible(!this.hasEffect(MobEffects.INVISIBILITY));

        // Since the server is lying to the client about this entity, we must manually
        // set its max health as well.
        // Mannequins by default have 20 health, so not doing this will make client-side
        // entity health viewers think the mob has 20 health, when it actually has 100.
        AttributeInstance instance = this.getAttribute(Attributes.MAX_HEALTH);
        if (instance != null)
        {
            instance.setBaseValue(this.getAttributeBaseValue(Attributes.MAX_HEALTH));
        }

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
        data.add(SynchedEntityData.DataValue.create(Mannequin.DATA_PROFILE, ProfileUtils.createProfile(this.profileUUID(), this.name(), this.skinValue(), this.skinSignature())));
        data.add(SynchedEntityData.DataValue.create(Mannequin.DATA_DESCRIPTION, Optional.empty())); // Hide the "NPC" label
        data.add(SynchedEntityData.DataValue.create(Avatar.DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7F)); // All skin layers on
    }

    protected boolean isInitialized()
    {
        return this.initialized;
    }
}
