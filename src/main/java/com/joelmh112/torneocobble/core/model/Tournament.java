package com.joelmh112.torneocobble.core.model;

import java.util.*;

public class Tournament {
    public String id;
    public String name;
    public TournamentState state = TournamentState.CREATED;

    public long createdAt;
    public long openedAt;
    public long startedAt;
    public long endedAt;

    public Map<UUID, Participant> participants = new HashMap<>();
    public List<Match> matches = new ArrayList<>();
}
