package com.joelmh112.torneocobble.command;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import com.joelmh112.torneocobble.TorneoCobbleMod;
import com.joelmh112.torneocobble.cobblemon.CobblemonPartySnapshotter;
import com.joelmh112.torneocobble.core.RoundRobin;
import com.joelmh112.torneocobble.core.TeamComparator;
import com.joelmh112.torneocobble.core.model.Match;
import com.joelmh112.torneocobble.core.model.Participant;
import com.joelmh112.torneocobble.core.model.PartySnapshot;
import com.joelmh112.torneocobble.core.model.Tournament;
import com.joelmh112.torneocobble.core.model.TournamentState;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext; // si lo usas explícito (opcional)

import net.minecraft.command.argument.EntityArgumentType;
import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
//END DEBUG

public class TorneoCommand {

    private static boolean isAdmin(ServerCommandSource src) {
        return src.hasPermissionLevel(2);
    }

    public static void register(CommandDispatcher<ServerCommandSource> d) {
        d.register(literal("torneo")
                .then(literal("ping")
                        .executes(ctx -> {
                            ctx.getSource().sendFeedback(() -> Text.literal("§aCobbleTournaments OK ✅"), false);
                            return 1;
                        }))
                .then(literal("create")
                        .requires(TorneoCommand::isAdmin)
                        .then(argument("nombre", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    var server = ctx.getSource().getServer();
                                    String name = StringArgumentType.getString(ctx, "nombre");
                                    String id = makeId(name);

                                    TorneoCobbleMod.TOURNAMENTS.createAndActivate(server, id, name);
                                    ctx.getSource().sendFeedback(() -> Text.literal("§aTorneo creado y activo: §f" + name + " §7(id=" + id + ")"), true);
                                    return 1;
                                })))
                .then(literal("open")
                        .requires(TorneoCommand::isAdmin)
                        .executes(ctx -> {
                            var server = ctx.getSource().getServer();
                            TorneoCobbleMod.TOURNAMENTS.load(server);
                            Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();
                            if (t == null) {
                                ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                return 0;
                            }

                            TorneoCobbleMod.TOURNAMENTS.setActiveState(server, TournamentState.OPEN);
                            ctx.getSource().sendFeedback(() -> Text.literal("§aInscripciones abiertas."), true);
                            return 1;
                        }))
                .then(literal("close")
                        .requires(TorneoCommand::isAdmin)
                        .executes(ctx -> {
                            var server = ctx.getSource().getServer();
                            TorneoCobbleMod.TOURNAMENTS.load(server);
                            Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();
                            if (t == null) {
                                ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                return 0;
                            }
                            if (t.state != TournamentState.OPEN) {
                                ctx.getSource().sendError(Text.literal("§cEl torneo no está en inscripciones."));
                                return 0;
                            }

                            TorneoCobbleMod.TOURNAMENTS.setActiveState(server, TournamentState.CREATED);
                            ctx.getSource().sendFeedback(() -> Text.literal("§eInscripciones cerradas."), true);
                            return 1;
                        }))
                .then(literal("end")
                        .requires(TorneoCommand::isAdmin)
                        .executes(ctx -> {
                            var server = ctx.getSource().getServer();
                            TorneoCobbleMod.TOURNAMENTS.load(server);
                            if (TorneoCobbleMod.TOURNAMENTS.getActive() == null) {
                                ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                return 0;
                            }
                            TorneoCobbleMod.TOURNAMENTS.endActive(server);
                            ctx.getSource().sendFeedback(() -> Text.literal("§aTorneo finalizado y guardado en histórico."), true);
                            return 1;
                        }))
                .then(literal("join")
                        .requires(src -> src.getEntity() instanceof ServerPlayerEntity)
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            var server = ctx.getSource().getServer();

                            TorneoCobbleMod.TOURNAMENTS.load(server);
                            Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();
                            if (t == null) {
                                ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                return 0;
                            }
                            if (t.state != TournamentState.OPEN) {
                                ctx.getSource().sendError(Text.literal("§cInscripciones cerradas."));
                                return 0;
                            }

                            UUID pu = player.getUuid();
                            if (t.participants.containsKey(pu)) {
                                ctx.getSource().sendError(Text.literal("§cYa estás inscrito."));
                                return 0;
                            }

                            Participant p = new Participant();
                            p.playerUuid = pu;
                            p.lastKnownName = player.getName().getString();
                            p.registeredAt = System.currentTimeMillis();
                            try {
                                p.snapshot = com.joelmh112.torneocobble.cobblemon.CobblemonPartySnapshotter.snapshot(player);
                            } catch (Exception ex) {
                                ctx.getSource().sendError(Text.literal("§cNo pude leer tu party de Cobblemon. ¿Está Cobblemon instalado en este servidor?"));
                                return 0;
                            }

                            t.participants.put(pu, p);
                            TorneoCobbleMod.TOURNAMENTS.persist(server);

                            ctx.getSource().sendFeedback(() -> Text.literal("§aInscrito. (Snapshot Cobblemon se añade en el siguiente paso)"), false);
                            return 1;
                        }))
                .then(literal("leave")
                        .requires(src -> src.getEntity() instanceof ServerPlayerEntity)
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            var server = ctx.getSource().getServer();

                            TorneoCobbleMod.TOURNAMENTS.load(server);
                            Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();
                            if (t == null) {
                                ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                return 0;
                            }
                            if (t.state != TournamentState.OPEN) {
                                ctx.getSource().sendError(Text.literal("§cSolo puedes salir durante inscripciones."));
                                return 0;
                            }

                            if (t.participants.remove(player.getUuid()) == null) {
                                ctx.getSource().sendError(Text.literal("§cNo estás inscrito."));
                                return 0;
                            }
                            TorneoCobbleMod.TOURNAMENTS.persist(server);
                            ctx.getSource().sendFeedback(() -> Text.literal("§eHas salido del torneo."), false);
                            return 1;
                        }))
                .then(literal("table")
                        .executes(ctx -> {
                            var server = ctx.getSource().getServer();
                            TorneoCobbleMod.TOURNAMENTS.load(server);
                            Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();
                            if (t == null) {
                                ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                return 0;
                            }

                            List<Participant> list = new ArrayList<>(t.participants.values());
                            list.sort(Comparator
                                    .comparingInt((Participant p) -> p.points).reversed()
                                    .thenComparingInt(p -> p.wins).reversed()
                                    .thenComparingInt(p -> p.aliveSum).reversed()
                                    .thenComparing(p -> p.lastKnownName.toLowerCase())
                            );

                            ctx.getSource().sendFeedback(() -> Text.literal("§6=== Tabla: §f" + t.name + " §7[" + t.state + "] §8(Desempate: W, Vivos)"), false);

                            int pos = 1;
                            for (Participant p : list) {
                                int finalPos = pos++;
                                ctx.getSource().sendFeedback(() -> Text.literal(
                                        String.format("§e%02d§7) §f%s §7- Pts:%d W:%d L:%d §8| §bVivos:%d",
                                                finalPos, p.lastKnownName, p.points, p.wins, p.losses, p.aliveSum)
                                ), false);
                            }
                            return 1;
                        }))
                .then(literal("start")
                        .requires(TorneoCommand::isAdmin)
                        .executes(ctx -> {
                            var server = ctx.getSource().getServer();
                            TorneoCobbleMod.TOURNAMENTS.load(server);
                            Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();

                            if (t == null) {
                                ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                return 0;
                            }
                            if (t.participants.size() < 2) {
                                ctx.getSource().sendError(Text.literal("§cSe necesitan al menos 2 participantes."));
                                return 0;
                            }

                            t.state = TournamentState.RUNNING;
                            t.startedAt = System.currentTimeMillis();
                            t.matches = RoundRobin.generateAllPairs(new ArrayList<>(t.participants.keySet()));

                            TorneoCobbleMod.TOURNAMENTS.persist(server);
                            ctx.getSource().sendFeedback(() -> Text.literal("§aTorneo iniciado. Matches generados: §f" + t.matches.size()), true);
                            return 1;
                        }))
                .then(literal("matches")
                        .executes(ctx -> {
                            var server = ctx.getSource().getServer();
                            TorneoCobbleMod.TOURNAMENTS.load(server);
                            Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();

                            if (t == null) {
                                ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                return 0;
                            }
                            if (t.matches == null || t.matches.isEmpty()) {
                                ctx.getSource().sendError(Text.literal("§cAún no hay matches (usa /torneo start)."));
                                return 0;
                            }

                            long pending = t.matches.stream().filter(m -> "PENDING".equals(m.status)).count();
                            long played = t.matches.size() - pending;

                            ctx.getSource().sendFeedback(() -> Text.literal("§6Matches: §f" + played + " jugados§7, §f" + pending + " pendientes"), false);

                            t.matches.stream().limit(30).forEach(m -> {
                                String a = nameOf(t, m.playerA);
                                String b = nameOf(t, m.playerB);

                                String line = "PENDING".equals(m.status)
                                        ? "§7[P] §f" + a + " §7vs §f" + b
                                        : "§a[D] §f" + a + " §7vs §f" + b + " §7-> §f" + nameOf(t, m.winner);

                                ctx.getSource().sendFeedback(() -> Text.literal(line), false);
                            });

                            return 1;
                        }))
                .then(literal("win")
                        .requires(TorneoCommand::isAdmin)
                        .then(argument("winner", EntityArgumentType.player())
                                .then(argument("loser", EntityArgumentType.player())
                                        .executes(ctx -> {
                                            var server = ctx.getSource().getServer();
                                            TorneoCobbleMod.TOURNAMENTS.load(server);
                                            Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();

                                            if (t == null) {
                                                ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                                return 0;
                                            }
                                            if (t.state != TournamentState.RUNNING) {
                                                ctx.getSource().sendError(Text.literal("§cEl torneo no está en RUNNING."));
                                                return 0;
                                            }

                                            var w = EntityArgumentType.getPlayer(ctx, "winner");
                                            var l = EntityArgumentType.getPlayer(ctx, "loser");

                                            return recordResult(ctx.getSource(), t,
                                                    w.getUuid(), l.getUuid(), w.getUuid(),
                                                    3, 0,
                                                    null, null
                                            );
                                        })
                                        .then(argument("aliveW", IntegerArgumentType.integer(0, 6))
                                                .then(argument("aliveL", IntegerArgumentType.integer(0, 6))
                                                        .executes(ctx -> {
                                                            var server = ctx.getSource().getServer();
                                                            TorneoCobbleMod.TOURNAMENTS.load(server);
                                                            Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();

                                                            if (t == null) {
                                                                ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                                                return 0;
                                                            }
                                                            if (t.state != TournamentState.RUNNING) {
                                                                ctx.getSource().sendError(Text.literal("§cEl torneo no está en RUNNING."));
                                                                return 0;
                                                            }

                                                            var w = EntityArgumentType.getPlayer(ctx, "winner");
                                                            var l = EntityArgumentType.getPlayer(ctx, "loser");
                                                            int aliveW = IntegerArgumentType.getInteger(ctx, "aliveW");
                                                            int aliveL = IntegerArgumentType.getInteger(ctx, "aliveL");

                                                            return recordResult(ctx.getSource(), t,
                                                                    w.getUuid(), l.getUuid(), w.getUuid(),
                                                                    3, 0,
                                                                    aliveW, aliveL
                                                            );
                                                        }))))))
                .then(literal("result")
                        .requires(TorneoCommand::isAdmin)
                        .then(argument("playerA", EntityArgumentType.player())
                                .then(argument("playerB", EntityArgumentType.player())
                                        .then(argument("winner", EntityArgumentType.player())
                                                .executes(ctx -> {
                                                    var server = ctx.getSource().getServer();
                                                    TorneoCobbleMod.TOURNAMENTS.load(server);
                                                    Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();

                                                    if (t == null) {
                                                        ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                                        return 0;
                                                    }
                                                    if (t.state != TournamentState.RUNNING) {
                                                        ctx.getSource().sendError(Text.literal("§cEl torneo no está en RUNNING."));
                                                        return 0;
                                                    }

                                                    var a = EntityArgumentType.getPlayer(ctx, "playerA");
                                                    var b = EntityArgumentType.getPlayer(ctx, "playerB");
                                                    var w = EntityArgumentType.getPlayer(ctx, "winner");

                                                    return recordResult(ctx.getSource(), t,
                                                            a.getUuid(), b.getUuid(), w.getUuid(),
                                                            3, 0,
                                                            null, null
                                                    );
                                                })
                                                .then(argument("pW", IntegerArgumentType.integer(0))
                                                        .executes(ctx -> {
                                                            var server = ctx.getSource().getServer();
                                                            TorneoCobbleMod.TOURNAMENTS.load(server);
                                                            Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();

                                                            if (t == null) {
                                                                ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                                                return 0;
                                                            }
                                                            if (t.state != TournamentState.RUNNING) {
                                                                ctx.getSource().sendError(Text.literal("§cEl torneo no está en RUNNING."));
                                                                return 0;
                                                            }

                                                            var a = EntityArgumentType.getPlayer(ctx, "playerA");
                                                            var b = EntityArgumentType.getPlayer(ctx, "playerB");
                                                            var w = EntityArgumentType.getPlayer(ctx, "winner");
                                                            int pW = IntegerArgumentType.getInteger(ctx, "pW");

                                                            return recordResult(ctx.getSource(), t,
                                                                    a.getUuid(), b.getUuid(), w.getUuid(),
                                                                    pW, 0,
                                                                    null, null
                                                            );
                                                        })
                                                        .then(argument("pL", IntegerArgumentType.integer(0))
                                                                .executes(ctx -> {
                                                                    var server = ctx.getSource().getServer();
                                                                    TorneoCobbleMod.TOURNAMENTS.load(server);
                                                                    Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();

                                                                    if (t == null) {
                                                                        ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                                                        return 0;
                                                                    }
                                                                    if (t.state != TournamentState.RUNNING) {
                                                                        ctx.getSource().sendError(Text.literal("§cEl torneo no está en RUNNING."));
                                                                        return 0;
                                                                    }

                                                                    var a = EntityArgumentType.getPlayer(ctx, "playerA");
                                                                    var b = EntityArgumentType.getPlayer(ctx, "playerB");
                                                                    var w = EntityArgumentType.getPlayer(ctx, "winner");
                                                                    int pW = IntegerArgumentType.getInteger(ctx, "pW");
                                                                    int pL = IntegerArgumentType.getInteger(ctx, "pL");

                                                                    return recordResult(ctx.getSource(), t,
                                                                            a.getUuid(), b.getUuid(), w.getUuid(),
                                                                            pW, pL,
                                                                            null, null
                                                                    );
                                                                })
                                                                .then(argument("aliveW", IntegerArgumentType.integer(0, 6))
                                                                        .then(argument("aliveL", IntegerArgumentType.integer(0, 6))
                                                                                .executes(ctx -> {
                                                                                    var server = ctx.getSource().getServer();
                                                                                    TorneoCobbleMod.TOURNAMENTS.load(server);
                                                                                    Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();

                                                                                    if (t == null) {
                                                                                        ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                                                                        return 0;
                                                                                    }
                                                                                    if (t.state != TournamentState.RUNNING) {
                                                                                        ctx.getSource().sendError(Text.literal("§cEl torneo no está en RUNNING."));
                                                                                        return 0;
                                                                                    }

                                                                                    var a = EntityArgumentType.getPlayer(ctx, "playerA");
                                                                                    var b = EntityArgumentType.getPlayer(ctx, "playerB");
                                                                                    var w = EntityArgumentType.getPlayer(ctx, "winner");
                                                                                    int pW = IntegerArgumentType.getInteger(ctx, "pW");
                                                                                    int pL = IntegerArgumentType.getInteger(ctx, "pL");
                                                                                    int aliveW = IntegerArgumentType.getInteger(ctx, "aliveW");
                                                                                    int aliveL = IntegerArgumentType.getInteger(ctx, "aliveL");

                                                                                    return recordResult(ctx.getSource(), t,
                                                                                            a.getUuid(), b.getUuid(), w.getUuid(),
                                                                                            pW, pL,
                                                                                            aliveW, aliveL
                                                                                    );
                                                                                })))))))))
                .then(literal("add")
                        .requires(TorneoCommand::isAdmin)
                        .then(argument("nombre", StringArgumentType.word())
                                .executes(ctx -> {
                                    var server = ctx.getSource().getServer();
                                    TorneoCobbleMod.TOURNAMENTS.load(server);
                                    Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();

                                    if (t == null) {
                                        ctx.getSource().sendError(Text.literal("§cNo hay torneo activo."));
                                        return 0;
                                    }
                                    if (t.state != TournamentState.OPEN) {
                                        ctx.getSource().sendError(Text.literal("§cSolo puedes añadir en OPEN."));
                                        return 0;
                                    }

                                    String name = StringArgumentType.getString(ctx, "nombre");
                                    UUID u = offlineUuid(name);

                                    if (t.participants.containsKey(u)) {
                                        ctx.getSource().sendError(Text.literal("§cEse nombre ya está inscrito (offline)."));
                                        return 0;
                                    }

                                    Participant p = new Participant();
                                    p.playerUuid = u;
                                    p.lastKnownName = name;
                                    p.registeredAt = System.currentTimeMillis();
                                    p.snapshot = null; // luego cobblemon si fuese jugador real

                                    t.participants.put(u, p);
                                    TorneoCobbleMod.TOURNAMENTS.persist(server);

                                    ctx.getSource().sendFeedback(() -> Text.literal("§aAñadido participante offline: §f" + name), true);
                                    return 1;
                                })))
                .then(literal("resultname")
                        .requires(TorneoCommand::isAdmin)
                        .then(argument("playerA", StringArgumentType.word())
                                .then(argument("playerB", StringArgumentType.word())
                                        .then(argument("winner", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    return resultByName(ctx, 3, 0);
                                                })
                                                .then(argument("pW", IntegerArgumentType.integer(0))
                                                        .executes(ctx -> {
                                                            int pW = IntegerArgumentType.getInteger(ctx, "pW");
                                                            return resultByName(ctx, pW, 0);
                                                        })
                                                        .then(argument("pL", IntegerArgumentType.integer(0))
                                                                .executes(ctx -> {
                                                                    int pW = IntegerArgumentType.getInteger(ctx, "pW");
                                                                    int pL = IntegerArgumentType.getInteger(ctx, "pL");
                                                                    return resultByName(ctx, pW, pL);
                                                                })
                                                                .then(argument("aliveW", IntegerArgumentType.integer(0, 6))
                                                                        .executes(ctx -> {
                                                                            int pW = IntegerArgumentType.getInteger(ctx, "pW");
                                                                            int pL = IntegerArgumentType.getInteger(ctx, "pL");
                                                                            int aW = IntegerArgumentType.getInteger(ctx, "aliveW");
                                                                            return resultByName(ctx, pW, pL, aW, null);
                                                                        })
                                                                        .then(argument("aliveL", IntegerArgumentType.integer(0, 6))
                                                                                .executes(ctx -> {
                                                                                    int pW = IntegerArgumentType.getInteger(ctx, "pW");
                                                                                    int pL = IntegerArgumentType.getInteger(ctx, "pL");
                                                                                    int aW = IntegerArgumentType.getInteger(ctx, "aliveW");
                                                                                    int aL = IntegerArgumentType.getInteger(ctx, "aliveL");
                                                                                    return resultByName(ctx, pW, pL, aW, aL);
                                                                                })))))))))
                .then(literal("checkteam")
                        .requires(TorneoCommand::isAdmin)
                        .then(argument("player", EntityArgumentType.player())
                                // /torneo checkteam <player>
                                .executes(ctx -> {
                                    return runCheckTeam(ctx, TeamComparator.Mode.SPECIES_LEVEL_MOVES, false);
                                })
                                // /torneo checkteam <player> <mode>
                                .then(argument("mode", StringArgumentType.word())
                                        .executes(ctx -> {
                                            TeamComparator.Mode mode = parseMode(StringArgumentType.getString(ctx, "mode"));
                                            return runCheckTeam(ctx, mode, false);
                                        })
                                        // /torneo checkteam <player> <mode> <order>
                                        .then(argument("order", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    TeamComparator.Mode mode = parseMode(StringArgumentType.getString(ctx, "mode"));
                                                    boolean order = BoolArgumentType.getBool(ctx, "order");
                                                    return runCheckTeam(ctx, mode, order);
                                                })))))
        );
    }

    private static String makeId(String name) {
        String base = name.toLowerCase().replaceAll("[^a-z0-9_\\-]+", "_");
        return LocalDate.now() + "_" + base;
    }

    private static String nameOf(Tournament t, UUID u) {
        var p = t.participants.get(u);
        return (p != null && p.lastKnownName != null) ? p.lastKnownName : u.toString().substring(0, 8);
    }

    private static int recordResult(ServerCommandSource src, Tournament t,
            UUID playerA, UUID playerB,
            UUID winner,
            int pointsWinner, int pointsLoser,
            Integer aliveWinner, Integer aliveLoser) {

        String matchId = RoundRobin.matchId(playerA, playerB);
        Match m = t.matches.stream().filter(x -> matchId.equals(x.matchId)).findFirst().orElse(null);

        if (m == null) {
            src.sendError(Text.literal("§cEse duelo no existe (¿/torneo start?)."));
            return 0;
        }
        if ("PLAYED".equals(m.status)) {
            src.sendError(Text.literal("§cEse duelo ya está registrado."));
            return 0;
        }

        if (!t.participants.containsKey(playerA) || !t.participants.containsKey(playerB)) {
            src.sendError(Text.literal("§cAmbos jugadores deben estar inscritos."));
            return 0;
        }
        if (!winner.equals(playerA) && !winner.equals(playerB)) {
            src.sendError(Text.literal("§cEl winner debe ser playerA o playerB."));
            return 0;
        }

        UUID loser = winner.equals(playerA) ? playerB : playerA;

        // Guardar match
        m.status = "PLAYED";
        m.winner = winner;
        m.loser = loser;
        m.pointsWinner = pointsWinner;
        m.pointsLoser = pointsLoser;

        // vivos (si se pasan)
        m.aliveWinner = aliveWinner;
        m.aliveLoser = aliveLoser;

        m.reportedBy = (src.getEntity() != null) ? src.getEntity().getUuid() : null;
        m.reportedAt = System.currentTimeMillis();

        // Aplicar puntos/scoreboard
        var pw = t.participants.get(winner);
        var pl = t.participants.get(loser);

        pw.points += pointsWinner;
        pw.wins += 1;

        pl.points += pointsLoser;
        pl.losses += 1;

        // Desempate: acumular vivos
        if (aliveWinner != null) {
            pw.aliveSum += aliveWinner;
        }
        if (aliveLoser != null) {
            pl.aliveSum += aliveLoser;
        }

        // Persistir
        TorneoCobbleMod.TOURNAMENTS.persist(src.getServer());

        String extra = (aliveWinner != null || aliveLoser != null)
                ? " §7(vivos: " + (aliveWinner != null ? aliveWinner : "-") + "/" + (aliveLoser != null ? aliveLoser : "-") + ")"
                : "";

        src.sendFeedback(() -> Text.literal("§aResultado guardado: §f" + nameOf(t, winner) + " §7ganó a §f" + nameOf(t, loser)
                + " §7(+" + pointsWinner + "/+" + pointsLoser + ")" + extra), true);

        // Auto-end si no quedan pendientes
        boolean anyPending = t.matches.stream().anyMatch(mm -> "PENDING".equals(mm.status));
        if (!anyPending) {
            TorneoCobbleMod.TOURNAMENTS.endActive(src.getServer());
            src.sendFeedback(() -> Text.literal("§6Torneo completado: §f" + t.name + " §7(Se han jugado todos los combates)"), true);
        }

        return 1;
    }

    private static TeamComparator.Mode parseMode(String raw) {
        if (raw == null) {
            return TeamComparator.Mode.SPECIES_LEVEL_MOVES;
        }
        return switch (raw.toLowerCase()) {
            case "species_level" ->
                TeamComparator.Mode.SPECIES_LEVEL;
            case "species_level_moves" ->
                TeamComparator.Mode.SPECIES_LEVEL_MOVES;
            case "full" ->
                TeamComparator.Mode.FULL;
            default ->
                TeamComparator.Mode.SPECIES_LEVEL_MOVES;
        };
    }

    private static int runCheckTeam(com.mojang.brigadier.context.CommandContext<ServerCommandSource> ctx,
            TeamComparator.Mode mode, boolean orderMatters) {

        var src = ctx.getSource();
        var server = src.getServer();

        TorneoCobbleMod.TOURNAMENTS.load(server);
        Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();

        if (t == null) {
            src.sendError(Text.literal("§cNo hay torneo activo."));
            return 0;
        }

        // getPlayer puede lanzar CommandSyntaxException
        ServerPlayerEntity target;
        try {
            target = EntityArgumentType.getPlayer(ctx, "player");
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            src.sendError(Text.literal("§cNo pude resolver ese jugador."));
            return 0;
        }

        var participant = t.participants.get(target.getUuid());
        if (participant == null) {
            src.sendError(Text.literal("§cEse jugador no está inscrito en el torneo activo."));
            return 0;
        }
        if (participant.snapshot == null) {
            src.sendError(Text.literal("§cEse jugador no tiene snapshot guardado (¿se inscribió antes de integrar Cobblemon?)."));
            return 0;
        }

        // Leer party actual desde Cobblemon
        PartySnapshot current;
        try {
            current = CobblemonPartySnapshotter.snapshot(target);
        } catch (Exception e) {
            src.sendError(Text.literal("§cNo pude leer la party actual desde Cobblemon."));
            return 0;
        }

        var diffs = TeamComparator.diff(participant.snapshot, current, mode, orderMatters);

        if (diffs.isEmpty()) {
            src.sendFeedback(() -> Text.literal("§aTeam OK §7(" + target.getName().getString()
                    + ", mode=" + mode.name().toLowerCase()
                    + ", order=" + orderMatters + ")"), false);
            return 1;
        }

        src.sendFeedback(() -> Text.literal("§cTeam NO coincide §7(" + target.getName().getString()
                + ", mode=" + mode.name().toLowerCase()
                + ", order=" + orderMatters + ")"), false);

        // Evita lambda con i no-final: construye el string antes
        int limit = Math.min(10, diffs.size());
        for (int i = 0; i < limit; i++) {
            String line = "§7- " + diffs.get(i);
            src.sendFeedback(() -> Text.literal(line), false);
        }

        if (diffs.size() > limit) {
            int more = diffs.size() - limit;
            src.sendFeedback(() -> Text.literal("§7... y " + more + " más"), false);
        }

        return 1;
    }

    //DEBUG
    private static UUID offlineUuid(String name) {
        // Namespace propio para no colisionar con UUIDs reales:
        String key = "offline_torneo_cobble:" + name.toLowerCase();
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }

    private static UUID resolveParticipantUuidByName(Tournament t, String name) {
        // Busca por nombre exacto/ignoring-case en participantes
        for (var e : t.participants.entrySet()) {
            var p = e.getValue();
            if (p != null && p.lastKnownName != null && p.lastKnownName.equalsIgnoreCase(name)) {
                return e.getKey();
            }
        }
        // Si no existe, devuelve null (no lo inventamos aquí)
        return null;
    }

    private static int resultByName(CommandContext<ServerCommandSource> ctx,
            int pointsWinner, int pointsLoser,
            Integer aliveWinner, Integer aliveLoser) {
        var src = ctx.getSource();
        var server = src.getServer();
        TorneoCobbleMod.TOURNAMENTS.load(server);
        Tournament t = TorneoCobbleMod.TOURNAMENTS.getActive();

        if (t == null) {
            src.sendError(Text.literal("§cNo hay torneo activo."));
            return 0;
        }
        if (t.state != TournamentState.RUNNING) {
            src.sendError(Text.literal("§cEl torneo no está en RUNNING."));
            return 0;
        }
        if (t.matches == null || t.matches.isEmpty()) {
            src.sendError(Text.literal("§cNo hay matches. Usa /torneo start."));
            return 0;
        }

        String aName = StringArgumentType.getString(ctx, "playerA");
        String bName = StringArgumentType.getString(ctx, "playerB");
        String wName = StringArgumentType.getString(ctx, "winner");

        UUID a = resolveParticipantUuidByName(t, aName);
        UUID b = resolveParticipantUuidByName(t, bName);
        UUID w = resolveParticipantUuidByName(t, wName);

        if (a == null) {
            src.sendError(Text.literal("§cNo existe participante: " + aName));
            return 0;
        }
        if (b == null) {
            src.sendError(Text.literal("§cNo existe participante: " + bName));
            return 0;
        }
        if (w == null) {
            src.sendError(Text.literal("§cNo existe participante: " + wName));
            return 0;
        }

        return recordResult(src, t, a, b, w, pointsWinner, pointsLoser, aliveWinner, aliveLoser);
    }

    private static int resultByName(CommandContext<ServerCommandSource> ctx, int pW, int pL) {
        return resultByName(ctx, pW, pL, null, null);
    }

    //END DEBUG
}
