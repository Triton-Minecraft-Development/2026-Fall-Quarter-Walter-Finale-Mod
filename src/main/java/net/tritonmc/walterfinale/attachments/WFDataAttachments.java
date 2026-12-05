package net.tritonmc.walterfinale.attachments;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.tritonmc.walterfinale.WalterFinale;
import net.tritonmc.walterfinale.codec.ShieldBlockData;

public class WFDataAttachments {

    public static final AttachmentType<ShieldBlockData> HITS_BLOCKED = AttachmentRegistry.create(
            WalterFinale.of("hits_blocked"), builder ->
                    builder.initializer(ShieldBlockData::new)
                            .copyOnDeath()
                            .persistent(ShieldBlockData.CODEC)
    );

    public static void init() {}
}
