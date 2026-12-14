package ru.sfedu.booking;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import ru.sfedu.booking.utils.PropertiesConfigurationUtil;

public class TestConfig extends PropertiesConfigurationUtil {

    private static final String TEST_CONFIG = "test-environment.properties";
    private static final String WRONG_PORT = "1";
    private static final String SHORT_TIMEOUT = "200";

    private final Map<String, String> changes = new HashMap<>();

    public TestConfig with(String key, String value) {
        changes.put(key, value);
        return this;
    }

    public TestConfig withoutMongo() {
        return with(Constants.MONGO_PORT, WRONG_PORT).with(Constants.MONGO_TIMEOUT_MS, SHORT_TIMEOUT);
    }

    @Override
    public String getConfigPath() {
        return TEST_CONFIG;
    }

    @Override
    public Optional<String> getString(String key) {
        return changes.containsKey(key) ? Optional.ofNullable(changes.get(key)) : super.getString(key);
    }
}