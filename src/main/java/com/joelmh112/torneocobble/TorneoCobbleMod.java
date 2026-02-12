package com.joelmh112.torneocobble;

import com.joelmh112.torneocobble.command.TorneoCommand;
import com.joelmh112.torneocobble.core.TournamentManager;
import com.joelmh112.torneocobble.npc.RegistrarNpcListener;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

public class TorneoCobbleMod implements ModInitializer {
    public static TournamentManager TOURNAMENTS;

    @Override
    public void onInitialize() {
        TOURNAMENTS = new TournamentManager();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            TorneoCommand.register(dispatcher);
        });

        RegistrarNpcListener.register();
    }
}
