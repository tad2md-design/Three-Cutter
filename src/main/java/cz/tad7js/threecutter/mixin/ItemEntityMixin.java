package cz.tad7js.threecutter.mixin;

import cz.tad7js.threecutter.ThreeCutterClient;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void threecutter$attractDrops(CallbackInfo ci) {
        ItemEntity item = (ItemEntity) (Object) this;
        if (item.level().isClientSide() || !ThreeCutterClient.enabled || item.isRemoved()) {
            return;
        }

        Player player = item.level().getNearestPlayer(item, 12.0);
        if (player == null || !player.isAlive()) {
            return;
        }

        Vec3 target = player.position().add(0.0, 0.8, 0.0);
        Vec3 difference = target.subtract(item.position());
        double distance = difference.length();
        item.setPickUpDelay(0);
        if (distance > 0.35) {
            double speed = Math.min(0.65, 0.16 + distance * 0.045);
            item.setDeltaMovement(difference.normalize().scale(speed));
            item.hurtMarked = true;
        }
    }
}
