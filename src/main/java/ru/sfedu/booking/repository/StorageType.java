package ru.sfedu.booking.repository;

import java.util.Locale;
import java.util.Optional;

import org.apache.log4j.Logger;

import ru.sfedu.booking.Constants;
import ru.sfedu.booking.utils.ConfigurationUtil;

public enum StorageType {
    MONGO,
    HSQL,
    MYSQL,
    CSV,
    XML,
    MEMORY;

    private static final Logger log = Logger.getLogger(StorageType.class);

    public static StorageType fromConfig(ConfigurationUtil config) {
        Optional<String> value = config.getString(Constants.STORAGE_TYPE);
        if (value.isEmpty() || value.get().isBlank()) {
            log.warn("fromConfig[0]: " + Constants.STORAGE_TYPE + " is not set, MONGO is used");
            return MONGO;
        }
        try {
            StorageType type = valueOf(value.get().trim().toUpperCase(Locale.ROOT));
            log.info("fromConfig[1]: storage type = " + type);
            return type;
        } catch (IllegalArgumentException e) {
            log.error("fromConfig[2]: unknown storage type " + value.get() + ", MONGO is used");
            return MONGO;
        }
    }

    public String key(String template) {
        return String.format(template, name().toLowerCase(Locale.ROOT));
    }
}