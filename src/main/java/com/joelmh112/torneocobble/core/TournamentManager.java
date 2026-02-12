package com.joelmh112.torneocobble.core;

import com.joelmh112.torneocobble.core.model.Tournament;
import com.joelmh112.torneocobble.core.model.TournamentState;
import com.joelmh112.torneocobble.storage.TournamentIndex;
import com.joelmh112.torneocobble.storage.TournamentStorage;
import net.minecraft.server.MinecraftServer;

import java.io.IOException;

public class TournamentManager {
    private final TournamentStorage storage = new TournamentStorage();

    private TournamentIndex index = new TournamentIndex();
    private Tournament active = null;

    public Tournament getActive() { return active; }

    public void load(MinecraftServer server) {
        try {
            index = storage.loadIndex(server);
            active = (index.activeTournamentId != null)
                    ? storage.loadTournament(server, index.activeTournamentId)
                    : null;
        } catch (IOException e) {
            index = new TournamentIndex();
            active = null;
        }
    }

    public void persist(MinecraftServer server) {
        try {
            if (active != null) storage.saveTournament(server, active);
            storage.saveIndex(server, index);
        } catch (IOException ignored) {}
    }

    public Tournament createAndActivate(MinecraftServer server, String id, String name) {
        load(server);

        Tournament t = new Tournament();
        t.id = id;
        t.name = name;
        t.state = TournamentState.CREATED;
        t.createdAt = System.currentTimeMillis();

        if (!index.tournamentIds.contains(id)) index.tournamentIds.add(id);

        index.activeTournamentId = id;
        active = t;

        persist(server);
        return t;
    }

    public void setActiveState(MinecraftServer server, TournamentState state) {
        if (active == null) return;
        active.state = state;
        long now = System.currentTimeMillis();
        if (state == TournamentState.OPEN) active.openedAt = now;
        if (state == TournamentState.RUNNING) active.startedAt = now;
        if (state == TournamentState.ENDED) active.endedAt = now;
        persist(server);
    }

    public void endActive(MinecraftServer server) {
        if (active == null) return;
        setActiveState(server, TournamentState.ENDED);
        index.activeTournamentId = null;
        persist(server);
        active = null;
    }
}
