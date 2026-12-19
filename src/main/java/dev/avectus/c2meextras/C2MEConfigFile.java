package dev.avectus.c2meextras;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import net.neoforged.fml.loading.FMLPaths;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads and writes config/c2me.toml.
 * <p>
 * C2ME only reads its config once at startup (while applying mixins), so every
 * change made here takes effect after a game restart. Values that are set to
 * "default" are resolved from the "(Default: X)" text that C2ME writes in the
 * comment of each entry, and as a last resort from C2ME's own static fields.
 */
public final class C2MEConfigFile {
    private static final Pattern DEFAULT_PATTERN = Pattern.compile("\\(Default: ([^)\\s]+)\\)");
    private static final Pattern FORCED_PATTERN = Pattern.compile("Set to (\\S+) for the following reasons: (.+)", Pattern.DOTALL);

    private static final Map<String, Object> PENDING = new LinkedHashMap<>();
    private static CommentedFileConfig cached;

    private C2MEConfigFile() {
    }

    public static Path path() {
        return FMLPaths.CONFIGDIR.get().resolve("c2me.toml");
    }

    private static synchronized CommentedFileConfig config() {
        if (cached == null) {
            cached = open();
        }
        return cached;
    }

    private static CommentedFileConfig open() {
        CommentedFileConfig cfg = CommentedFileConfig.builder(path()).preserveInsertionOrder().sync().build();
        if (Files.exists(path())) {
            try {
                cfg.load();
            } catch (Throwable t) {
                C2MEExtras.LOGGER.warn("Could not read {}", path(), t);
            }
        }
        return cfg;
    }

    /** Raw value in the file, or null when missing or set to "default". */
    private static Object explicitValue(String key) {
        Object value = config().get(key);
        if (value == null) return null;
        if (value instanceof String s && s.equalsIgnoreCase("default")) return null;
        return value;
    }

    private static String comment(String key) {
        try {
            return config().getComment(key);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Reason given by C2ME when it force-disables an entry (e.g. an incompatible mod), or null. */
    public static String forcedReason(String key) {
        String comment = comment(key);
        if (comment == null) return null;
        Matcher m = FORCED_PATTERN.matcher(comment);
        return m.find() ? m.group(2).trim() : null;
    }

    private static String defaultText(String key) {
        String comment = comment(key);
        if (comment == null) return null;
        Matcher forced = FORCED_PATTERN.matcher(comment);
        if (forced.find()) return forced.group(1);
        Matcher m = DEFAULT_PATTERN.matcher(comment);
        return m.find() ? m.group(1) : null;
    }

    public static boolean isExplicit(String key) {
        return explicitValue(key) != null;
    }

    // ---- getters (effective value) ----

    public static boolean getBoolean(String key, String runtimeClass, String runtimeField, boolean fallback) {
        if (forcedReason(key) != null) {
            // C2ME ignores the file value here; show what is really in effect
            String forced = defaultText(key);
            if (forced != null) return Boolean.parseBoolean(forced);
        }
        Object pending = PENDING.get(key);
        if (pending instanceof Boolean b) return b;
        Object v = explicitValue(key);
        if (v instanceof Boolean b) return b;
        if (v instanceof String s) return Boolean.parseBoolean(s.trim());
        String def = defaultText(key);
        if (def != null) return Boolean.parseBoolean(def);
        Object rt = runtimeValue(runtimeClass, runtimeField);
        if (rt instanceof Boolean b) return b;
        return fallback;
    }

    public static long getLong(String key, String runtimeClass, String runtimeField, long fallback) {
        Object pending = PENDING.get(key);
        if (pending instanceof Number n) return n.longValue();
        Object v = explicitValue(key);
        if (v instanceof Number n) return n.longValue();
        if (v instanceof String s) {
            try {
                return Long.parseLong(s.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        Object rt = runtimeValue(runtimeClass, runtimeField);
        if (rt instanceof Number n) return n.longValue();
        String def = defaultText(key);
        if (def != null) {
            try {
                return Long.parseLong(def);
            } catch (NumberFormatException ignored) {
            }
        }
        return fallback;
    }

    public static String getEnumName(String key, String runtimeClass, String runtimeField, String fallback) {
        Object pending = PENDING.get(key);
        if (pending instanceof String s) return s;
        Object v = explicitValue(key);
        if (v != null) return v.toString().trim();
        Object rt = runtimeValue(runtimeClass, runtimeField);
        if (rt instanceof Enum<?> e) return e.name();
        String def = defaultText(key);
        if (def != null) return def;
        return fallback;
    }

    private static Object runtimeValue(String className, String fieldName) {
        if (className == null || fieldName == null) return null;
        try {
            Class<?> cls = Class.forName(className, false, C2MEConfigFile.class.getClassLoader());
            Field f = cls.getDeclaredField(fieldName);
            f.setAccessible(true);
            return f.get(null);
        } catch (Throwable t) {
            return null; // module disabled or field renamed: fall back to the file
        }
    }

    // ---- setters ----

    public static synchronized void set(String key, Object value) {
        PENDING.put(key, value);
    }

    public static synchronized void flush() {
        if (PENDING.isEmpty()) return;
        try {
            // re-read so we never overwrite edits made by hand while the game was running
            CommentedFileConfig cfg = open();
            for (Map.Entry<String, Object> e : PENDING.entrySet()) {
                cfg.set(e.getKey(), e.getValue());
            }
            cfg.save();
            cfg.close();
            C2MEExtras.LOGGER.info("Saved {} C2ME option(s) to {}; restart the game to apply them", PENDING.size(), path());
        } catch (Throwable t) {
            C2MEExtras.LOGGER.error("Could not write {}", path(), t);
        } finally {
            PENDING.clear();
            if (cached != null) {
                try {
                    cached.close();
                } catch (Throwable ignored) {
                }
            }
            cached = null;
        }
    }
}
