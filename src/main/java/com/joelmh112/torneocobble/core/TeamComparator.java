package com.joelmh112.torneocobble.core;

import com.joelmh112.torneocobble.core.model.PartySnapshot;
import com.joelmh112.torneocobble.core.model.PokemonSnapshot;

import java.util.*;
import java.util.stream.Collectors;

public class TeamComparator {

    public enum Mode {
        SPECIES_LEVEL,
        SPECIES_LEVEL_MOVES,
        FULL // incluye ability/nature/item/shiny/form/variant y moves
    }

    public static List<String> diff(PartySnapshot snap, PartySnapshot current, Mode mode, boolean orderMatters) {
        if (snap == null) {
            return List.of("No hay snapshot guardado.");
        }
        if (current == null) {
            return List.of("No se pudo leer la party actual.");
        }
        List<PokemonSnapshot> a = snap.party == null ? List.of() : snap.party;
        List<PokemonSnapshot> b = current.party == null ? List.of() : current.party;

        if (orderMatters) {
            int max = Math.max(a.size(), b.size());
            List<String> diffs = new ArrayList<>();
            for (int i = 0; i < max; i++) {
                PokemonSnapshot pa = i < a.size() ? a.get(i) : null;
                PokemonSnapshot pb = i < b.size() ? b.get(i) : null;
                if (!eq(pa, pb, mode)) {
                    diffs.add("Slot " + (i + 1) + " difiere: " + shorty(pa) + " vs " + shorty(pb));
                }
            }
            return diffs;
        } else {
            // multiset por “key”
            Map<String, Long> ma = a.stream().map(p -> key(p, mode)).collect(Collectors.groupingBy(x -> x, Collectors.counting()));
            Map<String, Long> mb = b.stream().map(p -> key(p, mode)).collect(Collectors.groupingBy(x -> x, Collectors.counting()));

            List<String> diffs = new ArrayList<>();
            Set<String> keys = new HashSet<>();
            keys.addAll(ma.keySet());
            keys.addAll(mb.keySet());
            for (String k : keys) {
                long ca = ma.getOrDefault(k, 0L);
                long cb = mb.getOrDefault(k, 0L);
                if (ca != cb) {
                    diffs.add("Conteo distinto para [" + k + "]: snapshot=" + ca + " actual=" + cb);
                }
            }
            return diffs;
        }
    }

    private static boolean eq(PokemonSnapshot a, PokemonSnapshot b, Mode mode) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        if (!Objects.equals(a.species, b.species)) {
            return false;
        }

        if (mode == Mode.SPECIES_LEVEL || mode == Mode.SPECIES_LEVEL_MOVES || mode == Mode.FULL) {
            if (a.level != b.level) {
                return false;
            }
        }
        if (mode == Mode.SPECIES_LEVEL_MOVES || mode == Mode.FULL) {
            if (!Objects.equals(normMoves(a.moves), normMoves(b.moves))) {
                return false;
            }
        }
        if (mode == Mode.FULL) {
            if (a.shiny != b.shiny) {
                return false;
            }
            if (!Objects.equals(a.ability, b.ability)) {
                return false;
            }
            if (!Objects.equals(a.nature, b.nature)) {
                return false;
            }
            if (!Objects.equals(a.form, b.form)) {
                return false;
            }
            if (!Objects.equals(a.variant, b.variant)) {
                return false;
            }
            if (!Objects.equals(a.heldItem, b.heldItem)) {
                return false;
            }
        }
        return true;
    }

    private static List<String> normMoves(List<String> moves) {
        if (moves == null) {
            return List.of();
        }
        return moves.stream().map(String::toLowerCase).sorted().toList();
    }

    private static String key(PokemonSnapshot p, Mode mode) {
        if (p == null) {
            return "null";
        }
        String base = safe(p.species);
        if (mode == Mode.SPECIES_LEVEL || mode == Mode.SPECIES_LEVEL_MOVES || mode == Mode.FULL) {
            base += "|lvl=" + p.level;
        }
        if (mode == Mode.SPECIES_LEVEL_MOVES || mode == Mode.FULL) {
            base += "|moves=" + normMoves(p.moves);
        }
        if (mode == Mode.FULL) {
            base += "|ab=" + safe(p.ability) + "|nat=" + safe(p.nature) + "|item=" + safe(p.heldItem) + "|shiny=" + p.shiny;
        }
        return base;
    }

    private static String safe(String s) {
        return s == null ? "-" : s;
    }

    private static String shorty(PokemonSnapshot p) {
        return p == null ? "null" : (p.species + " lvl " + p.level);
    }
}
