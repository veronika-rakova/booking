package ru.sfedu.booking.utils;

import ru.sfedu.booking.Constants;

public class PropertiesConfigurationUtilTest extends ConfigurationUtilTestBase {

    @Override
    protected ConfigurationUtil createUtil() {
        return new PropertiesConfigurationUtil();
    }

    @Override
    protected String getPathPropertyName() {
        return Constants.PROPERTIES_CONFIG_PATH;
    }

    @Override
    protected String getDefaultPath() {
        return Constants.DEFAULT_PROPERTIES_CONFIG;
    }

    @Override
    protected String getAlternativeFileName() {
        return "alt-environment.properties";
    }
}