package net.tritonmc.walterfinale.entity.spell;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.tritonmc.walterfinale.WalterFinale;
import net.tritonmc.walterfinale.util.tag.WFEntityTags;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Owns every active {@link IceSpikeAttack} and the block display entities that make up their spikes.
 * <p>
 *     Spike lifetimes are ticked here, independently of the mob that cast them. If the caster dies,
 *     is discarded, or is unloaded mid-attack, the attack still runs to completion and its block
 *     displays are still discarded.
 * </p>
 * <p>
 *     Spike block displays are tagged with {@link #ICE_SPIKE_TAG}. Spikes only ever exist as freshly spawned
 *     entities, so any tagged display being loaded from disk (e.g. one saved when its chunk unloaded mid-attack)
 *     is a leftover and is refused before it enters the world. All active spikes are also discarded when the
 *     server stops, so they are never saved with the world in the first place.
 * </p>
 */
public final class IceSpikeManager {

    /**
     * Entity tag applied to every block display that is part of an ice spike
     */
    public static final String ICE_SPIKE_TAG = WalterFinale.MOD_ID + "_ice_spike";

    private static final List<IceSpikeAttack> ACTIVE_ATTACKS = new ArrayList<>();

    private IceSpikeManager() {}

    public static void init()
    {
        ServerTickEvents.END_LEVEL_TICK.register(IceSpikeManager::tickLevel);
        ServerEntityEvents.ALLOW_LOAD.register(IceSpikeManager::allowLoad);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> IceSpikeManager.discardAll());
    }

    /**
     * Begins ticking an attack. Its spikes will erupt according to their delays and be discarded once the attack ends.
     */
    public static void start(IceSpikeAttack attack)
    {
        ACTIVE_ATTACKS.add(attack);
    }

    /**
     * Whether the given entity can be targeted or affected by ice spikes (and other Iceologer spells).
     * Mobs tagged with the {@value WalterFinale#MOD_ID} entity tag, or whose type is in {@link WFEntityTags#WALTER_MOB},
     * are never affected. Neither are creative/spectator players, or the caster itself.
     */
    public static boolean canAffect(Entity target, @Nullable Entity caster)
    {
        if (!(target instanceof LivingEntity living) || !living.isAlive() || target == caster)
        {
            return false;
        }
        if (target.isSpectator() || (target instanceof Player player && player.isCreative()))
        {
            return false;
        }
        return !target.entityTags().contains(WalterFinale.MOD_ID) && !target.is(WFEntityTags.WALTER_MOB);
    }

    private static void tickLevel(ServerLevel level)
    {
        if (ACTIVE_ATTACKS.isEmpty())
        {
            return;
        }
        // Iterate over a snapshot so attacks started as a side effect of a tick cannot cause a CME
        for (IceSpikeAttack attack : List.copyOf(ACTIVE_ATTACKS))
        {
            if (attack.level() != level)
            {
                continue;
            }
            if (attack.tick())
            {
                attack.discardAll();
                ACTIVE_ATTACKS.remove(attack);
            }
        }
    }

    /**
     * Refuses leftover spike displays that were saved to disk mid-attack.
     */
    private static boolean allowLoad(Entity entity, ServerLevel level, EntitySpawnReason spawnReason, boolean isLoadedFromDisk)
    {
        return !(isLoadedFromDisk && entity instanceof Display.BlockDisplay && entity.entityTags().contains(ICE_SPIKE_TAG));
    }

    private static void discardAll()
    {
        for (IceSpikeAttack attack : ACTIVE_ATTACKS)
        {
            attack.discardAll();
        }
        ACTIVE_ATTACKS.clear();
    }
}
