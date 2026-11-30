package com.example.stasisrods;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Saves each player's Stasis coordinates in the world folder (stasisrods_coords.json). */
public final class StasisStore {
    public static class Spot {
        public String dim = "overworld"; // overworld | nether | end
        public double x, y, z;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Map<String, Spot> spots = new HashMap<>();
    private static Path file;

    private StasisStore() {}

    public static void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("stasisrods_coords.json");
        spots = new HashMap<>();
        try {
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file)) {
                    Map<String, Spot> loaded = GSON.fromJson(r, new TypeToken<Map<String, Spot>>() {}.getType());
                    if (loaded != null) spots = loaded;
                }
            }
        } catch (Exception e) {
            StasisRods.LOGGER.error("Could not read stasis coordinates", e);
        }
    }

    private static void save() {
        if (file == null) return;
        try (Writer w = Files.newBufferedWriter(file)) {
            GSON.toJson(spots, w);
        } catch (Exception e) {
            StasisRods.LOGGER.error("Could not save stasis coordinates", e);
        }
    }

    public static void set(UUID player, ServerLevel level, double x, double y, double z) {
        Spot s = new Spot();
        if (level.dimension() == Level.NETHER) s.dim = "nether";
        else if (level.dimension() == Level.END) s.dim = "end";
        else s.dim = "overworld";
        s.x = x;
        s.y = y;
        s.z = z;
        spots.put(player.toString(), s);
        save();
    }

    public static Spot get(UUID player) {
        return spots.get(player.toString());
    }

    public static ServerLevel levelOf(MinecraftServer server, Spot s) {
        return switch (s.dim) {
            case "nether" -> server.getLevel(Level.NETHER);
            case "end" -> server.getLevel(Level.END);
            default -> server.getLevel(Level.OVERWORLD);
        };
    }
}
