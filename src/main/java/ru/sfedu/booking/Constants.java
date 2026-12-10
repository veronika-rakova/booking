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

    public static final String DATA_CSV_PATH = "data.csv.path";
    public static final String DATA_XML_PATH = "data.xml.path";

    public static final String ROOM_FIELD_ID = "id";
    public static final String ROOM_FIELD_NAME = "name";
    public static final String ROOM_FIELD_DESCRIPTION = "description";
    public static final String ROOM_FIELD_CAPACITY = "capacity";
    public static final String ROOM_FIELD_FLOOR = "floor";
    public static final String ROOM_FIELD_BUILDING = "building";
    public static final String ROOM_FIELD_HOURLY_RATE = "hourlyRate";
    public static final String ROOM_FIELD_STATUS = "status";
    public static final String ROOM_FIELD_AREA_SQM = "areaSqm";
    public static final String ROOM_FIELD_HAS_PROJECTOR = "hasProjector";
    public static final String ROOM_FIELD_HAS_WHITEBOARD = "hasWhiteboard";
    public static final String ROOM_FIELD_CREATED_AT = "createdAt";

    public static final String XML_ROOMS_ROOT = "rooms";
    public static final String XML_ROOM_ELEMENT = "room";
    public static final String XML_PROLOG = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>";

    public static final String DATE_TIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
    public static final String BOOLEAN_TRUE = "true";
    public static final String BOOLEAN_FALSE = "false";

    public static final String ERROR_NULL_ARGUMENT = "Argument %s must not be null";
    public static final String ERROR_CONFIG_PATH = "Path to data file is not configured, key %s";
    public static final String ERROR_WRONG_PATH = "Wrong path to data file: %s";
    public static final String ERROR_IO = "I/O error while working with file %s";
    public static final String ERROR_FORMAT = "Wrong format of file %s: %s";
    public static final String ERROR_RECORD_VALUE = "Record %d, field %s: wrong value '%s'";
    public static final String ERROR_COLUMN_COUNT = "Record %d: expected %d columns, found %d";
    public static final String ERROR_FILE_NOT_FOUND = "File not found or cannot be opened: %s";
    public static final String ERROR_NOT_A_FILE = "Path is not a regular file: %s";
    public static final String ERROR_FILE_NOT_READABLE = "File is not readable: %s";
    public static final String ERROR_CLOSE_FILE = "Cannot close file %s";
    public static final String ERROR_DUPLICATE_ID = "Record %d, field %s: duplicate value '%s'";
    public static final String ERROR_RECORD_COUNT = "File %s: expected %d records, found %d";
    public static final String ERROR_NEGATIVE_COUNT = "Expected record count must not be negative: %d";

    public static final String ARGUMENT_ROOM = "room";
    public static final String ARGUMENT_PATH = "path";
    public static final String ARGUMENT_FILE_NAME = "fileName";

    private Constants() {
    }
}