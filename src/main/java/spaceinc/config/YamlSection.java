package spaceinc.config;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only view of one block in a YAML config file. Errors name the path that failed.
 */
public final class YamlSection {
    private final String path;
    private final Map<?, ?> values;

    private YamlSection(String path, Object node) {
        if (!(node instanceof Map<?, ?> map)) {
            throw new IllegalStateException(path + " must be a block of key: value pairs");
        }
        this.path = path;
        this.values = map;
    }

    public static YamlSection fromResource(String resource) {
        try (InputStream in = YamlSection.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing " + resource);
            LoaderOptions options = new LoaderOptions();
            options.setAllowDuplicateKeys(false);
            return new YamlSection(resource, new Yaml(new SafeConstructor(options)).load(in));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read " + resource, e);
        }
    }

    /** The keys of this block, in file order. */
    List<String> keys() {
        List<String> result = new ArrayList<>();
        for (Object key : values.keySet()) {
            if (!(key instanceof String text)) throw error(String.valueOf(key), "is not read as text; put the key in quotes");
            result.add(text);
        }
        return result;
    }

    public boolean has(String key) {
        return values.get(key) != null;
    }

    /** A yes-or-no setting; false when it is left out. */
    boolean flag(String key) {
        Object val = values.get(key);
        if (val == null) return false;
        if (val instanceof Boolean b) return b;
        throw error(key, "must be true or false");
    }

    public String text(String key) {
        if (require(key) instanceof String text && !text.isBlank()) return text;
        throw error(key, "must be text");
    }

    public double positiveNumber(String key) {
        if (require(key) instanceof Number n && n.doubleValue() > 0.0) return n.doubleValue();
        throw error(key, "must be a number above 0");
    }

    public double optionalNumber(String key, double fallback) {
        Object val = values.get(key);
        if (val == null) return fallback;
        if (val instanceof Number n) return n.doubleValue();
        throw error(key, "must be a number");
    }

    int wholeNumber(String key, int min) {
        if (require(key) instanceof Integer n && n >= min) return n;
        throw error(key, "must be a whole number of at least " + min);
    }

    List<String> texts(String key) {
        List<String> result = new ArrayList<>();
        for (Object item : sequence(key)) {
            if (!(item instanceof String text)) throw error(key, "must list text; put " + item + " in quotes");
            result.add(text);
        }
        return result;
    }

    /** A list of whole numbers. */
    List<Integer> wholeNumbers(String key) {
        List<Integer> result = new ArrayList<>();
        for (Object item : sequence(key)) {
            if (!(item instanceof Integer n)) throw error(key, "must list whole numbers");
            result.add(n);
        }
        return result;
    }

    public float[] numbers(String key, int size) {
        List<?> list = sequence(key);
        if (list.size() != size) throw error(key, "must list " + size + " numbers");
        float[] result = new float[size];
        for (int i = 0; i < size; i++) {
            if (!(list.get(i) instanceof Number n)) throw error(key, "must list " + size + " numbers");
            result[i] = n.floatValue();
        }
        return result;
    }

    /** The block under a key. */
    public YamlSection block(String key) {
        return new YamlSection(path + "." + key, require(key));
    }

    /** The blocks listed under a key, in file order. */
    public List<YamlSection> blocks(String key) {
        List<?> list = sequence(key);
        List<YamlSection> result = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            result.add(new YamlSection(path + "." + key + "[" + i + "]", list.get(i)));
        }
        return result;
    }

    /** The named blocks under a key, in file order. */
    Map<String, YamlSection> namedBlocks(String key) {
        YamlSection parent = new YamlSection(path + "." + key, require(key));
        Map<String, YamlSection> result = new LinkedHashMap<>();
        for (Object name : parent.values.keySet()) {
            if (!(name instanceof String text)) {
                throw parent.error(String.valueOf(name), "is not read as text; put the key in quotes");
            }
            result.put(text, new YamlSection(parent.path + "." + text, parent.values.get(text)));
        }
        return result;
    }

    public IllegalStateException error(String key, String problem) {
        return new IllegalStateException(path + "." + key + " " + problem);
    }

    private List<?> sequence(String key) {
        if (require(key) instanceof List<?> list) return list;
        throw error(key, "must be a list");
    }

    private Object require(String key) {
        Object value = values.get(key);
        if (value == null) throw error(key, "is missing");
        return value;
    }
}
