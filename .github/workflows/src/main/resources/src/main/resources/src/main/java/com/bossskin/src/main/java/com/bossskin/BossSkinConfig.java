package com.bossskin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** config/bossskin.json */
public class BossSkinConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public String _help = "bossNames: boss isminde gecen kelimeler (buyuk/kucuk harf onemsiz, renk kodlari yok sayilir). "
            + "bossEntityTypes: entity tipine gore boss (orn. minecraft:zombie). "
            + "minMaxHealth: 0 degilse bu veya daha fazla maksimum cani olan her canli boss sayilir. "
            + "replacement: boss yerine cizilecek mob. scale: boyut carpani. "
            + "hideNameTag: boss isim etiketini gizle. "
            + "hideModelParts: boss cevresindeki model parcalarini (partEntityTypes) partRadius blok icinde gizle. "
            + "Komutlar: /bossskin inspect | add <isim> | remove <isim> | list | reload | toggle";

    public boolean enabled = true;
    public String replacement = "minecraft:skeleton";
    public List<String> bossNames = new ArrayList<>();
    public List<String> bossEntityTypes = new ArrayList<>();
    public double minMaxHealth = 0;
    public double scale = 1.0;
    public boolean hideNameTag = true;
    public boolean hideModelParts = true;
    public double partRadius = 6.0;
    public List<String> partEntityTypes = new ArrayList<>(List.of(
            "minecraft:armor_stand",
            "minecraft:item_display",
            "minecraft:block_display",
            "minecraft:text_display"
    ));

    private transient List<String> namesLower = new ArrayList<>();
    private transient Set<EntityType<?>> bossTypes = new HashSet<>();
    private transient Set<EntityType<?>> partTypes = new HashSet<>();
    private transient EntityType<?> replacementType = EntityType.SKELETON;

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("bossskin.json");
    }

    public static BossSkinConfig load() {
        BossSkinConfig cfg = null;
        Path path = path();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                cfg = GSON.fromJson(reader, BossSkinConfig.class);
            } catch (Exception e) {
                BossSkinClient.LOGGER.error("Config okunamadi, varsayilan kullaniliyor", e);
            }
        }
        if (cfg == null) {
            cfg = new BossSkinConfig();
        }
        cfg.normalize();
        cfg.save();
        return cfg;
    }

    public void save() {
        Path path = path();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            BossSkinClient.LOGGER.error("Config kaydedilemedi", e);
        }
    }

    public void normalize() {
        if (bossNames == null) bossNames = new ArrayList<>();
        if (bossEntityTypes == null) bossEntityTypes = new ArrayList<>();
        if (partEntityTypes == null) partEntityTypes = new ArrayList<>();
        if (replacement == null) replacement = "minecraft:skeleton";
        if (partRadius <= 0) partRadius = 6.0;
        if (scale <= 0) scale = 1.0;

        namesLower = new ArrayList<>();
        for (String n : bossNames) {
            if (n != null && !n.isBlank()) {
                namesLower.add(n.trim().toLowerCase(Locale.ROOT));
            }
        }
        bossTypes = resolve(bossEntityTypes);
        partTypes = resolve(partEntityTypes);

        Identifier id = Identifier.tryParse(replacement.trim());
        if (id != null && Registries.ENTITY_TYPE.containsId(id)) {
            replacementType = Registries.ENTITY_TYPE.get(id);
        } else {
            replacementType = EntityType.SKELETON;
        }
    }

    private static Set<EntityType<?>> resolve(List<String> ids) {
        Set<EntityType<?>> set = new HashSet<>();
        for (String s : ids) {
            if (s == null) continue;
            Identifier id = Identifier.tryParse(s.trim());
            if (id != null && Registries.ENTITY_TYPE.containsId(id)) {
                set.add(Registries.ENTITY_TYPE.get(id));
            }
        }
        return set;
    }

    public boolean matchesName(String plainName) {
        if (namesLower.isEmpty()) return false;
        String s = plainName.replaceAll("\u00a7.", "").toLowerCase(Locale.ROOT);
        for (String n : namesLower) {
            if (s.contains(n)) return true;
        }
        return false;
    }

    public boolean isBossType(EntityType<?> type) {
        return bossTypes.contains(type);
    }

    public boolean isPartType(EntityType<?> type) {
        return partTypes.contains(type);
    }

    public EntityType<?> replacementType() {
        return replacementType;
    }
  }
