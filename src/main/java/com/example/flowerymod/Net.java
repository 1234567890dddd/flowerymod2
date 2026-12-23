package com.example.flowerymod;

import java.util.function.Supplier;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;

public class Net {
    private static final String PROTOCOL = "1";
    public static SimpleChannel CHANNEL;

    public static void init() {
        CHANNEL = NetworkRegistry.newSimpleChannel(
                new ResourceLocation(FloweryMod.MODID, "main"),
                () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
        CHANNEL.registerMessage(0, ActionPacket.class, ActionPacket::encode, ActionPacket::decode, ActionPacket::handle);
        CHANNEL.registerMessage(1, SyncPacket.class, SyncPacket::encode, SyncPacket::decode, SyncPacket::handle);
    }

    public static void sync(ServerPlayerEntity p) {
        FData d = FData.of(p);
        CompoundNBT c = d.nbt.copy();
        Ability[] all = Ability.values();
        int[] prog = new int[all.length];
        for (int i = 0; i < all.length; i++) {
            prog[i] = Quests.progress(p, all[i]);
        }
        c.putIntArray("prog", prog);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new SyncPacket(c));
    }

    /** Клиент -> сервер: id действия и аргумент. */
    public static class ActionPacket {
        public final int id;
        public final int arg;

        public ActionPacket(int id, int arg) {
            this.id = id;
            this.arg = arg;
        }

        public static void encode(ActionPacket m, PacketBuffer buf) {
            buf.writeInt(m.id);
            buf.writeInt(m.arg);
        }

        public static ActionPacket decode(PacketBuffer buf) {
            return new ActionPacket(buf.readInt(), buf.readInt());
        }

        public static void handle(ActionPacket m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> {
                ServerPlayerEntity p = c.getSender();
                if (p != null) Abilities.handle(p, m.id, m.arg);
            });
            c.setPacketHandled(true);
        }
    }

    /** Сервер -> клиент: данные игрока. */
    public static class SyncPacket {
        public final CompoundNBT nbt;

        public SyncPacket(CompoundNBT nbt) {
            this.nbt = nbt;
        }

        public static void encode(SyncPacket m, PacketBuffer buf) {
            buf.writeNbt(m.nbt);
        }

        public static SyncPacket decode(PacketBuffer buf) {
            CompoundNBT c = buf.readNbt();
            return new SyncPacket(c == null ? new CompoundNBT() : c);
        }

        public static void handle(SyncPacket m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> ClientData.data = m.nbt);
            c.setPacketHandled(true);
        }
    }
}
