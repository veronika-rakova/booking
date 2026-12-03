package ru.sfedu.booking.utils;

import ru.sfedu.booking.Constants;

public class YamlConfigurationUtilTest extends ConfigurationUtilTestBase {

    @Override
    protected ConfigurationUtil createUtil() {
        return new YamlConfigurationUtil();
    }

    @Override
    protected String getPathPropertyName() {
        return Constants.YAML_CONFIG_PATH;
    }

    @Override
    protected String getDefaultPath() {
        return Constants.DEFAULT_YAML_CONFIG;
    }

    @Override
    protected String getAlternativeFileName() {
        return "alt-environment.yml";
    }
}