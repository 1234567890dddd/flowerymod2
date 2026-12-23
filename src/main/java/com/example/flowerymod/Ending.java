package com.example.flowerymod;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.play.server.STitlePacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.server.ServerWorld;

/** Концовка: после убийства дракона игрок попадает в маленькую комнату с цветами. */
public class Ending {
    public static void run(ServerPlayerEntity p) {
        FData d = FData.of(p);
        if (!d.omegaUnlocked() || d.ended()) return;
        d.setEnded(true);

        ServerWorld w = (ServerWorld) p.level;
        Random r = new Random();
        Block[] flowers = {Blocks.DANDELION, Blocks.POPPY, Blocks.BLUE_ORCHID, Blocks.ALLIUM, Blocks.AZURE_BLUET,
                Blocks.RED_TULIP, Blocks.ORANGE_TULIP, Blocks.WHITE_TULIP, Blocks.PINK_TULIP,
                Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.LILY_OF_THE_VALLEY};

        int cx = 3000, cz = 3000, y = 100;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                for (int dy = 0; dy <= 4; dy++) {
                    BlockPos pos = new BlockPos(cx + dx, y + dy, cz + dz);
                    if (dy == 0) {
                        w.setBlock(pos, (wall ? Blocks.DARK_OAK_PLANKS : Blocks.GRASS_BLOCK).defaultBlockState(), 3);
                    } else if (dy == 4) {
                        w.setBlock(pos, Blocks.GLOWSTONE.defaultBlockState(), 3);
                    } else if (wall) {
                        w.setBlock(pos, Blocks.DARK_OAK_PLANKS.defaultBlockState(), 3);
                    } else if (dy == 1 && r.nextFloat() < 0.65f) {
                        w.setBlock(pos, flowers[r.nextInt(flowers.length)].defaultBlockState(), 3);
                    } else {
                        w.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
        p.teleportTo(cx + 0.5, y + 1, cz + 0.5);
        p.fallDistance = 0;
        p.connection.send(new STitlePacket(STitlePacket.Type.TITLE, new StringTextComponent("КОНЕЦ"), 20, 140, 40));
        p.connection.send(new STitlePacket(STitlePacket.Type.SUBTITLE, new StringTextComponent("Спасибо, Флаури"), 20, 140, 40));
        Abilities.chat(p, "Ты победил дракона. Вокруг только цветы. Конец.");
        Net.sync(p);
    }
}
