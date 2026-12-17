package ru.mymap.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.ClientLevel;

/**
 * First playable MyMap prototype: a small live block-colour map and player coordinates.
 * More advanced features (waypoints, full-screen map, persistence and settings) are planned.
 */
public final class MyMapClient implements ClientModInitializer {
    private static final int MAP_SIZE = 15;
    private static final int CELL_SIZE = 6;
    private static final int MAP_MARGIN = 8;
    private static final int BLOCKS_PER_CELL = 2;

    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(
                ResourceLocation.fromNamespaceAndPath("mymap", "minimap"),
                (graphics, deltaTracker) -> renderMinimap(graphics)
        );
    }

    private static void renderMinimap(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null || minecraft.options.hideGui) {
            return;
        }

        int mapPixels = MAP_SIZE * CELL_SIZE;
        int left = graphics.guiWidth() - mapPixels - MAP_MARGIN;
        int top = MAP_MARGIN;
        int center = MAP_SIZE / 2;

        graphics.fill(left - 3, top - 3, left + mapPixels + 3, top + mapPixels + 3, 0xB9000000);
        graphics.fill(left, top, left + mapPixels, top + mapPixels, 0xFF202020);

        BlockPos playerPos = player.blockPosition();
        for (int mapZ = 0; mapZ < MAP_SIZE; mapZ++) {
            for (int mapX = 0; mapX < MAP_SIZE; mapX++) {
                int worldX = playerPos.getX() + (mapX - center) * BLOCKS_PER_CELL;
                int worldZ = playerPos.getZ() + (mapZ - center) * BLOCKS_PER_CELL;
                int color = sampleColor(level, worldX, worldZ, playerPos.getY());
                int x1 = left + mapX * CELL_SIZE;
                int y1 = top + mapZ * CELL_SIZE;
                graphics.fill(x1, y1, x1 + CELL_SIZE, y1 + CELL_SIZE, color);
            }
        }

        // Player marker stays centered and visible above the terrain.
        int markerX = left + center * CELL_SIZE;
        int markerY = top + center * CELL_SIZE;
        graphics.fill(markerX + 1, markerY + 1, markerX + CELL_SIZE - 1,
                markerY + CELL_SIZE - 1, 0xFFFFFFFF);
        graphics.fill(markerX + 2, markerY + 2, markerX + CELL_SIZE - 2,
                markerY + CELL_SIZE - 2, 0xFFE53935);

        String coords = "X " + playerPos.getX() + "  Y " + playerPos.getY() + "  Z " + playerPos.getZ();
        graphics.fill(left - 3, top + mapPixels + 2, left + mapPixels + 3,
                top + mapPixels + 17, 0xB9000000);
        graphics.drawString(minecraft.font, coords, left, top + mapPixels + 5, 0xFFFFFFFF, false);

        String direction = directionName(player.getYRot());
        graphics.drawString(minecraft.font, direction, left + mapPixels - minecraft.font.width(direction),
                top + mapPixels + 5, 0xFFFFD54F, false);
    }

    private static int sampleColor(ClientLevel level, int x, int z, int playerY) {
        // Find the top non-air block near the player's height. Sampling is intentionally
        // limited to a small area to keep the HUD inexpensive.
        int startY = Math.min(level.getMaxY() - 1, playerY + 12);
        int minY = Math.max(level.getMinY(), playerY - 24);
        for (int y = startY; y >= minY; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            if (state.is(Blocks.WATER) || state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE)) return 0xFF3979B9;
            if (state.is(Blocks.LAVA)) return 0xFFCF5B24;
            if (state.is(BlockTags.LEAVES)) return 0xFF347A38;
            if (state.is(BlockTags.LOGS)) return 0xFF795334;
            if (state.is(BlockTags.SAND)) return 0xFFD9C27A;
            if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.MOSS_BLOCK)) return 0xFF5D9B45;
            if (state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.SNOW)) return 0xFFE5EEF2;
            if (state.is(Blocks.DEEPSLATE) || state.is(Blocks.COBBLED_DEEPSLATE)) return 0xFF55565D;
            if (state.is(Blocks.STONE) || state.is(Blocks.COBBLESTONE)) return 0xFF858585;
            return 0xFF9A8062;
        }
        return 0xFF3979B9;
    }

    private static String directionName(float yaw) {
        float normalized = (yaw % 360.0f + 360.0f) % 360.0f;
        String[] directions = {"Ю", "З", "С", "В"};
        int index = Math.round(normalized / 90.0f) % 4;
        return directions[index];
    }
}
