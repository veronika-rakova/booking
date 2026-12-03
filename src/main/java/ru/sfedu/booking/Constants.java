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

    public static final String DEFAULT_ACTOR = "system";
    public static final String MONGO_URI_TEMPLATE = "mongodb://%s:%d/?serverSelectionTimeoutMS=%d";
    public static final String MONGO_PING_COMMAND = "ping";

    public static final String HISTORY_FIELD_ID = "_id";
    public static final String HISTORY_FIELD_CLASS_NAME = "className";
    public static final String HISTORY_FIELD_CREATED_DATE = "createdDate";
    public static final String HISTORY_FIELD_ACTOR = "actor";
    public static final String HISTORY_FIELD_METHOD_NAME = "methodName";
    public static final String HISTORY_FIELD_OBJECT = "object";
    public static final String HISTORY_FIELD_STATUS = "status";

    public static final String JSON_USER_TYPE_PROPERTY = "userType";
    public static final String JSON_USER_TYPE_CLIENT = "Client";
    public static final String JSON_USER_TYPE_ADMIN = "Admin";
    public static final String JSON_FIELD_CLIENT = "client";
    public static final String JSON_FIELD_BOOKINGS = "bookings";
    public static final String JSON_REF_BOOKING_PAYMENT = "bookingPayment";
    public static final String JSON_REF_BOOKING_REVIEW = "bookingReview";
    public static final String JSON_REF_PAYMENT_REFUND = "paymentRefund";
    public static final String JSON_REF_PAYMENT_INVOICE = "paymentInvoice";
    public static final String JSON_REF_ROOM_SLOTS = "roomSlots";

    private Constants() {
    }
}