package net.tritonmc.walterfinale.codec;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class ShieldBlockData {

    public static final Codec<ShieldBlockData> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Codec.INT.fieldOf("hits_blocked").forGetter(ShieldBlockData::getHitsBlocked),
                    Codec.INT.fieldOf("tick").forGetter(ShieldBlockData::getTick)
            ).apply(instance, ShieldBlockData::new)
    );

    private int hitsBlocked;
    private int tick;

    public ShieldBlockData()
    {
        this(0, 0);
    }

    public ShieldBlockData(int hitsBlocked, int tick)
    {
        this.hitsBlocked = hitsBlocked;
        this.tick = tick;
    }

    public ShieldBlockData incrementBlock()
    {
        this.hitsBlocked++;
        return this;
    }

    public ShieldBlockData decrementBlock()
    {
        this.hitsBlocked = Math.max(this.hitsBlocked - 1, 0);
        return this;
    }

    public ShieldBlockData resetHitsBlocked()
    {
        this.hitsBlocked = 0;
        return this;
    }

    public int getHitsBlocked()
    {
        return this.hitsBlocked;
    }

    public ShieldBlockData incrementTick()
    {
        if (this.hitsBlocked > 0)
        {
            this.tick++;
        }
        return this;
    }

    public ShieldBlockData resetTick()
    {
        this.tick = 0;
        return this;
    }

    public int getTick()
    {
        return this.tick;
    }
}
