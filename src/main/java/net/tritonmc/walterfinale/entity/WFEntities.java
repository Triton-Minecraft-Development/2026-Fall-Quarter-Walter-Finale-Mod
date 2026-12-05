package net.tritonmc.walterfinale.entity;

import eu.pb4.polymer.core.api.entity.PolymerEntityUtils;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.tritonmc.walterfinale.WalterFinale;
import net.tritonmc.walterfinale.entity.enemy.IceWalker;
import net.tritonmc.walterfinale.entity.enemy.iceologer.Iceologer;
import net.tritonmc.walterfinale.entity.miniboss.frozenadventurer.FrozenAdventurer;
import net.tritonmc.walterfinale.entity.miniboss.frostbittenassassin.FrostbittenAssassin;

import java.util.HashMap;
import java.util.Map;

public final class WFEntities {

    private static final HashMap<EntityType<? extends LivingEntity>, AttributeSupplier.Builder> ATTRIBUTES = new HashMap<>();

    public static final ResourceKey<EntityType<?>> FROZEN_ADVENTURER_KEY = ResourceKey.create(
            Registries.ENTITY_TYPE, WalterFinale.of("frozen_adventurer")
    );

    public static final ResourceKey<EntityType<?>> ICE_WALKER_KEY = ResourceKey.create(
            Registries.ENTITY_TYPE, WalterFinale.of("ice_walker")
    );

    public static final ResourceKey<EntityType<?>> FROSTBITTEN_ASSASSIN_KEY = ResourceKey.create(
            Registries.ENTITY_TYPE, WalterFinale.of("frostbitten_assassin")
    );

    public static final ResourceKey<EntityType<?>> ICEOLOGER_KEY = ResourceKey.create(
            Registries.ENTITY_TYPE, WalterFinale.of("iceologer")
    );

    public static final EntityType<FrozenAdventurer> FROZEN_ADVENTURER = register(FROZEN_ADVENTURER_KEY,
            EntityType.Builder.of(FrozenAdventurer::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(8), FrozenAdventurer.createAttributes());

    public static final EntityType<IceWalker> ICE_WALKER = register(ICE_WALKER_KEY,
            EntityType.Builder.of(IceWalker::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(8), IceWalker.createAttributes());

    public static final EntityType<FrostbittenAssassin> FROSTBITTEN_ASSASSIN = register(FROSTBITTEN_ASSASSIN_KEY,
            EntityType.Builder.of(FrostbittenAssassin::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(8), FrostbittenAssassin.createAttributes());

    public static final EntityType<Iceologer> ICEOLOGER = register(ICEOLOGER_KEY,
            EntityType.Builder.of(Iceologer::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(8), Iceologer.createAttributes());

    private static <T extends LivingEntity> EntityType<T> register(ResourceKey<EntityType<?>> resourceKey, EntityType.Builder<T> value, AttributeSupplier.Builder attributes)
    {
        EntityType<T> entity = Registry.register(BuiltInRegistries.ENTITY_TYPE, resourceKey, value.build(resourceKey));
        ATTRIBUTES.put(entity, attributes);
        return entity;
    }

    public static void init()
    {
        for (Map.Entry<EntityType<? extends LivingEntity>, AttributeSupplier.Builder> entry : ATTRIBUTES.entrySet())
        {
            FabricDefaultAttributeRegistry.register(entry.getKey(), entry.getValue());
            PolymerEntityUtils.registerType(entry.getKey());
        }

    }

    public static HurtByTargetGoal createWalterHurtByTargetGoal(PathfinderMob mob)
    {
        return new HurtByTargetGoal(mob, SnowGolem.class, FrozenAdventurer.class, PolarBear.class, IceWalker.class, FrostbittenAssassin.class, Iceologer.class)
                .setAlertOthers(SnowGolem.class, FrozenAdventurer.class, PolarBear.class, IceWalker.class, FrostbittenAssassin.class, Iceologer.class);
    }
}
