package net.tritonmc.walterfinale.damagetypes;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.tritonmc.walterfinale.WalterFinale;

public class WFDamageTypes {

    public static final ResourceKey<DamageType> ICE_SPRAY_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, WalterFinale.of("ice_spray_magic"));
    public static final ResourceKey<DamageType> FROZEN_AURA_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, WalterFinale.of("frozen_aura_magic"));
    public static final ResourceKey<DamageType> FROSTBITTEN_ASSASSIN_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, WalterFinale.of("frostbitten_assassin_damage"));

    public static DamageSource getDamageSource(ResourceKey<DamageType> damageTypeResourceKey, ServerLevel serverLevel)
    {
        return new DamageSource(
                serverLevel.registryAccess()
                        .lookupOrThrow(Registries.DAMAGE_TYPE)
                        .get(damageTypeResourceKey.identifier()).orElseThrow()
        );
    }

    public static DamageSource getDamageSource(ResourceKey<DamageType> damageTypeResourceKey, ServerLevel serverLevel, LivingEntity attacker)
    {
        return new DamageSource(
                serverLevel.registryAccess()
                        .lookupOrThrow(Registries.DAMAGE_TYPE)
                        .getOrThrow(damageTypeResourceKey),
                attacker,
                attacker
        );
    }

    public static DamageSource getDamageSource(ResourceKey<DamageType> damageTypeResourceKey, ServerLevel serverLevel, LivingEntity directEntity, LivingEntity attacker)
    {
        return new DamageSource(
                serverLevel.registryAccess()
                        .lookupOrThrow(Registries.DAMAGE_TYPE)
                        .getOrThrow(damageTypeResourceKey),
                directEntity,
                attacker
        );
    }

    public static DamageSource getDamageSource(ResourceKey<DamageType> damageTypeResourceKey, ServerLevel serverLevel, Vec3 originPos)
    {
        return new DamageSource(
                serverLevel.registryAccess()
                        .lookupOrThrow(Registries.DAMAGE_TYPE)
                        .get(damageTypeResourceKey.identifier()).orElseThrow(),
                originPos
        );
    }

    public static void init() {}
}
