package net.tritonmc.walterfinale.mixin;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.tritonmc.walterfinale.WalterFinale;
import net.tritonmc.walterfinale.attachments.WFDataAttachments;
import net.tritonmc.walterfinale.codec.ShieldBlockData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {

    @Unique
    private static final int BLOCK_REGEN_INTERVAL_TICKS = 60;

    @Unique
    private static final Component SHIELD_DISABLED = Component.literal("Shield Disabled!").withStyle(ChatFormatting.RED);

    @Unique
    private static Component createActionBar(int blocksRemaining)
    {
        return Component.literal(ChatFormatting.GREEN + "Blocks Remaining: " + ChatFormatting.YELLOW + blocksRemaining);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void tick(CallbackInfo ci)
    {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (!WalterFinale.isFinaleDimension(player.level()))
        {
            return;
        }
        ShieldBlockData shieldBlockData = player.getAttachedOrCreate(WFDataAttachments.HITS_BLOCKED);
        if (shieldBlockData.getHitsBlocked() > 0 && !player.isBlocking())
        {
            player.modifyAttached(WFDataAttachments.HITS_BLOCKED, ShieldBlockData::incrementTick);
            int ticks = player.getAttachedOrCreate(WFDataAttachments.HITS_BLOCKED).getTick();
            if (ticks % BLOCK_REGEN_INTERVAL_TICKS == 0)
            {
                player.modifyAttached(WFDataAttachments.HITS_BLOCKED, ShieldBlockData::decrementBlock);
            }
        }
        else
        {
            player.modifyAttached(WFDataAttachments.HITS_BLOCKED, ShieldBlockData::resetTick);
        }
        if (player.getCooldowns().isOnCooldown(new ItemStack(Items.SHIELD)))
        {
            player.sendSystemMessage(SHIELD_DISABLED, true);
            return;
        }
        player.sendSystemMessage(createActionBar(WalterFinale.MAX_HITS_BLOCKED - shieldBlockData.getHitsBlocked()), true);
    }
}
