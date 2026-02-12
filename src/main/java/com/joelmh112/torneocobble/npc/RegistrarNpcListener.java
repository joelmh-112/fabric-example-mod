package com.joelmh112.torneocobble.npc;

import com.joelmh112.torneocobble.TorneoCobbleMod;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.*;
import net.minecraft.util.ActionResult;

public class RegistrarNpcListener {

    public static void register() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient()) return ActionResult.PASS;
            if (!(player instanceof ServerPlayerEntity sp)) return ActionResult.PASS;

            if (!entity.getCommandTags().contains("torneo_registrador")) return ActionResult.PASS;

            showMenu(sp);
            return ActionResult.SUCCESS;
        });
    }

    private static void showMenu(ServerPlayerEntity p) {
        var server = p.getServer();
        TorneoCobbleMod.TOURNAMENTS.load(server);
        var t = TorneoCobbleMod.TOURNAMENTS.getActive();

        p.sendMessage(Text.literal("§6=== Registrador de Torneos ==="), false);
        if (t == null) {
            p.sendMessage(Text.literal("§7No hay torneo activo."), false);
            return;
        }

        p.sendMessage(Text.literal("§eTorneo activo: §f" + t.name + " §7[" + t.state + "]"), false);

        MutableText line = click("§a[Inscribirse]", "/torneo join")
            .append(Text.literal("  "))
            .append(click("§e[Tabla]", "/torneo table"))
            .append(Text.literal("  "))
            .append(click("§b[Matches]", "/torneo matches"));

        p.sendMessage(line, false);
        p.sendMessage(Text.literal("§7Reglas: todos vs todos, 1 combate por emparejamiento."), false);
    }

    private static MutableText click(String label, String cmd) {
        return Text.literal(label).setStyle(Style.EMPTY
            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal(cmd))));
    }
}
