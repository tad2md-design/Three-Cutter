package cz.tad7js.threecutter;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

public final class ThreeCutterClient implements ClientModInitializer {
    public static volatile boolean enabled = false;

    private static final int MAX_LOGS = 256;
    private static final int SEARCH_RADIUS = 8;
    private static final ArrayDeque<BlockPos> logs = new ArrayDeque<>();
    private static final Set<BlockPos> visited = new HashSet<>();

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("threecutter", "main"));
    private static final KeyMapping TOGGLE = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.threecutter.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, CATEGORY)
    );

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TOGGLE.consumeClick()) {
                enabled = !enabled;
                logs.clear();
                visited.clear();
                if (client.player != null) {
                }
            }

            if (!enabled || !client.hasSingleplayerServer() || client.player == null
                    || client.level == null || client.gameMode == null) {
                return;
            }

            if (logs.isEmpty() && client.hitResult instanceof BlockHitResult hit
                    && client.hitResult.getType() == HitResult.Type.BLOCK) {
                BlockPos target = hit.getBlockPos();
                if (isLog(client.level.getBlockState(target))) {
                    scanConnectedTree(client, target);
                }
            }

            BlockPos next = logs.peekFirst();
            if (next != null) {
                if (!isLog(client.level.getBlockState(next))) {
                    logs.removeFirst();
                } else {
                    if (client.gameMode.isDestroying()) {
                        client.gameMode.continueDestroyBlock(next, Direction.UP);
                    } else {
                        client.gameMode.startDestroyBlock(next, Direction.UP);
                    }
                    if (!isLog(client.level.getBlockState(next))) {
                        logs.removeFirst();
                        client.gameMode.stopDestroyBlock();
                    }
                }
            }
        });
    }

    private static void scanConnectedTree(Minecraft client, BlockPos start) {
        logs.clear();
        visited.clear();
        ArrayDeque<BlockPos> scan = new ArrayDeque<>();
        scan.add(start);
        visited.add(start);

        while (!scan.isEmpty() && logs.size() < MAX_LOGS) {
            BlockPos pos = scan.removeFirst();
            if (!isLog(client.level.getBlockState(pos))) continue;

            logs.addLast(pos);
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        if (x == 0 && y == 0 && z == 0) continue;
                        BlockPos neighbour = pos.offset(x, y, z);
                        if (Math.abs(neighbour.getX() - start.getX()) > SEARCH_RADIUS
                                || Math.abs(neighbour.getY() - start.getY()) > SEARCH_RADIUS
                                || Math.abs(neighbour.getZ() - start.getZ()) > SEARCH_RADIUS) continue;
                        if (visited.add(neighbour)) scan.addLast(neighbour);
                    }
                }
            }
        }
    }

    private static boolean isLog(BlockState state) {
        return state.is(BlockTags.LOGS);
    }
}
