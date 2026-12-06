package com.bossskin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Her boss icin yalnizca istemcide yasayan bir "vekil" mob (varsayilan: iskelet) tutar ve
 * boss cizilirken onun yerine vekili cizer. Item'lara / esyalara hicbir sekilde dokunmaz.
 */
public final class BossSkinManager {
    /** Vekil cizilirken mixin'in tekrar devreye girmemesi icin. */
    public static boolean rendering = false;

    /** boss entity id -> vekil mob */
    private static final Map<Integer, Entity> PROXIES = new HashMap<>();
    private static final List<Vec3d> BOSS_POS = new ArrayList<>();

    private BossSkinManager() {
    }

    public static void reset() {
        PROXIES.clear();
        BOSS_POS.clear();
    }

    public static boolean isBoss(Entity e) {
        BossSkinConfig cfg = BossSkinClient.config;
        if (cfg == null || e instanceof PlayerEntity) return false;
        if (cfg.isBossType(e.getType())) return true;
        Text name = e.getCustomName();
        if (name != null && cfg.matchesName(name.getString())) return true;
        return cfg.minMaxHealth > 0 && e instanceof LivingEntity le && le.getMaxHealth() >= cfg.minMaxHealth;
    }

    public static void tick(MinecraftClient client) {
        BossSkinConfig cfg = BossSkinClient.config;
        ClientWorld world = client.world;
        BOSS_POS.clear();
        if (world == null || cfg == null || !cfg.enabled) {
            PROXIES.clear();
            return;
        }

        Set<Integer> seen = new HashSet<>();
        for (Entity e : world.getEntities()) {
            if (!isBoss(e)) continue;

            Entity proxy = PROXIES.get(e.getId());
            if (proxy == null || proxy.getWorld() != world) {
                proxy = createProxy(world, cfg);
                if (proxy == null) continue;
                PROXIES.put(e.getId(), proxy);
            }
            seen.add(e.getId());
            BOSS_POS.add(e.getPos());
            tickProxy(cfg, e, proxy);
        }
        PROXIES.keySet().retainAll(seen);
    }

    private static Entity createProxy(ClientWorld world, BossSkinConfig cfg) {
        try {
            return cfg.replacementType().create(world);
        } catch (Throwable t) {
            BossSkinClient.LOGGER.error("Vekil mob olusturulamadi", t);
            return null;
        }
    }

    /** Her tick: yuruyus animasyonu, boyut ve (istenirse) isim. */
    private static void tickProxy(BossSkinConfig cfg, Entity boss, Entity proxy) {
        if (proxy instanceof LivingEntity p) {
            double dx = boss.getX() - boss.prevX;
            double dz = boss.getZ() - boss.prevZ;
            float speed = Math.min((float) Math.sqrt(dx * dx + dz * dz) * 4.0F, 1.0F);
            p.limbAnimator.updateLimbs(speed, 0.4F);

            double bossScale = boss instanceof LivingEntity b ? b.getScale() : 1.0;
            double wanted = cfg.scale * bossScale;
            EntityAttributeInstance inst = p.getAttributeInstance(EntityAttributes.GENERIC_SCALE);
            if (inst != null && inst.getBaseValue() != wanted) {
                inst.setBaseValue(wanted);
            }
        }
        if (!cfg.hideNameTag) {
            proxy.setCustomName(boss.getCustomName());
            proxy.setCustomNameVisible(boss.isCustomNameVisible());
        }
    }

    /** Boss ise cizilecek vekili dondurur (durumu bossla esitlenmis), degilse null. */
    public static Entity proxyFor(Entity boss) {
        if (PROXIES.isEmpty()) return null;
        Entity proxy = PROXIES.get(boss.getId());
        if (proxy == null) return null;
        sync(boss, proxy);
        return proxy;
    }

    private static void sync(Entity boss, Entity proxy) {
        proxy.setPosition(boss.getX(), boss.getY(), boss.getZ());
        proxy.prevX = boss.prevX;
        proxy.prevY = boss.prevY;
        proxy.prevZ = boss.prevZ;
        proxy.lastRenderX = boss.lastRenderX;
        proxy.lastRenderY = boss
