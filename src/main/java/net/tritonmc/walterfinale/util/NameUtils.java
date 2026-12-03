package net.tritonmc.walterfinale.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.tritonmc.walterfinale.entity.NamedEntity;

import java.text.DecimalFormat;
import java.util.Optional;
import java.util.Set;

/**
 * Name Utilities for mobs/entities outside the workspace. This is mainly for mobs spawned from a datapack/commands
 * that are intended to have specialized name tags displayed above them.
 * <p>
 *     The specialized name tag MUST start with the prefix {@code name+}. It can contain any of the formatting characters
 *     that start with {@code §} (Unicode: \\u00A7), which will automatically be parsed for the name. The entity's current health and max
 *     health will also be displayed and updated accordingly.
 * </p>
 * <p>
 *     Call {@code updateName(Entity)} to update the name tag of the entity. Does not work on {@linkplain NamedEntity pre-named entities}
 * </p>
 * @see ChatFormatting
 */
public class NameUtils {

    private static final String NAME_TAG_PREFIX = "name+";
    public static final DecimalFormat HEALTH_FORMAT = new DecimalFormat("0.00");

    public static void updateName(Entity entity)
    {
        if (entity instanceof LivingEntity livingEntity && !(entity instanceof NamedEntity<?>))
        {
            Optional<Component> nameTag = NameUtils.updateName(livingEntity);
            if (nameTag.isEmpty())
            {
                return;
            }
            livingEntity.setCustomName(nameTag.get());
            livingEntity.setCustomNameVisible(!livingEntity.hasEffect(MobEffects.INVISIBILITY));
        }
    }

    private static Optional<Component> updateName(LivingEntity entity)
    {
        float maxHealth = entity.getMaxHealth();
        float currentHealth = entity.getHealth();

        Component health = Component.literal(ChatFormatting.WHITE + " (" + ChatFormatting.YELLOW + NameUtils.HEALTH_FORMAT.format(currentHealth) + ChatFormatting.WHITE + "/" + ChatFormatting.GREEN + NameUtils.HEALTH_FORMAT.format(maxHealth) + ChatFormatting.RED + " ❤" + ChatFormatting.WHITE + ")");

        Optional<Component> parsedName = parseNameTags(entity);
        return parsedName.map(component -> Component.empty().append(component).append(health));
    }

    private static Optional<Component> parseNameTags(LivingEntity entity)
    {
        if (entity instanceof NamedEntity<?>)
        {
            return Optional.empty();
        }
        Set<String> names = entity.entityTags();
        String name = getNameString(names);
        if (name.isEmpty())
        {
            return Optional.empty();
        }
        return Optional.of(Component.literal(name));
    }

    private static String getNameString(Set<String> tags)
    {
        for (String tag : tags)
        {
            if (!tag.startsWith(NAME_TAG_PREFIX))
            {
                continue;
            }
            String name = tag.split(NAME_TAG_PREFIX)[1].replace("+", "");
            if (name.isEmpty())
            {
                return "";
            }

            char[] chars = name.toCharArray();
            boolean capitalizeNext = true;

            for (int i = 0; i < chars.length; i++)
            {
                if (chars[i] == '_' || chars[Math.max(i - 1, 0)] == ChatFormatting.PREFIX_CODE)
                {
                    capitalizeNext = true;
                } else if (capitalizeNext)
                {
                    chars[i] = Character.toUpperCase(chars[i]);
                    capitalizeNext = false;
                } else {
                    // Optional: lowercase the rest of the word (e.g., "hELLO" -> "Hello")
                    chars[i] = Character.toLowerCase(chars[i]);
                }
            }
            name = new String(chars).replace("_", " ");
            return name;
        }
        return "";
    }

}
