package com.example.flowerymod;

import com.mojang.blaze3d.matrix.MatrixStack;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;

/** Окно квестов и выбора пяти способностей (клавиша G). */
public class AbilityScreen extends Screen {
    private final Button[] slotButtons = new Button[5];

    public AbilityScreen() {
        super(new StringTextComponent("Флаури"));
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 110;
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            slotButtons[i] = this.addButton(new Button(x, 128 + i * 21, 220, 20, new StringTextComponent(""), b -> cycle(idx)));
        }
        refreshButtons();
    }

    private void cycle(int slot) {
        FData d = new FData(ClientData.data);
        int cur = d.slot(slot);
        int next = -1;
        for (int k = cur + 1; k < Ability.values().length; k++) {
            if (d.isUnlocked(k)) {
                next = k;
                break;
            }
        }
        Net.CHANNEL.sendToServer(new Net.ActionPacket(2, slot * 10 + (next + 1)));
    }

    private void refreshButtons() {
        FData d = new FData(ClientData.data);
        for (int i = 0; i < 5; i++) {
            if (slotButtons[i] == null) continue;
            int a = d.slot(i);
            String key = ClientEvents.SLOT[i].getTranslatedKeyMessage().getString();
            String name = (a < 0) ? "пусто" : Ability.values()[a].label + " (" + Ability.values()[a].title + ")";
            slotButtons[i].setMessage(new StringTextComponent("Слот " + (i + 1) + " [" + key + "]: " + name));
        }
    }

    @Override
    public void tick() {
        super.tick();
        refreshButtons();
    }

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float partial) {
        this.renderBackground(ms);
        FData d = new FData(ClientData.data);
        int[] prog = ClientData.data.getIntArray("prog");
        drawCenteredString(ms, this.font, "Квесты Флаури", this.width / 2, 12, 0xFFFF55);

        Ability[] all = Ability.values();
        for (int i = 0; i < all.length; i++) {
            Ability a = all[i];
            int p = (i < prog.length) ? prog[i] : 0;
            String line;
            int color;
            if (d.isUnlocked(i)) {
                line = a.label + " (" + a.title + "): ОТКРЫТА";
                color = 0x55FF55;
            } else {
                line = a.label + ": " + a.quest + " " + Math.min(p, a.target) + "/" + a.target;
                color = 0xFFFFFF;
            }
            drawString(ms, this.font, line, this.width / 2 - 110, 28 + i * 12, color);
        }

        String status;
        int sc;
        if (!d.allUnlocked()) {
            status = "Выполни все квесты, чтобы перейти к красителям";
            sc = 0xAAAAAA;
        } else if (!d.omegaUnlocked()) {
            status = "Создай красители: голубой, синий, фиолетовый, зелёный, жёлтый, оранжевый ("
                    + Integer.bitCount(d.dyes()) + "/6)";
            sc = 0xFFAA00;
        } else {
            status = d.omega() ? "ОМЕГА ФЛАУРИ активна (Shift+Z: выйти). Убей дракона!" : "Омега Флаури открыта: Shift+Z";
            sc = 0xFF55FF;
        }
        drawCenteredString(ms, this.font, status, this.width / 2, 104, sc);
        drawCenteredString(ms, this.font, "Выбери 5 способностей (нажимай на слоты):", this.width / 2, 116, 0xFFFFFF);

        drawCenteredString(ms, this.font, "Рывок: колёсико мыши. Еда: Shift + ПКМ цветком. Съедено цветов: " + d.eaten(),
                this.width / 2, 238, 0xCCCCCC);
        super.render(ms, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
