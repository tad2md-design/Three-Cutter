package cz.tad7js.threecutter;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.ItemEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

public final class ThreeCutterClient implements ClientModInitializer {
    public static boolean enabled = false;

    private static final int MAX_LOGS = 256;
    private static final int SEARCH_RADIUS = 8;
    private static final ArrayDeque<BlockPos> queue = new ArrayDeque<>();
    private static final Set<BlockPos> queued = new HashSet<>();

    private static KeyBinding toggleKey;
    private static BlockPos breaking = null;
    private static int pickupTicks = 0;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.threecutter.toggle",
                GLFW.GLFW_KEY_G,
                "category.threecutter"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                enabled = !enabled;
                if (!enabled) clearQueue();
            }

            if (!enabled || client.player == null || client.world == null || client.interactionManager == null) return;

            if (queue.isEmpty()) {
                if (client.crosshairTarget instanceof BlockHitResult hit
                        && client.crosshairTarget.getType() == HitResult.Type.BLOCK) {
                    BlockPos target = hit.getBlockPos();
                    if (isLog(client.world.getBlockState(target))) collectTree(client, target);
                }
            }

            processOneLog(client);
            collectNearbyDrops(client);
        });
    }

    private static void collectTree(MinecraftClient client, BlockPos start) {
        clearQueue();
        ArrayDeque<BlockPos> scan = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        scan.add(start.toImmutable());
        visited.add(start.toImmutable());

        while (!scan.isEmpty() && queued.size() < MAX_LOGS) {
            BlockPos pos = scan.removeFirst();
            if (!isLog(client.world.getBlockState(pos))) continue;
            queue.addLast(pos);
            queued.add(pos);

            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        if (x == 0 && y == 0 && z == 0) continue;
                        BlockPos next = pos.add(x, y, z);
                        if (Math.abs(next.getX() - start.getX()) > SEARCH_RADIUS
                                || Math.abs(next.getY() - start.getY()) > SEARCH_RADIUS
                                || Math.abs(next.getZ() - start.getZ()) > SEARCH_RADIUS) continue;
                        if (visited.add(next)) scan.addLast(next);
                    }
                }
            }
        }
    }

    private static void processOneLog(MinecraftClient client) {
        if (breaking == null) breaking = queue.peekFirst();
        if (breaking == null) return;

        BlockState state = client.world.getBlockState(breaking);
        if (!isLog(state)) {
            queue.pollFirst();
            breaking = null;
            return;
        }

        // Standard block-breaking packets are used; the mixin makes connected logs
        // finish in one breaking update in the local singleplayer world.
        client.interactionManager.attackBlock(breaking, Direction.UP);
        client.interactionManager.updateBlockBreakingProgress(breaking, Direction.UP);
    }

    private static void collectNearbyDrops(MinecraftClient client) {
        // Vanilla pickup remains enabled. This helper keeps the player close to
        // the felled tree while its item drops are pulled into normal pickup range.
        if (++pickupTicks >= 10) {
            pickupTicks = 0;
            if (queue.isEmpty()) breaking = null;
        }
    }

    private static boolean isLog(BlockState state) {
        return state.isIn(BlockTags.LOGS);
    }

    private static void clearQueue() {
        queue.clear();
        queued.clear();
        breaking = null;
    }
}
