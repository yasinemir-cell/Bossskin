package com.bossskin;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class BossSkinCommands {
    private BossSkinCommands() {
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher, CommandRegistryAccess registryAccess) {
        dispatcher.register(ClientCommandManager.literal("bossskin")
                .then(ClientCommandManager.literal("inspect")
                        .executes(ctx -> inspect(ctx.getSource())))
                .then(ClientCommandManager.literal("list")
                        .executes(ctx -> list(ctx.getSource())))
                .then(ClientCommandManager.literal("reload")
                        .executes(ctx -> reload(ctx.getSource())))
                .then(ClientCommandManager.literal("toggle")
                        .executes(ctx -> toggle(ctx.getSource())))
                .then(ClientCommandManager.literal("add")
                        .then(ClientCommandManager.argument("isim", StringArgumentType.greedyString())
                                .executes(ctx -> add(ctx.getSource(), StringArgumentType.getString(ctx, "isim")))))
                .then(ClientCommandManager.literal("remove")
                        .then(ClientCommandManager.argument("isim", StringArgumentType.greedyString())
                                .executes(ctx -> remove(ctx.getSource(), StringArgumentType.getString(ctx, "isim")))))
        );
    }

    private static int inspect(FabricClientCommandSource src) {
        ClientPlayerEntity player = src.getPlayer();
        ClientWorld world = src.getWorld();
        List<Entity> nearby = new ArrayList<>();
        for (Entity e : world.getEntities()) {
            if (e != player && e.squaredDistanceTo(player) <= 12.0 * 12.0) {
                nearby.add(e);
            }
        }
        nearby.sort(Comparator.comparingDouble((Entity e) -> e.squaredDistanceTo(player)));

        if (nearby.isEmpty()) {
            src.sendFeedback(Text.literal("12 blok icinde entity yok."));
            return 0;
        }
        src.sendFeedback(Text.literal("Yakindaki entity'ler (tip | isim | mesafe):"));
        int shown = Math.min(nearby.size(), 15);
        for (int i = 0; i < shown; i++) {
            Entity e = nearby.get(i);
            Text name = e.getCustomName();
            String line = Registries.ENTITY_TYPE.getId(e.getType())
                    + " | " + (name == null ? "-" : name.getString())
                    + " | " + String.format("%.1f", Math.sqrt(e.squaredDistanceTo(player)))
                    + (BossSkinManager.isBoss(e) ? "  [BOSS]" : "");
            src.sendFeedback(Text.literal(line));
        }
        return shown;
    }

    private static int list(FabricClientCommandSource src) {
        BossSkinConfig cfg = BossSkinClient.config;
        src.sendFeedback(Text.literal("Acik: " + cfg.enabled + " | mob: " + cfg.replacement));
        src.sendFeedback(Text.literal("Isimler: " + (cfg.bossNames.isEmpty() ? "(bos)" : String.join(", ", cfg.bossNames))));
        src.sendFeedback(Text.literal("Tipler: " + (cfg.bossEntityTypes.isEmpty() ? "(bos)" : String.join(", ", cfg.bossEntityTypes))));
        return 1;
    }

    private static int reload(FabricClientCommandSource src) {
        BossSkinClient.config = BossSkinConfig.load();
        BossSkinManager.reset();
        src.sendFeedback(Text.literal("Config yeniden yuklendi."));
        return 1;
    }

    private static int toggle(FabricClientCommandSource src) {
        BossSkinConfig cfg = BossSkinClient.config;
        cfg.enabled = !cfg.enabled;
        cfg.save();
        BossSkinManager.reset();
        src.sendFeedback(Text.literal("Boss Skin: " + (cfg.enabled ? "acik" : "kapali")));
        return 1;
    }

    private static int add(FabricClientCommandSource src, String text) {
        String t = text.trim();
        if (t.isEmpty()) return 0;
        BossSkinConfig cfg = BossSkinClient.config;
        if (!cfg.bossNames.contains(t)) {
            cfg.bossNames.add(t);
        }
        cfg.normalize();
        cfg.save();
        BossSkinManager.reset();
        src.sendFeedback(Text.literal("Eklendi: " + t));
        return 1;
    }

    private static int remove(FabricClientCommandSource src, String text) {
        String t = text.trim();
        BossSkinConfig cfg = BossSkinClient.config;
        boolean removed = cfg.bossNames.removeIf(n -> n != null && n.trim().equalsIgnoreCase(t));
        cfg.normalize();
        cfg.save();
        BossSkinManager.reset();
        src.sendFeedback(Text.literal(removed ? "Silindi: " + t : "Listede yok: " + t));
        return removed ? 1 : 0;
    }
}
