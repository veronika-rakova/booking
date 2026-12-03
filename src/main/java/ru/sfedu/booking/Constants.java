package ru.sfedu.booking;

public final class Constants {

    public static final String PROPERTIES_CONFIG_PATH = "booking.config.properties";
    public static final String YAML_CONFIG_PATH = "booking.config.yaml";
    public static final String XML_CONFIG_PATH = "booking.config.xml";

    public static final String DEFAULT_PROPERTIES_CONFIG = "environment.properties";
    public static final String DEFAULT_YAML_CONFIG = "environment.yml";
    public static final String DEFAULT_XML_CONFIG = "environment.xml";

    public static final String KEY_PATH_SEPARATOR = ".";
    public static final String LIST_SEPARATOR = ",";
    public static final String MAP_ENTRY_SEPARATOR = ",";
    public static final String MAP_KEY_VALUE_SEPARATOR = ":";

    public static final String XML_ITEM_TAG = "item";
    public static final String XML_KEY_ATTRIBUTE = "key";

    public static final String PLANETS = "planets";
    public static final String MONTHS = "months";

    public static final String MONGO_HOST = "mongo.host";
    public static final String MONGO_PORT = "mongo.port";
    public static final String MONGO_DATABASE = "mongo.database";
    public static final String MONGO_COLLECTION = "mongo.collection";
    public static final String MONGO_TEST_DATABASE = "mongo.test.database";
    public static final String MONGO_TEST_COLLECTION = "mongo.test.collection";
    public static final String MONGO_TIMEOUT_MS = "mongo.timeout";

    private Constants() {
    }
}