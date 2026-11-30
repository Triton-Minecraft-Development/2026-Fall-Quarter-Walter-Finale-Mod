package net.tritonmc.walterfinale.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.tritonmc.walterfinale.damagetypes.WFDamageTypes;
import net.tritonmc.walterfinale.entity.NamedEntity;
import net.tritonmc.walterfinale.util.NameUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void hurtServer(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir)
    {
        if (!cir.getReturnValue() || cir.isCancelled())
        {
            return;
        }
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!(entity instanceof NamedEntity<?> namedEntity))
        {
            NameUtils.updateName(entity);
            return;
        }
        entity.setCustomName(namedEntity.updateName());
        entity.setCustomNameVisible(true);
    }

    @Inject(method = "heal", at = @At("TAIL"))
    private void heal(float heal, CallbackInfo ci)
    {
        if (ci.isCancelled())
        {
            return;
        }
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!(entity instanceof NamedEntity<?> namedEntity))
        {
            NameUtils.updateName(entity);
            return;
        }
        entity.setCustomName(namedEntity.updateName());
        entity.setCustomNameVisible(true);
    }

    /**
     * Since {@code bypasses_armor} also inherits {@code bypasses_shield}, this allows the {@linkplain WFDamageTypes#ICE_SPRAY_MAGIC ice spray magic}
     * to bypass armor without bypassing the shield.
     */
    @Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), cancellable = true)
    private void getDamageAfterArmorAbsorb(DamageSource damageSource, float damage, CallbackInfoReturnable<Float> cir)
    {
        if (damageSource.is(WFDamageTypes.ICE_SPRAY_MAGIC))
        {
            cir.setReturnValue(damage);
        }
    }

    /**
     * Fraction of enchantment protection that is lost against the ice magic damage types
     * ({@code 0.7} = enchantments are 70% less effective).
     */
    @Unique
    private static final float ICE_MAGIC_ENCHANTMENT_PENALTY = 0.7f;

    /**
     * Reduces the enchantment protection value (e.g. from Protection) by {@link #ICE_MAGIC_ENCHANTMENT_PENALTY}
     * when taking {@linkplain WFDamageTypes#ICE_SPRAY_MAGIC ice spray magic} or
     * {@linkplain WFDamageTypes#FROZEN_AURA_MAGIC frozen aura magic} damage. Enchantments still apply, just weaker.
     */
    @ModifyExpressionValue(
            method = "getDamageAfterMagicAbsorb",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getDamageProtection(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;)F"
            )
    )
    private float reduceEnchantmentProtectionForIceMagic(float enchantmentProtection, DamageSource damageSource, float damage)
    {
        if (damageSource.is(WFDamageTypes.ICE_SPRAY_MAGIC) || damageSource.is(WFDamageTypes.FROZEN_AURA_MAGIC))
        {
            return enchantmentProtection * (1.0f - ICE_MAGIC_ENCHANTMENT_PENALTY);
        }
        return enchantmentProtection;
    }


}
