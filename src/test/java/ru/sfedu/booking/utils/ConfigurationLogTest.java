package ru.sfedu.booking.utils;

import java.io.StringWriter;
import java.util.List;

import org.apache.log4j.Logger;
import org.apache.log4j.SimpleLayout;
import org.apache.log4j.WriterAppender;
import org.junit.Assert;
import org.junit.Test;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.repository.StorageType;

public class ConfigurationLogTest {

    private static final String PASSWORD_KEY = StorageType.MYSQL.key(Constants.JDBC_PASSWORD);

    private String readAndGetLog(ConfigurationUtil config, String key) {
        Logger logger = Logger.getLogger(Constants.class.getPackageName());
        StringWriter text = new StringWriter();
        WriterAppender appender = new WriterAppender(new SimpleLayout(), text);
        logger.addAppender(appender);
        try {
            config.getString(key);
        } finally {
            logger.removeAppender(appender);
        }
        return text.toString();
    }

    @Test
    public void testPasswordIsNotLogged() {
        for (ConfigurationUtil config : List.of(new PropertiesConfigurationUtil(), new YamlConfigurationUtil(),
                new XmlConfigurationUtil())) {
            String log = readAndGetLog(config, PASSWORD_KEY);
            Assert.assertTrue(log.contains("value is found, key = " + PASSWORD_KEY));
            Assert.assertFalse(log.contains("value = "));
        }
    }

    @Test
    public void testMissingKeyIsLogged() {
        String log = readAndGetLog(new PropertiesConfigurationUtil(), "jdbc.oracle.password");
        Assert.assertTrue(log.contains("key not found: jdbc.oracle.password"));
    }
}