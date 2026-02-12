package com.joelmh112.torneocobble.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.joelmh112.torneocobble.core.model.Tournament;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class TournamentStorage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Path dir(MinecraftServer server) {
        return server.getSavePath(WorldSavePath.ROOT).resolve("tournaments");
    }

    public void ensureDir(MinecraftServer server) throws IOException {
        Files.createDirectories(dir(server));
    }

    public TournamentIndex loadIndex(MinecraftServer server) throws IOException {
        ensureDir(server);
        Path file = dir(server).resolve("index.json");
        if (!Files.exists(file)) return new TournamentIndex();
        String json = Files.readString(file, StandardCharsets.UTF_8);
        TournamentIndex idx = GSON.fromJson(json, TournamentIndex.class);
        return idx != null ? idx : new TournamentIndex();
    }

    public void saveIndex(MinecraftServer server, TournamentIndex index) throws IOException {
        ensureDir(server);
        Path file = dir(server).resolve("index.json");
        Files.writeString(file, GSON.toJson(index), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    public Tournament loadTournament(MinecraftServer server, String id) throws IOException {
        ensureDir(server);
        Path file = dir(server).resolve(id + ".json");
        if (!Files.exists(file)) return null;
        String json = Files.readString(file, StandardCharsets.UTF_8);
        return GSON.fromJson(json, Tournament.class);
    }

    public void saveTournament(MinecraftServer server, Tournament t) throws IOException {
        ensureDir(server);
        Path file = dir(server).resolve(t.id + ".json");
        Files.writeString(file, GSON.toJson(t), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }
}
