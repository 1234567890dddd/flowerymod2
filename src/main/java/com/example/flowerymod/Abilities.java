package com.example.flowerymod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.Effect;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Hand;
import net.minecraft.util.Util;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.server.ServerWorld;

/** Вся серверная логика способностей, рывков и Омега-формы. */
public class Abilities {
    private static final Random RND = new Random();

    public static final Map<UUID, State> STATES = new HashMap<UUID, State>();

    public static class State {
        long chargeEnd = -1;        // конец зарядки рывка (-1 = не заряжается)
        int dashTicks = 0;          // сколько тиков ещё длится рывок
        int tier = 0;
        Vector3d dir = Vector3d.ZERO;
        double speed = 0;
        float damage = 0;
        boolean controlled = false; // направление берётся из взгляда каждый тик (Омега-рывок)
        boolean omegaFlight = false;
        Set<Integer> hit = new HashSet<Integer>();
        long knivesEnd = -1;
    }

    private static State st(ServerPlayerEntity p) {
        State s = STATES.get(p.getUUID());
        if (s == null) {
            s = new State();
            STATES.put(p.getUUID(), s);
        }
        return s;
    }

    // ---------- сообщения ----------
    public static void msg(PlayerEntity p, String text) {
        p.displayClientMessage(new StringTextComponent(text), true);
    }

    public static void chat(PlayerEntity p, String text) {
        p.sendMessage(new StringTextComponent(text), Util.NIL_UUID);
    }

    // ---------- пакеты от клиента ----------
    public static void handle(ServerPlayerEntity p, int id, int arg) {
        FData d = FData.of(p);
        switch (id) {
            case 0:
                dash(p, d);
                break;
            case 1:
                useSlot(p, d, arg);
                break;
            case 2:
                setSlot(p, d, arg);
                break;
            case 3:
                toggleOmega(p, d);
                break;
            case 4:
                Net.sync(p);
                break;
            default:
                break;
        }
    }

    private static boolean checkCd(ServerPlayerEntity p, FData d, String key) {
        long now = p.level.getGameTime();
        long ready = d.cd(key);
        if (now < ready) {
            msg(p, "Перезарядка: " + ((ready - now + 19) / 20) + " с");
            return false;
        }
        return true;
    }

    private static void setSlot(ServerPlayerEntity p, FData d, int arg) {
        int slot = arg / 10;
        int ab = (arg % 10) - 1;
        if (slot < 0 || slot > 4) return;
        if (ab >= Ability.values().length) return;
        if (ab >= 0) {
            if (!d.isUnlocked(ab)) return;
            for (int i = 0; i < 5; i++) {
                if (d.slot(i) == ab) d.setSlot(i, -1);
            }
        }
        d.setSlot(slot, ab);
        Net.sync(p);
    }

    private static void toggleOmega(ServerPlayerEntity p, FData d) {
        if (!d.omegaUnlocked()) {
            msg(p, "Омега Флаури ещё не открыта: выполни все квесты и создай все красители");
            return;
        }
        boolean on = !d.omega();
        d.setOmega(on);
        if (on) {
            chat(p, "ТЫ ОМЕГА ФЛАУРИ! Колёсико: Омега-рывок. Способности: ножи, рывок насквозь, залп, Омега-атака, броня.");
            rainbowBurst(p, 60);
        } else {
            msg(p, "Ты снова обычный Флаури");
        }
        Net.sync(p);
    }

    // ---------- обычный рывок ----------
    private static void dash(ServerPlayerEntity p, FData d) {
        State s = st(p);
        long now = p.level.getGameTime();
        if (s.chargeEnd >= 0 || s.dashTicks > 0) return;
        if (!checkCd(p, d, "dash")) return;

        if (d.omega()) {
            d.setCd("dash", now + Balance.OMEGA_DASH_COOLDOWN);
            s.dashTicks = Balance.OMEGA_DASH_TICKS;
            s.speed = Balance.OMEGA_DASH_SPEED;
            s.damage = Balance.OMEGA_DASH_DAMAGE;
            s.controlled = true;
            s.omegaFlight = true;
            s.tier = 3;
            s.hit.clear();
            return;
        }
        int tier = Balance.dashTier(d.eaten());
        s.tier = tier;
        s.chargeEnd = now + Balance.DASH_CHARGE_TICKS;
        d.setCd("dash", now + Balance.DASH_CHARGE_TICKS + Balance.DASH_COOLDOWN_SEC[tier] * 20L);
        msg(p, "Рывок заряжается...");
    }

    // ---------- слоты способностей (X C V B N) ----------
    private static void useSlot(ServerPlayerEntity p, FData d, int slot) {
        if (slot < 0 || slot > 4) return;
        if (d.omega()) {
            omegaSkill(p, d, slot);
            return;
        }
        int ab = d.slot(slot);
        if (ab < 0 || !d.isUnlocked(ab)) {
            msg(p, "Слот пуст. Открой способности квестами (клавиша G)");
            return;
        }
        String key = "a" + ab;
        if (!checkCd(p, d, key)) return;
        Ability a = Ability.values()[ab];
        boolean used = false;
        switch (a) {
            case AQUA:
                used = aqua(p);
                break;
            case SETH:
                used = seth(p);
                break;
            case YELLOW:
                used = yellow(p);
                break;
            case BLUE:
                used = blue(p, d);
                break;
            case GREEN:
                used = green(p);
                break;
            case ORANGE:
                used = orange(p);
                break;
            default:
                break;
        }
        if (used) d.setCd(key, p.level.getGameTime() + a.cooldown);
    }

    // ---------- 6 способностей ----------
    private static boolean aqua(ServerPlayerEntity p) {
        p.swing(Hand.MAIN_HAND, true);
        LivingEntity t = ray(p, p.getLookAngle(), 2.5);
        if (t != null) {
            float dmg = 15f;
            boolean crit = RND.nextFloat() < 0.25f;
            if (crit) dmg *= 1.5f;
            t.invulnerableTime = 0;
            t.hurt(DamageSource.playerAttack(p), dmg);
            ServerWorld sw = (ServerWorld) p.level;
            sw.sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), crit ? 20 : 8, 0.3, 0.3, 0.3, 0.2);
            if (crit) msg(p, "КРИТ!");
        }
        return true;
    }

    private static boolean seth(ServerPlayerEntity p) {
        // {эффект, уровень}. Без силы и скорости.
        Effect[] eff = {Effects.REGENERATION, Effects.DAMAGE_RESISTANCE, Effects.FIRE_RESISTANCE,
                Effects.ABSORPTION, Effects.HEALTH_BOOST, Effects.WATER_BREATHING, Effects.NIGHT_VISION,
                Effects.INVISIBILITY, Effects.LUCK, Effects.SATURATION, Effects.SLOW_FALLING};
        int[] amp = {998, 4, 0, 24, 14, 0, 0, 0, 10, 10, 0};
        int i = RND.nextInt(eff.length);
        p.addEffect(new EffectInstance(eff[i], 300, amp[i]));
        chat(p, "Книга правды выдала: " + eff[i].getDisplayName().getString() + " (15 секунд)");
        ServerWorld sw = (ServerWorld) p.level;
        sw.sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1.5, p.getZ(), 40, 0.5, 0.5, 0.5, 0.5);
        return true;
    }

    private static boolean yellow(ServerPlayerEntity p) {
        List<LivingEntity> list = p.level.getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(24.0), e -> e instanceof IMob && e.isAlive());
        if (list.isEmpty()) {
            msg(p, "Нет агрессивных врагов поблизости");
            return false;
        }
        final ServerPlayerEntity pl = p;
        java.util.Collections.sort(list, (a, b) -> Double.compare(a.distanceToSqr(pl), b.distanceToSqr(pl)));
        ServerWorld sw = (ServerWorld) p.level;
        Vector3d from = p.getEyePosition(1.0F).add(0, -0.3, 0);
        for (int i = 0; i < 6; i++) {
            LivingEntity t = list.get(i % list.size());
            t.invulnerableTime = 0;
            t.hurt(DamageSource.playerAttack(p), 6f);
            trail(sw, from, t.position().add(0, t.getBbHeight() / 2, 0), 1.0f, 0.9f, 0.1f);
        }
        return true;
    }

    private static boolean blue(ServerPlayerEntity p, FData d) {
        if (p.isCreative() || p.isSpectator()) {
            msg(p, "В этом режиме ты и так летаешь");
            return false;
        }
        p.abilities.mayfly = true;
        p.abilities.flying = true;
        p.onUpdateAbilities();
        d.nbt.putLong("blueEnd", p.level.getGameTime() + 300);
        msg(p, "Балет мира! Летишь 15 секунд");
        return true;
    }

    private static boolean green(ServerPlayerEntity p) {
        if (p.getHealth() < p.getMaxHealth()) {
            p.heal(5f);
        } else {
            p.setAbsorptionAmount(Math.min(26f, p.getAbsorptionAmount() + 5f));
        }
        ServerWorld sw = (ServerWorld) p.level;
        sw.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.2, p.getZ(), 6, 0.4, 0.5, 0.4, 0);
        return true;
    }

    private static boolean orange(ServerPlayerEntity p) {
        Vector3d look = p.getLookAngle();
        LivingEntity t = ray(p, look, 5.0);
        Vector3d start = p.getEyePosition(1.0F).add(0, -0.2, 0);
        Vector3d end = (t != null) ? t.position().add(0, t.getBbHeight() / 2, 0) : start.add(look.scale(5.0));
        trail((ServerWorld) p.level, start, end, 1.0f, 0.5f, 0.05f);
        if (t != null) {
            t.invulnerableTime = 0;
            t.hurt(DamageSource.playerAttack(p), 60f);
            t.push(look.x * 1.2, 0.4, look.z * 1.2);
            t.hurtMarked = true;
        }
        return true;
    }

    // ---------- способности Омега Флаури ----------
    private static void omegaSkill(ServerPlayerEntity p, FData d, int slot) {
        String key = "o" + slot;
        if (!checkCd(p, d, key)) return;
        long now = p.level.getGameTime();
        State s = st(p);
        switch (slot) {
            case 0:
                s.knivesEnd = now + 160;
                d.setCd(key, now + 600);
                msg(p, "Вращающиеся ножи!");
                break;
            case 1:
                if (s.dashTicks > 0 || s.chargeEnd >= 0) return;
                s.dir = p.getLookAngle();
                s.speed = 2.0;
                s.damage = 12f;
                s.dashTicks = 6;
                s.controlled = false;
                s.omegaFlight = false;
                s.tier = 3;
                s.hit.clear();
                p.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 30, 4));
                d.setCd(key, now + 160);
                break;
            case 2:
                volley(p);
                d.setCd(key, now + 300);
                break;
            case 3:
                omegaAttack(p);
                d.setCd(key, now + 1200);
                break;
            case 4:
                p.addEffect(new EffectInstance(Effects.DAMAGE_RESISTANCE, 200, 4));
                p.addEffect(new EffectInstance(Effects.ABSORPTION, 400, 4));
                rainbowBurst(p, 30);
                d.setCd(key, now + 800);
                msg(p, "Броня цветов!");
                break;
            default:
                break;
        }
    }

    private static void volley(ServerPlayerEntity p) {
        ServerWorld sw = (ServerWorld) p.level;
        Vector3d look = p.getLookAngle();
        Vector3d from = p.getEyePosition(1.0F).add(0, -0.3, 0);
        for (int i = 0; i < 6; i++) {
            Vector3d dir = look.yRot((float) ((i - 2.5) * 0.12));
            LivingEntity t = ray(p, dir, 24.0);
            float[] c = rgb(i / 6.0f);
            Vector3d end = (t != null) ? t.position().add(0, t.getBbHeight() / 2, 0) : from.add(dir.scale(24.0));
            trail(sw, from, end, c[0], c[1], c[2]);
            if (t == null) continue;
            t.invulnerableTime = 0;
            t.hurt(DamageSource.playerAttack(p), 8f);
            switch (i) {
                case 0:
                    t.setSecondsOnFire(5);
                    break;
                case 1:
                    t.addEffect(new EffectInstance(Effects.MOVEMENT_SLOWDOWN, 100, 2));
                    break;
                case 2:
                    t.addEffect(new EffectInstance(Effects.POISON, 100, 1));
                    break;
                case 3:
                    t.push(dir.x * 1.5, 0.5, dir.z * 1.5);
                    t.hurtMarked = true;
                    break;
                case 4:
                    t.addEffect(new EffectInstance(Effects.WEAKNESS, 200, 1));
                    break;
                default:
                    t.addEffect(new EffectInstance(Effects.GLOWING, 200, 0));
                    break;
            }
        }
    }

    private static void omegaAttack(ServerPlayerEntity p) {
        ServerWorld sw = (ServerWorld) p.level;
        AxisAlignedBB box = p.getBoundingBox().inflate(8.0);
        for (Entity e : p.level.getEntities(p, box, en -> en instanceof LivingEntity && en.isAlive())) {
            if (e.distanceToSqr(p) > 64.0) continue;
            LivingEntity le = (LivingEntity) e;
            le.invulnerableTime = 0;
            le.hurt(DamageSource.playerAttack(p), 40f);
            Vector3d away = le.position().subtract(p.position());
            Vector3d n = away.lengthSqr() < 0.0001 ? new Vector3d(0, 0, 1) : away.normalize();
            le.push(n.x * 1.5, 0.6, n.z * 1.5);
            le.hurtMarked = true;
        }
        for (int ring = 1; ring <= 8; ring++) {
            for (int k = 0; k < 24; k++) {
                double ang = k * Math.PI * 2 / 24.0;
                float[] c = rgb(((k + ring) % 24) / 24.0f);
                colored(sw, p.getX() + Math.cos(ang) * ring, p.getY() + 0.3, p.getZ() + Math.sin(ang) * ring, c[0], c[1], c[2]);
            }
        }
        sw.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + 1, p.getZ(), 4, 2, 1, 2, 0);
        msg(p, "ОМЕГА-АТАКА!");
    }

    // ---------- тик игрока (сервер) ----------
    public static void tick(ServerPlayerEntity p) {
        FData d = FData.of(p);
        long now = p.level.getGameTime();

        long blueEnd = d.nbt.getLong("blueEnd");
        if (blueEnd > 0 && now >= blueEnd) {
            d.nbt.putLong("blueEnd", 0);
            if (!p.isCreative() && !p.isSpectator()) {
                p.abilities.mayfly = false;
                p.abilities.flying = false;
                p.onUpdateAbilities();
            }
            msg(p, "Балет мира закончился");
        }

        State s = STATES.get(p.getUUID());
        if (s == null) return;
        ServerWorld sw = (ServerWorld) p.level;

        // зарядка рывка: стоишь на месте
        if (s.chargeEnd >= 0) {
            if (now < s.chargeEnd) {
                p.addEffect(new EffectInstance(Effects.MOVEMENT_SLOWDOWN, 3, 6, false, false));
                p.addEffect(new EffectInstance(Effects.JUMP, 3, 128, false, false));
                if (now % 4 == 0) {
                    sw.sendParticles(ParticleTypes.COMPOSTER, p.getX(), p.getY() + 0.5, p.getZ(), 4, 0.4, 0.3, 0.4, 0.05);
                }
            } else {
                s.chargeEnd = -1;
                int tier = s.tier;
                s.dir = p.getLookAngle();
                s.speed = Balance.DASH_SPEED[tier];
                s.damage = Balance.DASH_DAMAGE[tier];
                s.dashTicks = Balance.DASH_TICKS[tier];
                s.controlled = false;
                s.omegaFlight = false;
                s.hit.clear();
            }
        }

        // сам рывок
        if (s.dashTicks > 0) {
            if (s.controlled) s.dir = p.getLookAngle();
            p.setDeltaMovement(s.dir.scale(s.speed));
            p.hurtMarked = true;
            if (s.omegaFlight) p.fallDistance = 0;

            if (s.damage > 0) {
                AxisAlignedBB bb = p.getBoundingBox().inflate(1.0);
                for (Entity e : p.level.getEntities(p, bb, en -> en instanceof LivingEntity && en.isAlive())) {
                    if (s.hit.add(e.getId())) {
                        e.invulnerableTime = 0;
                        e.hurt(DamageSource.playerAttack(p), s.damage);
                    }
                }
            }
            if (s.omegaFlight) {
                rainbowTrail(p, now);
            } else if (s.tier >= 1) {
                float[] c = rgb((now % 20) / 20.0f);
                colored(sw, p.getX(), p.getY() + 0.8, p.getZ(), c[0], c[1], c[2]);
                if (s.tier >= 3) {
                    sw.sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1, p.getZ(), 4, 0.3, 0.4, 0.3, 0.3);
                }
            }
            s.dashTicks--;
        }

        // вращающиеся ножи Омеги
        if (s.knivesEnd >= 0) {
            if (now < s.knivesEnd) {
                for (int k = 0; k < 4; k++) {
                    double ang = now * 0.35 + k * Math.PI / 2;
                    sw.sendParticles(ParticleTypes.CRIT, p.getX() + Math.cos(ang) * 3, p.getY() + 1.0, p.getZ() + Math.sin(ang) * 3, 1, 0, 0, 0, 0);
                }
                if (now % 10 == 0) {
                    AxisAlignedBB bb = p.getBoundingBox().inflate(4.0);
                    for (Entity e : p.level.getEntities(p, bb, en -> en instanceof LivingEntity && en.isAlive())) {
                        if (e.distanceToSqr(p) <= 16.0) {
                            e.invulnerableTime = 0;
                            e.hurt(DamageSource.playerAttack(p), 8f);
                        }
                    }
                }
            } else {
                s.knivesEnd = -1;
            }
        }

        // лёгкие радужные частицы вокруг Омеги
        if (d.omega() && now % 6 == 0) {
            float[] c = rgb((now % 60) / 60.0f);
            colored(sw, p.getX() + (RND.nextDouble() - 0.5), p.getY() + RND.nextDouble() * 2, p.getZ() + (RND.nextDouble() - 0.5), c[0], c[1], c[2]);
        }
    }

    // ---------- вспомогательное ----------
    private static LivingEntity ray(PlayerEntity p, Vector3d dir, double range) {
        Vector3d start = p.getEyePosition(1.0F);
        Vector3d end = start.add(dir.scale(range));
        AxisAlignedBB box = p.getBoundingBox().expandTowards(dir.scale(range)).inflate(1.0D);
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (Entity e : p.level.getEntities(p, box, en -> en instanceof LivingEntity && en.isAlive())) {
            AxisAlignedBB bb = e.getBoundingBox().inflate(0.3D);
            double dist;
            if (bb.contains(start)) {
                dist = 0;
            } else {
                Optional<Vector3d> hit = bb.clip(start, end);
                if (!hit.isPresent()) continue;
                dist = start.distanceToSqr(hit.get());
            }
            if (dist < bestD) {
                bestD = dist;
                best = (LivingEntity) e;
            }
        }
        return best;
    }

    /** Цвет радуги: hue 0..1 -> {r,g,b}. */
    private static float[] rgb(float h) {
        float r = clamp(Math.abs(h * 6 - 3) - 1);
        float g = clamp(2 - Math.abs(h * 6 - 2));
        float b = clamp(2 - Math.abs(h * 6 - 4));
        return new float[]{r, g, b};
    }

    private static float clamp(float v) {
        return Math.max(0.05f, Math.min(1f, v));
    }

    private static void colored(ServerWorld w, double x, double y, double z, float r, float g, float b) {
        w.sendParticles(ParticleTypes.ENTITY_EFFECT, x, y, z, 0, r, g, b, 1.0);
    }

    private static void trail(ServerWorld w, Vector3d a, Vector3d b, float r, float g, float bl) {
        Vector3d diff = b.subtract(a);
        int n = (int) (diff.length() / 0.6) + 1;
        for (int i = 0; i <= n; i++) {
            Vector3d pt = a.add(diff.scale((double) i / n));
            colored(w, pt.x, pt.y, pt.z, r, g, bl);
        }
    }

    private static void rainbowTrail(ServerPlayerEntity p, long now) {
        ServerWorld sw = (ServerWorld) p.level;
        for (int i = 0; i < 6; i++) {
            float[] c = rgb(((now * 6 + i * 7) % 60) / 60.0f);
            colored(sw, p.getX() + (RND.nextDouble() - 0.5) * 0.8, p.getY() + RND.nextDouble() * 1.6, p.getZ() + (RND.nextDouble() - 0.5) * 0.8, c[0], c[1], c[2]);
        }
    }

    private static void rainbowBurst(ServerPlayerEntity p, int count) {
        ServerWorld sw = (ServerWorld) p.level;
        for (int i = 0; i < count; i++) {
            float[] c = rgb(RND.nextFloat());
            colored(sw, p.getX() + (RND.nextDouble() - 0.5) * 2, p.getY() + RND.nextDouble() * 2, p.getZ() + (RND.nextDouble() - 0.5) * 2, c[0], c[1], c[2]);
        }
    }
}
