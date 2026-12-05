package net.tritonmc.walterfinale;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tritonmc.walterfinale.attachments.WFDataAttachments;
import net.tritonmc.walterfinale.command.WaveMarkerCommand;
import net.tritonmc.walterfinale.damagetypes.WFDamageTypes;
import net.tritonmc.walterfinale.entity.GoalRegistry;
import net.tritonmc.walterfinale.entity.WFEntities;
import net.tritonmc.walterfinale.events.WalterEventHandler;
import net.tritonmc.walterfinale.entity.miniboss.frostbittenassassin.FrostbittenAssassin;
import net.tritonmc.walterfinale.entity.spell.IceSpikeManager;

import java.util.List;
import java.util.function.Predicate;

public class WalterFinale implements ModInitializer {

    public static final String MOD_ID = "walter_finale";

    public static final Identifier FINALE_DIMENSION_ID = Identifier.fromNamespaceAndPath("finale", "event");

    public static final int MAX_HITS_BLOCKED = 5;

    public static Identifier of(String path)
    {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static boolean isFinaleDimension(ServerLevel level)
    {
        return level.dimension().identifier().equals(FINALE_DIMENSION_ID);
    }

    public static <T extends Entity> List<T> getEntitiesInRadius(ServerLevel level, Class<T> clazz, Vec3 center, double radius)
    {
        AABB searchArea = new AABB(center.x - radius / 2, center.y - radius / 2, center.z - radius / 2, center.x + radius / 2, center.y + radius / 2, center.z + radius / 2);
        return level.getEntitiesOfClass(clazz, searchArea, isWithinRadius(center, radius));
    }

    public static List<Entity> getEntitiesInRadius(Entity center, double radius)
    {
        return getEntitiesInRadius(center, Entity.class, radius);
    }

    public static <T extends Entity> List<T> getEntitiesInRadius(Entity center, Class<T> type, double radius)
    {
        AABB searchArea = center.getBoundingBox().inflate(radius);
        return center.level().getEntitiesOfClass(type, searchArea, isWithinRadius(center, radius));
    }

    private static Predicate<Entity> isWithinRadius(Entity center, double radius)
    {
        double radiusSqr = radius * radius;
        return target -> target != center && target.distanceToSqr(center) <= radiusSqr;
    }

    private static Predicate<Entity> isWithinRadius(Vec3 center, double radius)
    {
        double radiusSqr = radius * radius;
        return target -> target.position().distanceTo(center) <= radiusSqr;
    }

    public static BlockPos toBlockPos(Vec3 v)
    {
        return new BlockPos((int) v.x, (int) v.y, (int) v.z);
    }

    @Override
    public void onInitialize()
    {
        WFDataAttachments.init();
        GoalRegistry.init();
        WFEntities.init();
        WFDamageTypes.init();
        FrostbittenAssassin.initEvents();
        IceSpikeManager.init();
        new WalterEventHandler();
        new WaveMarkerCommand();
    }
}
