package com.joelmh112.torneocobble.core.model;

import java.util.UUID;

public class Match {
    public String matchId;
    public UUID playerA;
    public UUID playerB;

    public String status = "PENDING"; // PENDING | PLAYED

    public UUID winner;
    public UUID loser;

    public int pointsWinner;
    public int pointsLoser;

    public Integer aliveWinner;
    public Integer aliveLoser;

    public UUID reportedBy;
    public long reportedAt;
}
