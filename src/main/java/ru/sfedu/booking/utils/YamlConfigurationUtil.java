package ru.sfedu.booking.utils;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.log4j.Logger;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

import ru.sfedu.booking.Constants;

public class YamlConfigurationUtil extends AbstractConfigurationUtil {

    private static final Logger log = Logger.getLogger(YamlConfigurationUtil.class);

    public YamlConfigurationUtil() {
        super(Constants.YAML_CONFIG_PATH, Constants.DEFAULT_YAML_CONFIG);
        log.debug("YamlConfigurationUtil[0]: created");
    }

    private Optional<Object> load() {
        log.debug("load[0]: start");
        Optional<Reader> reader = openReader();
        if (reader.isEmpty()) {
            log.warn("load[1]: configuration is not available");
            return Optional.empty();
        }
        try (Reader input = reader.get()) {
            Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()));
            Object root = yaml.load(input);
            log.debug("load[2]: yaml loaded, root = " + (root == null ? null : root.getClass().getSimpleName()));
            return Optional.ofNullable(root);
        } catch (IOException | YAMLException e) {
            log.error("load[3]: cannot read yaml: " + e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<Object> findNode(String key) {
        log.debug("findNode[0]: start, key = " + key);
        Optional<Object> root = load();
        if (root.isEmpty() || key == null) {
            return Optional.empty();
        }
        Object current = root.get();
        for (String part : key.split(Pattern.quote(Constants.KEY_PATH_SEPARATOR))) {
            if (!(current instanceof Map)) {
                log.warn("findNode[1]: path part is not a section: " + part);
                return Optional.empty();
            }
            current = ((Map<?, ?>) current).get(part);
            log.debug("findNode[2]: part = " + part + ", found = " + (current != null));
            if (current == null) {
                return Optional.empty();
            }
        }
        return Optional.of(current);
    }

    @Override
    public Optional<String> getString(String key) {
        log.debug("getString[0]: start, key = " + key);
        Optional<Object> node = findNode(key);
        if (node.isEmpty() || node.get() instanceof Map || node.get() instanceof List) {
            log.warn("getString[1]: key not found or is not a value: " + key);
            return Optional.empty();
        }
        String value = String.valueOf(node.get());
        log.debug("getString[2]: key = " + key + ", value = " + value);
        return Optional.of(value);
    }

    @Override
    public List<String> getList(String key) {
        log.debug("getList[0]: start, key = " + key);
        Optional<Object> node = findNode(key);
        if (node.isEmpty() || !(node.get() instanceof List)) {
            log.warn("getList[1]: key not found or is not a list: " + key);
            return new ArrayList<>();
        }
        List<String> result = ((List<?>) node.get()).stream()
                .map(String::valueOf)
                .collect(Collectors.toList());
        log.debug("getList[2]: result = " + result);
        return result;
    }

    @Override
    public Map<Integer, String> getMap(String key) {
        log.debug("getMap[0]: start, key = " + key);
        Map<Integer, String> result = new LinkedHashMap<>();
        Optional<Object> node = findNode(key);
        if (node.isEmpty() || !(node.get() instanceof Map)) {
            log.warn("getMap[1]: key not found or is not a map: " + key);
            return result;
        }
        ((Map<?, ?>) node.get()).forEach((itemKey, itemValue) ->
                parseKey(itemKey).ifPresent(number -> result.put(number, String.valueOf(itemValue))));
        log.debug("getMap[2]: result = " + result);
        return result;
    }
}