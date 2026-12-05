package net.tritonmc.walterfinale.entity.enemy.iceologer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.level.Level;
import net.tritonmc.walterfinale.entity.AbstractPlayerMonster;
import net.tritonmc.walterfinale.entity.WFEntities;
import net.tritonmc.walterfinale.entity.pathfind.MarkerPathfinder;
import net.tritonmc.walterfinale.entity.pathfind.WalterPassengerPathfinder;

import java.util.UUID;

public class Iceologer extends AbstractPlayerMonster<Iceologer> {

    private static final String SKIN_TEXTURE = "ewogICJ0aW1lc3RhbXAiIDogMTYxNTMzMjMwNTkyMCwKICAicHJvZmlsZUlkIiA6ICI1NjY3NWIyMjMyZjA0ZWUwODkxNzllOWM5MjA2Y2ZlOCIsCiAgInByb2ZpbGVOYW1lIiA6ICJUaGVJbmRyYSIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS8zNmIzZjljNmFkYzBlOGZlYzUxZjY0OWJlZTA1ODExZmEyNzUwZThlM2Q0ODdlZDE2ODY0MzhkODc4NjI5ZmVkIgogICAgfQogIH0KfQ==";
    private static final String SKIN_SIGNATURE = "Eb5dpS6J9vb2Yoc1teZ2Ht22lylFy/pM91eQ3+4wHj+Y9qOsM6XiD2k6pYxCspdHhG35wHVsA9Kh3ahMY69ZnWUYbfucL/y8tpH9PeADyTjAsl/z2TKuFnp0pZf3kpMLeGyh4k3aX4ySSXlcS2w5KKx+gRyQllBo5huhm4xPGb7o2m9VoN4sr13Nr8L/VC71yFJEsS3BiCME1JsxrcAFVhwAOYNmp78Z2D9kB07oPArPsGzG64g+Nf35rP7pGMIA3zoRkc2uHaEZoLLUuTHuhDbUbvrl7clk+OcYrtQ5X/0Yz6kdIC6iPMzZc1meU0EoY1+fe2WwdKXXOJtJqA3FhwXKFbh0mwGMUx8l75xuBDHrR0tk7Fg13gZJqe6L66d/JOC+9fUwtkiTTW8A4GpzlonACqI2p+D5d2YEzDtTNkZHDoH0o5GWQKLvy+MPZraHeqCJqjvuax4ASajcPvMoi3kP0nftfFmWcg86Jq3hcgHax9CTSP5Nij7Ymd2/7/z9+nmAD021Hwn7xXQUfUfSR/kfTbsrGqC9nJ5fTRbpRRrj1qkRoRzxvoMnU7Rf+OwRJMXJtJlgMSPQHIzoFZBv1/30DcINSqiOO9JhhhTgef6Y/zNv4VlLH3CRwNhS1vaFB/JcFKiT50iEytO6Zq/k8wsmEgBrDxac4Nea5hf9bgg=";
    private static final UUID PROFILE_UUID = UUID.fromString("9a562c2d-ad53-4c39-ace4-23a634b9acce");

    private static final int MAX_SUMMON_COOLDOWN = 200;

    public static AttributeSupplier.Builder createAttributes()
    {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, MarkerPathfinder.DEFAULT_TARGET_DISTANCE_THRESHOLD)
                .add(Attributes.KNOCKBACK_RESISTANCE, 2);
    }

    public Iceologer(EntityType<? extends Iceologer> type, Level level)
    {
        super(type, level);
    }

    @Override
    protected void registerGoals()
    {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(0, new MarkerPathfinder(this, 1.25));
        this.goalSelector.addGoal(0, new WalterPassengerPathfinder(this, 1.25f, MarkerPathfinder.DEFAULT_TARGET_DISTANCE_THRESHOLD));

        this.goalSelector.addGoal(1, new IceologerIceSpikeGoal(this, 30, 8.0f, 100));
        this.goalSelector.addGoal(1, new IceologerSummonGoal(this, 30, MAX_SUMMON_COOLDOWN));
        this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, ServerPlayer.class, 8.0f, 0.6f, 1.0f));

        this.goalSelector.addGoal(8, new RandomStrollGoal(this, 0.6f));
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, ServerPlayer.class, 3.0f, 1.0f));
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0f));

        this.targetSelector.addGoal(1, WFEntities.createWalterHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, ServerPlayer.class, true).setUnseenMemoryTicks(300));
    }

    @Override
    protected String skinValue()
    {
        return SKIN_TEXTURE;
    }

    @Override
    protected String skinSignature()
    {
        return SKIN_SIGNATURE;
    }

    @Override
    protected String name()
    {
        return "Iceologer";
    }

    @Override
    protected UUID profileUUID()
    {
        return PROFILE_UUID;
    }

    @Override
    public Component getBaseName()
    {
        return Component.literal("Iceologer").withStyle(ChatFormatting.RED);
    }

    @Override
    public Iceologer getInstance()
    {
        return this;
    }
}
