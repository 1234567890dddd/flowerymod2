package com.example.flowerymod;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;

/** Обёртка над данными игрока (хранятся в persistent data игрока). */
public class FData {
    public static final String KEY = "FloweryMod";
    public final CompoundNBT nbt;

    public FData(CompoundNBT nbt) {
        this.nbt = nbt;
    }

    public static FData of(PlayerEntity p) {
        CompoundNBT pd = p.getPersistentData();
        if (!pd.contains(KEY, 10)) {
            pd.put(KEY, new CompoundNBT());
        }
        return new FData(pd.getCompound(KEY));
    }

    public int eaten() { return nbt.getInt("eaten"); }
    public void setEaten(int v) { nbt.putInt("eaten", v); }

    public float frac() { return nbt.getFloat("frac"); }
    public void setFrac(float v) { nbt.putFloat("frac", v); }

    public boolean isUnlocked(int a) { return (nbt.getInt("unlocked") & (1 << a)) != 0; }
    public void unlock(int a) { nbt.putInt("unlocked", nbt.getInt("unlocked") | (1 << a)); }
    public boolean allUnlocked() { return nbt.getInt("unlocked") == (1 << Ability.values().length) - 1; }

    public int slot(int i) {
        int[] s = nbt.getIntArray("slots");
        if (s.length < 5 || i < 0 || i >= 5) return -1;
        return s[i];
    }

    public void setSlot(int i, int ab) {
        int[] s = nbt.getIntArray("slots");
        if (s.length < 5) s = new int[]{-1, -1, -1, -1, -1};
        s[i] = ab;
        nbt.putIntArray("slots", s);
    }

    public boolean isEquipped(int ab) {
        for (int i = 0; i < 5; i++) {
            if (slot(i) == ab) return true;
        }
        return false;
    }

    public void autoEquip(int ab) {
        if (isEquipped(ab)) return;
        for (int i = 0; i < 5; i++) {
            if (slot(i) < 0) {
                setSlot(i, ab);
                return;
            }
        }
    }

    public boolean omega() { return nbt.getBoolean("omega"); }
    public void setOmega(boolean v) { nbt.putBoolean("omega", v); }

    public boolean omegaUnlocked() { return nbt.getBoolean("omegaUnlocked"); }
    public void setOmegaUnlocked(boolean v) { nbt.putBoolean("omegaUnlocked", v); }

    public int dyes() { return nbt.getInt("dyes"); }
    public void setDyes(int v) { nbt.putInt("dyes", v); }

    public boolean ended() { return nbt.getBoolean("ended"); }
    public void setEnded(boolean v) { nbt.putBoolean("ended", v); }

    public long cd(String k) { return nbt.getLong("cd_" + k); }
    public void setCd(String k, long t) { nbt.putLong("cd_" + k, t); }
}
