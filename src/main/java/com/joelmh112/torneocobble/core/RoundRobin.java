package com.joelmh112.torneocobble.core;

import com.joelmh112.torneocobble.core.model.Match;

import java.util.*;

public class RoundRobin {

    public static List<Match> generateAllPairs(List<UUID> players) {
        List<UUID> list = new ArrayList<>(players);
        list.sort(Comparator.comparing(UUID::toString));

        List<Match> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            for (int j = i + 1; j < list.size(); j++) {
                UUID a = list.get(i);
                UUID b = list.get(j);

                Match m = new Match();
                m.playerA = a;
                m.playerB = b;
                m.matchId = matchId(a, b);
                m.status = "PENDING";
                out.add(m);
            }
        }
        return out;
    }

    public static String matchId(UUID a, UUID b) {
        String sa = a.toString(), sb = b.toString();
        return (sa.compareTo(sb) <= 0) ? sa + "__" + sb : sb + "__" + sa;
    }
}
