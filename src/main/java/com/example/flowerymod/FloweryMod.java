package com.example.flowerymod;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafml.FMLJavaModLoadingContext;

@Mod(FloweryMod.MODID)
public class FloweryMod {
    public static final String MODID = "flowerymod";

    public FloweryMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(this::commonSetup);
        bus.addListener(this::clientSetup);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(Net::init);
    }

    private void clientSetup(final FMLClientSetupEvent event) {
        ClientEvents.init();
    }
}
