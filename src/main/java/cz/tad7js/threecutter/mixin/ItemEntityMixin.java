package cz.tad7js.threecutter.mixin;

import cz.tad7js.threecutter.ThreeCutterClient;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void threecutter$pullDropsToPlayer(CallbackInfo ci) {
        ItemEntity item = (ItemEntity) (Object) this;
        if (!ThreeCutterClient.enabled || item.getWorld().isClient || item.isRemoved()) return;

        PlayerEntity player = item.getWorld().getClosestPlayer(item, 12.0);
        if (player == null || !player.isAlive()) return;

        Vec3d difference = player.getPos().add(0.0, 0.8, 0.0).subtract(item.getPos());
        double distance = difference.length();
        if (distance < 0.25) return;

        item.setPickupDelay(0);
        item.setVelocity(difference.normalize().multiply(Math.min(0.65, 0.18 + distance * 0.04)));
        item.velocityModified = true;
    }
}
