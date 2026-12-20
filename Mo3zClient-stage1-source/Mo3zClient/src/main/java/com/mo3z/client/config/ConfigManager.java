package com.mo3z.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mo3z.client.module.Module;
import com.mo3z.client.module.ModuleManager;
import com.mo3z.client.module.setting.Setting;
import com.mo3z.client.utils.Log;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Saves and loads module state as JSON, with multiple named profiles.
 * <p>
 * Layout: {@code <root>/meta.json} (active profile) and {@code <root>/profiles/<name>.json}.
 * Saving is debounced: {@link #markDirty()} schedules a write, {@link #tick()} performs it once changes
 * have been quiet for a moment, and {@link #flush()} forces it (call on shutdown). Files are written
 * atomically so a crash cannot leave a half-written profile.
 */
public final class ConfigManager {
    public static final int FORMAT_VERSION = 1;
    public static final String DEFAULT_PROFILE = "default";

    private static final Pattern PROFILE_NAME = Pattern.compile("[A-Za-z0-9 _-]{1,32}");
    private static final long SAVE_DELAY_MS = 2000L;

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Path profilesDir;
    private final Path metaFile;
    private final ModuleManager modules;
    private final Map<String, ConfigSection> sections = new LinkedHashMap<>();

    private String activeProfile = DEFAULT_PROFILE;
    private boolean loading;
    private boolean dirty;
    private long lastChangeMs;

    public ConfigManager(Path rootDir, ModuleManager modules) {
        Objects.requireNonNull(rootDir, "rootDir");
        this.profilesDir = rootDir.resolve("profiles");
        this.metaFile = rootDir.resolve("meta.json");
        this.modules = Objects.requireNonNull(modules, "modules");
    }

    /** Registers extra per-profile data (e.g. HUD positions). Call before {@link #init()}. */
    public void registerSection(String key, ConfigSection section) {
        if (sections.putIfAbsent(key, Objects.requireNonNull(section, "section")) != null) {
            throw new IllegalArgumentException("Duplicate config section: " + key);
        }
    }

    /** Creates folders and loads the active profile. Never throws: problems are logged and defaults are used. */
    public void init() {
        try {
            Files.createDirectories(profilesDir);
        } catch (IOException e) {
            Log.error("Could not create config folder " + profilesDir, e);
            return;
        }
        activeProfile = readActiveProfile();
        load(activeProfile);
    }

    public String getActiveProfile() {
        return activeProfile;
    }

    // ---------------------------------------------------------------- auto-save

    public void markDirty() {
        if (loading) {
            return;
        }
        dirty = true;
        lastChangeMs = System.currentTimeMillis();
    }

    /** Call every client tick. Writes the profile once changes have settled. */
    public void tick() {
        if (dirty && System.currentTimeMillis() - lastChangeMs >= SAVE_DELAY_MS) {
            save();
        }
    }

    /** Writes immediately if there are unsaved changes. */
    public void flush() {
        if (dirty) {
            save();
        }
    }

    /** Writes the active profile now. Returns true on success. */
    public boolean save() {
        try {
            Files.createDirectories(profilesDir);
            writeAtomic(profileFile(activeProfile), gson.toJson(serialize()));
            dirty = false;
            return true;
        } catch (IOException | RuntimeException e) {
            Log.error("Could not save profile '" + activeProfile + "'", e);
            lastChangeMs = System.currentTimeMillis(); // retry after the normal delay, not every tick
            return false;
        }
    }

    // ---------------------------------------------------------------- profiles

    public List<String> listProfiles() {
        List<String> names = new ArrayList<>();
        if (Files.isDirectory(profilesDir)) {
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(profilesDir, "*.json")) {
                for (Path path : stream) {
                    String file = path.getFileName().toString();
                    names.add(file.substring(0, file.length() - ".json".length()));
                }
            } catch (IOException e) {
                Log.warn("Could not list profiles", e);
            }
        }
        if (!names.contains(activeProfile)) {
            names.add(activeProfile);
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    /** Creates a new profile as a copy of the current state. */
    public void createProfile(String name) throws IOException {
        requireValidName(name);
        Path file = profileFile(name);
        if (Files.exists(file)) {
            throw new IllegalArgumentException("Profile already exists: " + name);
        }
        Files.createDirectories(profilesDir);
        writeAtomic(file, gson.toJson(serialize()));
    }

    /** Saves the current profile, then loads {@code name}. */
    public void switchProfile(String name) throws IOException {
        requireValidName(name);
        if (!Files.exists(profileFile(name))) {
            throw new IllegalArgumentException("Profile does not exist: " + name);
        }
        if (!save()) {
            throw new IOException("Could not save profile '" + activeProfile + "' before switching");
        }
        activeProfile = name;
        writeMeta();
        load(name);
    }

    public void deleteProfile(String name) throws IOException {
        requireValidName(name);
        if (name.equals(activeProfile) || name.equals(DEFAULT_PROFILE)) {
            throw new IllegalArgumentException("The active or default profile cannot be deleted");
        }
        Files.deleteIfExists(profileFile(name));
    }

    public static boolean isValidProfileName(String name) {
        return name != null && PROFILE_NAME.matcher(name).matches();
    }

    // ---------------------------------------------------------------- internals

    private void load(String profile) {
        loading = true;
        try {
            resetAll();
            Path file = profileFile(profile);
            if (!Files.exists(file)) {
                dirty = true; // create the file with defaults on the next save
                lastChangeMs = System.currentTimeMillis();
                return;
            }
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (!parsed.isJsonObject()) {
                    throw new IllegalStateException("Profile root is not a JSON object");
                }
                apply(parsed.getAsJsonObject());
                dirty = false;
            } catch (IOException | RuntimeException e) {
                Log.error("Profile '" + profile + "' is unreadable and was backed up; using defaults", e);
                backupCorrupt(file);
                resetAll();
                dirty = true;
                lastChangeMs = System.currentTimeMillis();
            }
        } finally {
            loading = false;
        }
    }

    private void resetAll() {
        for (Module module : modules.getAll()) {
            module.resetToDefaults();
        }
        for (ConfigSection section : sections.values()) {
            section.load(null);
        }
    }

    private void apply(JsonObject root) {
        JsonObject moduleData = objectOrNull(root.get("modules"));
        if (moduleData != null) {
            for (Module module : modules.getAll()) {
                JsonObject entry = objectOrNull(moduleData.get(module.getName()));
                if (entry != null) {
                    applyModule(module, entry);
                }
            }
        }
        JsonObject sectionData = objectOrNull(root.get("sections"));
        for (Map.Entry<String, ConfigSection> entry : sections.entrySet()) {
            JsonElement data = sectionData == null ? null : sectionData.get(entry.getKey());
            try {
                entry.getValue().load(data);
            } catch (RuntimeException e) {
                Log.warn("Could not load config section '" + entry.getKey() + "'", e);
                entry.getValue().load(null);
            }
        }
    }

    private void applyModule(Module module, JsonObject entry) {
        JsonObject settingData = objectOrNull(entry.get("settings"));
        if (settingData != null) {
            for (Setting<?> setting : module.getSettings()) {
                JsonElement value = settingData.get(setting.getName());
                if (value == null || value.isJsonNull()) {
                    continue;
                }
                try {
                    setting.fromJson(value);
                } catch (RuntimeException e) {
                    Log.warn("Ignored invalid value for " + module.getName() + "." + setting.getName(), e);
                }
            }
        }
        JsonElement enabled = entry.get("enabled");
        if (enabled != null && enabled.isJsonPrimitive() && enabled.getAsJsonPrimitive().isBoolean()) {
            module.setEnabled(enabled.getAsBoolean());
        }
    }

    private JsonObject serialize() {
        JsonObject root = new JsonObject();
        root.addProperty("version", FORMAT_VERSION);

        JsonObject moduleData = new JsonObject();
        for (Module module : modules.getAll()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("enabled", module.isEnabled());
            JsonObject settingData = new JsonObject();
            for (Setting<?> setting : module.getSettings()) {
                settingData.add(setting.getName(), setting.toJson());
            }
            entry.add("settings", settingData);
            moduleData.add(module.getName(), entry);
        }
        root.add("modules", moduleData);

        JsonObject sectionData = new JsonObject();
        for (Map.Entry<String, ConfigSection> entry : sections.entrySet()) {
            JsonElement data = entry.getValue().save();
            if (data != null) {
                sectionData.add(entry.getKey(), data);
            }
        }
        root.add("sections", sectionData);
        return root;
    }

    private String readActiveProfile() {
        if (Files.exists(metaFile)) {
            try (Reader reader = Files.newBufferedReader(metaFile, StandardCharsets.UTF_8)) {
                JsonObject meta = objectOrNull(JsonParser.parseReader(reader));
                if (meta != null && meta.has("activeProfile") && meta.get("activeProfile").isJsonPrimitive()) {
                    String name = meta.get("activeProfile").getAsString();
                    if (isValidProfileName(name)) {
                        return name;
                    }
                }
            } catch (IOException | RuntimeException e) {
                Log.warn("Could not read " + metaFile + "; using the default profile", e);
            }
        }
        return DEFAULT_PROFILE;
    }

    private void writeMeta() throws IOException {
        JsonObject meta = new JsonObject();
        meta.addProperty("activeProfile", activeProfile);
        writeAtomic(metaFile, gson.toJson(meta));
    }

    private Path profileFile(String name) {
        return profilesDir.resolve(name + ".json");
    }

    private static void requireValidName(String name) {
        if (!isValidProfileName(name)) {
            throw new IllegalArgumentException(
                    "Profile names may use letters, digits, spaces, '_' and '-' (1-32 characters)");
        }
    }

    private static JsonObject objectOrNull(JsonElement element) {
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    private static void backupCorrupt(Path file) {
        Path backup = file.resolveSibling(file.getFileName() + ".corrupt-" + System.currentTimeMillis());
        try {
            Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Log.warn("Could not back up corrupt file " + file, e);
        }
    }

    private static void writeAtomic(Path target, String content) throws IOException {
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
            writer.write(content);
        }
        try {
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
