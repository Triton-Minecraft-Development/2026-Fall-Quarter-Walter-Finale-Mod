package net.tritonmc.walterfinale.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.tritonmc.walterfinale.util.NameUtils;

import java.text.DecimalFormat;

public interface NamedEntity<T extends LivingEntity> {

    Component getBaseName();

    T getInstance();

    default Component updateName()
    {
        float maxHealth = this.getInstance().getMaxHealth();
        float currentHealth = this.getInstance().getHealth();

        Component health = Component.literal(ChatFormatting.WHITE + " (" + ChatFormatting.YELLOW + NameUtils.HEALTH_FORMAT.format(currentHealth) + ChatFormatting.WHITE + "/" + ChatFormatting.GREEN + NameUtils.HEALTH_FORMAT.format(maxHealth) + ChatFormatting.RED + " ❤" + ChatFormatting.WHITE + ")");

        return Component.empty().append(this.getBaseName()).append(health);
    }


}
