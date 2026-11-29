package net.tritonmc.walterfinale.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

import java.text.DecimalFormat;

public interface NamedEntity<T extends LivingEntity> {

    DecimalFormat HEALTH_FORMAT = new DecimalFormat("0.00");

    Component getBaseName();

    T getInstance();

    default Component updateName()
    {
        float maxHealth = this.getInstance().getMaxHealth();
        float currentHealth = this.getInstance().getHealth();

        Component health = Component.literal(ChatFormatting.WHITE + " (" + ChatFormatting.YELLOW + HEALTH_FORMAT.format(currentHealth) + ChatFormatting.WHITE + "/" + ChatFormatting.GREEN + HEALTH_FORMAT.format(maxHealth) + ChatFormatting.WHITE + ") " + ChatFormatting.RED + "❤");

        return Component.empty().append(this.getBaseName()).append(health);
    }


}
