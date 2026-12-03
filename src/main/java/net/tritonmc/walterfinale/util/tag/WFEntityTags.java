package net.tritonmc.walterfinale.util.tag;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.tritonmc.walterfinale.WalterFinale;

public class WFEntityTags {

    /**
     * TagKey for Walter mob entities added by this mod.
     * <p>
     *     Because the Walter mobs added by this mod already have the necessary
     *     pathfinders for the finale event, and they have no involvement in
     *     the {@linkplain net.tritonmc.walterfinale.entity.GoalRegistry Walter mob goal registry},
     *     this tag prevents these mobs receiving pathfinders they already have.
     * </p>
     */
    public static TagKey<EntityType<?>> WALTER_MOB = create("walter_mob");

    private static TagKey<EntityType<?>> create(final String name)
    {
        return TagKey.create(Registries.ENTITY_TYPE, WalterFinale.of(name));
    }
}
