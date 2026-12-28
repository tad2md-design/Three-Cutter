package cz.tad7js.threecutter.mixin;

import cz.tad7js.threecutter.ThreeCutterClient;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockState.class)
public abstract class BlockStateMixin {
    @Inject(method = "calcBlockBreakingDelta", at = @At("RETURN"), cancellable = true)
    private void threecutter$instantLogs(PlayerEntity player, BlockView world, BlockPos pos,
                                         CallbackInfoReturnable<Float> cir) {
        if (ThreeCutterClient.enabled && ((BlockState) (Object) this).isIn(BlockTags.LOGS)) {
            cir.setReturnValue(1.0F);
        }
    }
}
