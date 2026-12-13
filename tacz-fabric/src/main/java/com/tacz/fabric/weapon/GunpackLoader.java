package com.tacz.fabric.weapon;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Registry and TACZ-compatible JSON gunpack loader.
 * Loads all 70 bundled TACZ weapons from classpath data/tacz_fabric/guns/
 * plus any external TACZ gunpack JSONs from config/tacz_fabric/custom/.
 */
public final class GunpackLoader {
    private static final Map<String, WeaponDefinition> WEAPONS = new LinkedHashMap<>();

    private GunpackLoader() {}

    public static void initDefaults() {
        WEAPONS.clear();

        // 1. Load all bundled TACZ weapons from data/tacz_fabric/guns/manifest.json
        try (InputStream manifestStream = GunpackLoader.class.getResourceAsStream("/data/tacz_fabric/guns/manifest.json")) {
            if (manifestStream != null) {
                String manifestJson = new String(manifestStream.readAllBytes(), StandardCharsets.UTF_8);
                JsonArray arr = JsonParser.parseString(manifestJson).getAsJsonArray();
                for (JsonElement el : arr) {
                    String gunPath = el.getAsString();
                    try (InputStream gs = GunpackLoader.class.getResourceAsStream("/data/tacz_fabric/guns/" + gunPath + "_data.json")) {
                        if (gs != null) {
                            String raw = new String(gs.readAllBytes(), StandardCharsets.UTF_8);
                            String display = gunPath.replace('_', ' ').toUpperCase(Locale.ROOT);
                            WeaponDefinition def = parseTaczGunJson("tacz_fabric:" + gunPath, display, raw);
                            register(def);
                        }
                    } catch (Exception ignored) {}
                }
            }
        } catch (Exception ignored) {}

        // 2. Fallback defaults if manifest is absent
        if (!WEAPONS.containsKey("tacz_fabric:ak47")) {
            register(new WeaponDefinition(
                    "tacz_fabric:ak47", "AK-47 Assault Rifle", "tacz_fabric:762x39",
                    600, 30, new int[]{34, 37, 40}, BoltType.CLOSED_BOLT,
                    List.of(FireMode.AUTO, FireMode.SEMI),
                    9.0f, 250.0f, 0.15f, 0.02f, 0.25f, 1.5f, 1, 1,
                    3.2f, 0.35f, 1.35f, 0.45f, 0.22f, 2.0f, 2.6f,
                    List.of(
                            new WeaponDefinition.DistanceDamageTier(30f, 9.0f),
                            new WeaponDefinition.DistanceDamageTier(60f, 7.5f),
                            new WeaponDefinition.DistanceDamageTier(Float.MAX_VALUE, 6.0f)
                    )
            ));
        }
    }

    public static void register(WeaponDefinition def) {
        WEAPONS.put(def.id(), def);
    }

    public static WeaponDefinition get(String id) {
        return WEAPONS.get(id);
    }

    public static Collection<WeaponDefinition> all() {
        return Collections.unmodifiableCollection(WEAPONS.values());
    }

    /**
     * Parses a TACZ-format gun_data.json string (supports // line comments) into a WeaponDefinition.
     */
    public static WeaponDefinition parseTaczGunJson(String id, String displayName, String jsonContent) {
        JsonReader reader = new JsonReader(new StringReader(jsonContent));
        reader.setStrictness(Strictness.LENIENT);
        JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();

        String rawAmmo = root.has("ammo") ? root.get("ammo").getAsString() : "tacz_fabric:762x39";
        String ammoId = normalizeAmmoId(rawAmmo);
        int magCap = root.has("ammo_amount") ? root.get("ammo_amount").getAsInt() : 30;
        int rpm = root.has("rpm") ? root.get("rpm").getAsInt() : 600;
        BoltType bolt = root.has("bolt") ? BoltType.fromString(root.get("bolt").getAsString()) : BoltType.CLOSED_BOLT;

        int[] extMags = new int[]{magCap + 5, magCap + 10, magCap + 15};
        if (root.has("extended_mag_ammo_amount") && root.get("extended_mag_ammo_amount").isJsonArray()) {
            JsonArray arr = root.getAsJsonArray("extended_mag_ammo_amount");
            extMags = new int[arr.size()];
            for (int i = 0; i < arr.size(); i++) extMags[i] = arr.get(i).getAsInt();
        }

        List<FireMode> fireModes = new ArrayList<>();
        if (root.has("fire_mode") && root.get("fire_mode").isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray("fire_mode")) {
                fireModes.add(FireMode.fromString(el.getAsString()));
            }
        }
        if (fireModes.isEmpty()) fireModes.add(FireMode.SEMI);

        float damage = 8.0f, speed = 220.0f, gravity = 0.15f, friction = 0.02f;
        float armorIgnore = 0.15f, headshot = 1.5f;
        int pierce = 1, pellets = 1;
        List<WeaponDefinition.DistanceDamageTier> falloff = new ArrayList<>();

        if (root.has("bullet") && root.get("bullet").isJsonObject()) {
            JsonObject b = root.getAsJsonObject("bullet");
            if (b.has("damage")) damage = b.get("damage").getAsFloat();
            if (b.has("speed")) speed = b.get("speed").getAsFloat();
            if (b.has("gravity")) gravity = b.get("gravity").getAsFloat();
            if (b.has("friction")) friction = b.get("friction").getAsFloat();
            if (b.has("pierce")) pierce = Math.max(1, b.get("pierce").getAsInt());
            if (b.has("bullet_amount")) pellets = Math.max(1, b.get("bullet_amount").getAsInt());
            if (b.has("extra_damage") && b.get("extra_damage").isJsonObject()) {
                JsonObject ex = b.getAsJsonObject("extra_damage");
                if (ex.has("armor_ignore")) armorIgnore = ex.get("armor_ignore").getAsFloat();
                if (ex.has("head_shot_multiplier")) headshot = ex.get("head_shot_multiplier").getAsFloat();
                if (ex.has("damage_adjust") && ex.get("damage_adjust").isJsonArray()) {
                    for (JsonElement el : ex.getAsJsonArray("damage_adjust")) {
                        JsonObject t = el.getAsJsonObject();
                        float dist = "infinite".equalsIgnoreCase(t.get("distance").getAsString())
                                ? Float.MAX_VALUE : t.get("distance").getAsFloat();
                        falloff.add(new WeaponDefinition.DistanceDamageTier(dist, t.get("damage").getAsFloat()));
                    }
                }
            }
        }
        if (falloff.isEmpty()) {
            falloff.add(new WeaponDefinition.DistanceDamageTier(Float.MAX_VALUE, damage));
        }

        float adsTime = root.has("aim_time") ? root.get("aim_time").getAsFloat() : 0.22f;
        return new WeaponDefinition(
                id, displayName, ammoId, rpm, magCap, extMags, bolt, fireModes,
                damage, speed, gravity, friction, armorIgnore, headshot, pierce, pellets,
                pellets > 1 ? 5.5f : 3.0f, pellets > 1 ? 3.5f : 0.35f,
                damage > 16 ? 2.8f : 1.15f, 0.4f, adsTime, 2.0f, 2.6f, falloff
        );
    }

    private static String normalizeAmmoId(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.contains("12g")) return "tacz_fabric:12g";
        if (lower.contains("338") || lower.contains("50bmg") || lower.contains("30_06") || lower.contains("762x54")) return "tacz_fabric:338";
        if (lower.contains("9mm") || lower.contains("45acp") || lower.contains("57x28") || lower.contains("357")) return "tacz_fabric:9mm";
        if (lower.contains("556") || lower.contains("545") || lower.contains("58x42") || lower.contains("68x51")) return "tacz_fabric:556x45";
        return "tacz_fabric:762x39";
    }

    public static int loadExternalGunpacks(Path customDir) {
        if (!Files.exists(customDir)) {
            try {
                Files.createDirectories(customDir);
            } catch (IOException ignored) {}
            return 0;
        }
        int loaded = 0;
        try (var stream = Files.walk(customDir)) {
            for (Path p : stream.filter(f -> f.toString().endsWith("_data.json")).toList()) {
                try {
                    String content = Files.readString(p);
                    String baseName = p.getFileName().toString().replace("_data.json", "");
                    WeaponDefinition def = parseTaczGunJson("custom:" + baseName, baseName.toUpperCase(Locale.ROOT), content);
                    register(def);
                    loaded++;
                } catch (Exception ignored) {}
            }
        } catch (IOException ignored) {}
        return loaded;
    }
}
