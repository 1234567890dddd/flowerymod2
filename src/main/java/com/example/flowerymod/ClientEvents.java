package com.example.flowerymod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = FloweryMod.MODID, value = Dist.CLIENT)
public class ClientEvents {
    private static final String CAT = "key.categories.flowerymod";

    public static KeyBinding DASH;
    public static KeyBinding OMEGA;
    public static KeyBinding MENU;
    public static final KeyBinding[] SLOT = new KeyBinding[5];

    public static void init() {
        DASH = new KeyBinding("key.flowerymod.dash", InputMappings.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_MIDDLE, CAT);
        int[] keys = {GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_B, GLFW.GLFW_KEY_N};
        for (int i = 0; i < 5; i++) {
            SLOT[i] = new KeyBinding("key.flowerymod.slot" + (i + 1), keys[i], CAT);
            ClientRegistry.registerKeyBinding(SLOT[i]);
        }
        OMEGA = new KeyBinding("key.flowerymod.omega", KeyConflictContext.IN_GAME, KeyModifier.SHIFT,
                InputMappings.Type.KEYSYM, GLFW.GLFW_KEY_Z, CAT);
        MENU = new KeyBinding("key.flowerymod.menu", GLFW.GLFW_KEY_G, CAT);
        ClientRegistry.registerKeyBinding(DASH);
        ClientRegistry.registerKeyBinding(OMEGA);
        ClientRegistry.registerKeyBinding(MENU);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || DASH == null || Net.CHANNEL == null) return;

        while (MENU.consumeClick()) {
            if (mc.screen == null) {
                Net.CHANNEL.sendToServer(new Net.ActionPacket(4, 0));
                mc.setScreen(new AbilityScreen());
            }
        }
        if (mc.screen != null) return;

        while (DASH.consumeClick()) {
            Net.CHANNEL.sendToServer(new Net.ActionPacket(0, 0));
        }
        for (int i = 0; i < 5; i++) {
            while (SLOT[i].consumeClick()) {
                Net.CHANNEL.sendToServer(new Net.ActionPacket(1, i));
            }
        }
        while (OMEGA.consumeClick()) {
            Net.CHANNEL.sendToServer(new Net.ActionPacket(3, 0));
        }
    }
}
