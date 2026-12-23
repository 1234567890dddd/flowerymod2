package com.example.flowerymod;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.stats.ServerStatisticsManager;
import net.minecraft.stats.Stats;

public class Quests {
    public static final Item[] FLOWERS = {
            Items.DANDELION, Items.POPPY, Items.BLUE_ORCHID, Items.ALLIUM, Items.AZURE_BLUET,
            Items.RED_TULIP, Items.ORANGE_TULIP, Items.WHITE_TULIP, Items.PINK_TULIP,
            Items.OXEYE_DAISY, Items.CORNFLOWER, Items.LILY_OF_THE_VALLEY,
            Items.SUNFLOWER, Items.LILAC, Items.ROSE_BUSH, Items.PEONY
    };

    public static final Item[] DYES = {
            Items.LIGHT_BLUE_DYE, Items.BLUE_DYE, Items.PURPLE_DYE,
            Items.GREEN_DYE, Items.YELLOW_DYE, Items.ORANGE_DYE
    };
    public static final String[] DYE_NAMES = {"голубой", "синий", "фиолетовый", "зелёный", "жёлтый", "оранжевый"};

    /** Прогресс квеста. Часть квестов считается по статистике мира Minecraft. */
    public static int progress(ServerPlayerEntity p, Ability a) {
        FData d = FData.of(p);
        ServerStatisticsManager st = p.getStats();
        switch (a) {
            case AQUA:
                return d.eaten();
            case SETH:
                return st.getValue(Stats.CUSTOM.get(Stats.WALK_ONE_CM)) / 100;
            case YELLOW:
                return st.getValue(Stats.ITEM_USED.get(Items.BONE_MEAL));
            case BLUE: {
                int n = 0;
                for (Item f : FLOWERS) {
                    if (st.getValue(Stats.ITEM_PICKED_UP.get(f)) > 0) n++;
                }
                return n;
            }
            case GREEN: {
                int s = 0;
                for (Item f : FLOWERS) {
                    s += st.getValue(Stats.ITEM_USED.get(f));
                }
                return s;
            }
            case ORANGE:
                return st.getValue(Stats.CUSTOM.get(Stats.MOB_KILLS));
            default:
                return 0;
        }
    }

    public static void update(ServerPlayerEntity p) {
        FData d = FData.of(p);
        boolean changed = false;
        boolean hadAll = d.allUnlocked();
        for (Ability a : Ability.values()) {
            int i = a.ordinal();
            if (!d.isUnlocked(i) && progress(p, a) >= a.target) {
                d.unlock(i);
                d.autoEquip(i);
                Abilities.chat(p, "Квест выполнен! Открыта способность: " + a.label + " (" + a.title + ")");
                changed = true;
            }
        }
        if (!hadAll && d.allUnlocked()) {
            Abilities.chat(p, "Все квесты выполнены! Теперь создай красители: голубой, синий, фиолетовый, зелёный, жёлтый и оранжевый.");
        }
        if (d.allUnlocked() && d.dyes() == (1 << DYES.length) - 1 && !d.omegaUnlocked()) {
            d.setOmegaUnlocked(true);
            Abilities.chat(p, "Все красители созданы! Нажми Shift+Z, чтобы стать ОМЕГА ФЛАУРИ. Затем убей дракона.");
            changed = true;
        }
        if (changed) Net.sync(p);
    }

    public static void onDye(ServerPlayerEntity p, ItemStack made) {
        FData d = FData.of(p);
        if (!d.allUnlocked() || d.omegaUnlocked()) return;
        for (int i = 0; i < DYES.length; i++) {
            if (made.getItem() == DYES[i] && (d.dyes() & (1 << i)) == 0) {
                d.setDyes(d.dyes() | (1 << i));
                int n = Integer.bitCount(d.dyes());
                Abilities.chat(p, "Краситель создан: " + DYE_NAMES[i] + " (" + n + "/" + DYES.length + ")");
                update(p);
                Net.sync(p);
                return;
            }
        }
    }
}
