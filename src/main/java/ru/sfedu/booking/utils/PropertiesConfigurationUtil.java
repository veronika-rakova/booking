package ru.sfedu.booking.utils;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;

public class PropertiesConfigurationUtil extends AbstractConfigurationUtil {

    private static final Logger log = Logger.getLogger(PropertiesConfigurationUtil.class);

    public PropertiesConfigurationUtil() {
        super(Constants.PROPERTIES_CONFIG_PATH, Constants.DEFAULT_PROPERTIES_CONFIG);
        log.debug("PropertiesConfigurationUtil[0]: created");
    }

    private Optional<Properties> load() {
        log.debug("load[0]: start");
        Optional<Reader> reader = openReader();
        if (reader.isEmpty()) {
            log.warn("load[1]: configuration is not available");
            return Optional.empty();
        }
        try (Reader input = reader.get()) {
            Properties properties = new Properties();
            properties.load(input);
            log.debug("load[2]: loaded keys count = " + properties.size());
            return Optional.of(properties);
        } catch (IOException | IllegalArgumentException e) {
            log.error("load[3]: cannot read properties: " + e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> getString(String key) {
        log.debug("getString[0]: start, key = " + key);
        Optional<String> value = load().map(properties -> properties.getProperty(key));
        if (value.isEmpty()) {
            log.warn("getString[1]: key not found: " + key);
            return Optional.empty();
        }
        log.debug("getString[2]: key = " + key + ", value = " + value.get());
        return value;
    }

    @Override
    public List<String> getList(String key) {
        log.debug("getList[0]: start, key = " + key);
        Optional<String> value = getString(key);
        if (value.isEmpty()) {
            log.warn("getList[1]: empty list returned, key = " + key);
            return new ArrayList<>();
        }
        List<String> result = Arrays.stream(value.get().split(Pattern.quote(Constants.LIST_SEPARATOR)))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .collect(Collectors.toList());
        log.debug("getList[2]: result = " + result);
        return result;
    }

    @Override
    public Map<Integer, String> getMap(String key) {
        log.debug("getMap[0]: start, key = " + key);
        Map<Integer, String> result = new LinkedHashMap<>();
        Optional<String> value = getString(key);
        if (value.isEmpty()) {
            log.warn("getMap[1]: empty map returned, key = " + key);
            return result;
        }
        Arrays.stream(value.get().split(Pattern.quote(Constants.MAP_ENTRY_SEPARATOR)))
                .map(entry -> entry.split(Pattern.quote(Constants.MAP_KEY_VALUE_SEPARATOR), 2))
                .filter(pair -> {
                    boolean valid = pair.length == 2;
                    if (!valid) {
                        log.warn("getMap[2]: wrong entry is skipped: " + pair[0]);
                    }
                    return valid;
                })
                .forEach(pair -> parseKey(pair[0]).ifPresent(number -> result.put(number, pair[1].trim())));
        log.debug("getMap[3]: result = " + result);
        return result;
    }
}