package ru.sfedu.booking.utils;

import ru.sfedu.booking.Constants;

public class XmlConfigurationUtilTest extends ConfigurationUtilTestBase {

    @Override
    protected ConfigurationUtil createUtil() {
        return new XmlConfigurationUtil();
    }

    @Override
    protected String getPathPropertyName() {
        return Constants.XML_CONFIG_PATH;
    }

    @Override
    protected String getDefaultPath() {
        return Constants.DEFAULT_XML_CONFIG;
    }

    @Override
    protected String getAlternativeFileName() {
        return "alt-environment.xml";
    }
}