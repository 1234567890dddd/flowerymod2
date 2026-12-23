package com.example.flowerymod;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.text.StringTextComponent;

/** Флаури ест только цветы. Ест по Shift + ПКМ с цветком в руке. */
public class Food {
    // предмет -> {очки голода (2 очка = 1 полоска), сердца лечения}
    private static final Map<Item, float[]> MAP = new HashMap<Item, float[]>();

    private static void put(Item item, float hunger, float hearts) {
        MAP.put(item, new float[]{hunger, hearts});
    }

    static {
        put(Items.DANDELION, 6f, 1f);          // 3 полоски и 1 сердце
        put(Items.SUNFLOWER, 4f, 0.5f);
        put(Items.ROSE_BUSH, 4f, 0.5f);
        put(Items.PEONY, 4f, 0.5f);
        put(Items.LILAC, 3f, 0f);
        put(Items.POPPY, 2f, 0f);
        put(Items.BLUE_ORCHID, 2f, 0f);
        put(Items.ALLIUM, 2f, 0f);
        put(Items.AZURE_BLUET, 2f, 0f);
        put(Items.RED_TULIP, 2f, 0f);
        put(Items.ORANGE_TULIP, 2f, 0f);
        put(Items.WHITE_TULIP, 2f, 0f);
        put(Items.PINK_TULIP, 2f, 0f);
        put(Items.OXEYE_DAISY, 2f, 0f);
        put(Items.CORNFLOWER, 2f, 0f);
        put(Items.LILY_OF_THE_VALLEY, 2f, 0f);
        put(Items.KELP, 0.2f, 0f);             // водоросли: 0.1 полоски
        put(Items.SEAGRASS, 0.2f, 0f);
    }

    public static boolean isFood(ItemStack s) {
        return MAP.containsKey(s.getItem()) || s.getItem() == Items.WITHER_ROSE;
    }

    private static boolean countsAsFlower(Item it) {
        return MAP.containsKey(it) && it != Items.KELP && it != Items.SEAGRASS;
    }

    public static void eat(ServerPlayerEntity p, ItemStack stack) {
        FData d = FData.of(p);
        long now = p.level.getGameTime();
        long ready = d.cd("eat");
        if (now < ready) {
            Abilities.msg(p, "Цветы нельзя есть пачками, подожди " + ((ready - now + 19) / 20) + " с");
            return;
        }
        Item it = stack.getItem();
        if (it == Items.WITHER_ROSE) {
            p.addEffect(new EffectInstance(Effects.WITHER, 100, 1));
            Abilities.msg(p, "Ой! Иссушающая роза ядовита!");
            if (!p.abilities.instabuild) stack.shrink(1);
            d.setCd("eat", now + Balance.EAT_COOLDOWN);
            return;
        }
        float[] v = MAP.get(it);
        if (v == null) return;
        if (p.getFoodData().getFoodLevel() >= 20 && p.getHealth() >= p.getMaxHealth()) {
            Abilities.msg(p, "Ты сыт и здоров, цветок пока не нужен");
            return;
        }
        if (!p.abilities.instabuild) stack.shrink(1);

        float total = d.frac() + v[0];
        int whole = (int) total;
        d.setFrac(total - whole);
        if (whole > 0) p.getFoodData().eat(whole, 0.6f);
        if (v[1] > 0f) p.heal(v[1] * 2f);

        int before = Balance.dashTier(d.eaten());
        if (countsAsFlower(it)) {
            d.setEaten(d.eaten() + 1);
        }
        int after = Balance.dashTier(d.eaten());
        d.setCd("eat", now + Balance.EAT_COOLDOWN);

        p.level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_EAT, SoundCategory.PLAYERS, 0.8f, 1.0f);
        if (after > before) {
            Abilities.chat(p, "Твой рывок улучшился! Уровень " + after + " из 3.");
        }
        Net.sync(p);
    }
}
