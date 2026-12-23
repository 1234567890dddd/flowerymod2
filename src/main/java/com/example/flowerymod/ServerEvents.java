package com.example.flowerymod;

import net.minecraft.block.CakeBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FloweryMod.MODID)
public class ServerEvents {

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getPlayer() instanceof ServerPlayerEntity) Net.sync((ServerPlayerEntity) e.getPlayer());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getPlayer() instanceof ServerPlayerEntity) Net.sync((ServerPlayerEntity) e.getPlayer());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        Abilities.STATES.remove(e.getPlayer().getUUID());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        CompoundNBT old = e.getOriginal().getPersistentData();
        if (old.contains(FData.KEY, 10)) {
            e.getPlayer().getPersistentData().put(FData.KEY, old.getCompound(FData.KEY).copy());
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level.isClientSide) return;
        if (!(e.player instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity p = (ServerPlayerEntity) e.player;
        Abilities.tick(p);
        if (p.tickCount % 40 == 0) Quests.update(p);
    }

    // ---- еда: только цветы, Shift + ПКМ ----
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem e) {
        PlayerEntity p = e.getPlayer();
        ItemStack s = e.getItemStack();
        if (p.isShiftKeyDown() && Food.isFood(s)) {
            if (!p.level.isClientSide && p instanceof ServerPlayerEntity) Food.eat((ServerPlayerEntity) p, s);
            e.setCanceled(true);
            e.setCancellationResult(ActionResultType.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        PlayerEntity p = e.getPlayer();
        ItemStack s = e.getItemStack();
        if (e.getWorld().getBlockState(e.getPos()).getBlock() instanceof CakeBlock) {
            e.setCanceled(true);
            if (!p.level.isClientSide) Abilities.msg(p, "Флаури не ест торт, только цветы");
            return;
        }
        if (p.isShiftKeyDown() && Food.isFood(s)) {
            if (!p.level.isClientSide && p instanceof ServerPlayerEntity) Food.eat((ServerPlayerEntity) p, s);
            e.setCanceled(true);
            e.setCancellationResult(ActionResultType.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onUseStart(LivingEntityUseItemEvent.Start e) {
        if (!(e.getEntityLiving() instanceof PlayerEntity)) return;
        if (e.getItem().isEdible()) {
            e.setCanceled(true);
            PlayerEntity p = (PlayerEntity) e.getEntityLiving();
            if (!p.level.isClientSide) {
                p.displayClientMessage(new StringTextComponent("Флаури не ест обычную еду! Только цветы (Shift + ПКМ)"), true);
            }
        }
    }

    // ---- красители для Омеги ----
    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent e) {
        if (e.getPlayer() instanceof ServerPlayerEntity) Quests.onDye((ServerPlayerEntity) e.getPlayer(), e.getCrafting());
    }

    @SubscribeEvent
    public static void onSmelted(PlayerEvent.ItemSmeltedEvent e) {
        if (e.getPlayer() instanceof ServerPlayerEntity) Quests.onDye((ServerPlayerEntity) e.getPlayer(), e.getSmelting());
    }

    // ---- концовка: смерть дракона ----
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntityLiving() instanceof EnderDragonEntity)) return;
        Entity src = e.getSource().getEntity();
        if (src instanceof ServerPlayerEntity) Ending.run((ServerPlayerEntity) src);
    }
}
