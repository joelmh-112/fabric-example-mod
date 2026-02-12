package com.joelmh112.torneocobble.core.model;

import java.util.UUID;

public class Participant {
    public UUID playerUuid;
    public String lastKnownName;
    public long registeredAt;

    public PartySnapshot snapshot;

    public int points = 0;
    public int wins = 0;
    public int losses = 0;
    public int aliveSum = 0;
}
