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

    public static final String STORAGE_TYPE = "storage.type";
    public static final String STORAGE_FILES_PATH = "storage.files.path";
    public static final String JDBC_URL = "jdbc.%s.url";
    public static final String JDBC_USER = "jdbc.%s.user";
    public static final String JDBC_PASSWORD = "jdbc.%s.password";

    public static final String JDBC_SCHEMA_FILE = "schema.sql";
    public static final int JDBC_CHECK_TIMEOUT_SECONDS = 2;
    public static final String SQL_SEPARATOR = ";";
    public static final String SQL_EMPTY_SELECT = "SELECT * FROM %s WHERE 1 = 0";
    public static final String SQL_SELECT = "SELECT * FROM %s%s ORDER BY %s";
    public static final String SQL_INSERT = "INSERT INTO %s (%s) VALUES (%s)";
    public static final String SQL_UPDATE = "UPDATE %s SET %s%s";
    public static final String SQL_DELETE = "DELETE FROM %s%s";
    public static final String SQL_COUNT = "SELECT COUNT(*) FROM %s%s";

    public static final String DEFAULT_ACTOR = "system";
    public static final String MONGO_URI_TEMPLATE = "mongodb://%s:%d/?serverSelectionTimeoutMS=%d";
    public static final String MONGO_PING_COMMAND = "ping";

    public static final String MONGO_FIELD_ID = "_id";
    public static final String MONGO_FIELD_COUNTER = "value";

    public static final String COLLECTION_COUNTERS = "counters";
    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_NOTIFICATIONS = "notifications";
    public static final String COLLECTION_ROOMS = "rooms";
    public static final String COLLECTION_SLOTS = "availability_slots";
    public static final String COLLECTION_BOOKINGS = "bookings";
    public static final String COLLECTION_REVIEWS = "reviews";
    public static final String COLLECTION_PAYMENTS = "payments";
    public static final String COLLECTION_INVOICES = "invoices";
    public static final String COLLECTION_REFUNDS = "refunds";
    public static final String COLLECTION_PROMO_CODES = "promo_codes";
    public static final String COLLECTION_HISTORY = "history";

    public static final String FIELD_ID = "id";
    public static final String FIELD_EMAIL = "email";
    public static final String FIELD_NAME = "name";
    public static final String FIELD_NUMBER = "number";
    public static final String FIELD_CODE = "code";
    public static final String FIELD_PASSWORD_HASH = "passwordHash";

    public static final String REF_USER = "userId";
    public static final String REF_CLIENT = "clientId";
    public static final String REF_ROOM = "roomId";
    public static final String REF_BOOKING = "bookingId";
    public static final String REF_PAYMENT = "paymentId";
    public static final String REF_PROMO_CODE = "promoCodeId";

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
    public static final String XML_TABLE_ROOT = "table";
    public static final String XML_ROW_ELEMENT = "row";
    public static final String XML_FIELD_ELEMENT = "field";
    public static final String XML_FIELD_NAME = "name";
    public static final String CSV_EXTENSION = ".csv";
    public static final String XML_EXTENSION = ".xml";
    public static final String TEMP_EXTENSION = ".tmp";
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

    public static final String ERROR_STORAGE = "Storage operation %s failed for collection %s";
    public static final String ERROR_MONGO_CONFIG = "MongoDB connection parameters are missing or wrong in %s";

    public static final String ERROR_TRANSACTION = "Transaction failed, changes are undone";
    public static final String ERROR_HISTORY = "History record is not saved for operation %s";
    public static final String ERROR_STEP_REFUSED = "Operation is stopped, %s is not saved";
    public static final String ERROR_STORAGE_UNAVAILABLE = "Storage %s is not available";
    public static final String ERROR_JDBC_CONFIG = "Database address is missing in %s, key %s";
    public static final String ERROR_JDBC_SCHEMA = "Cannot create tables from %s";
    public static final String ERROR_FILES_CONFIG = "Directory for data files is missing in %s, key %s";

    public static final String MESSAGE_USAGE = "Usage: java -jar booking.jar <mongo|hsql|mysql|csv|xml|memory> <operation> <data>. "
            + "Operations: rooms; bookings <clientId>; history; statistics; registerClient <email> <name>; "
            + "addRoom <name> <capacity> <hourlyRate>; createBooking <clientId> <roomId> <start> <hours> <people>; "
            + "payBooking <bookingId> <CARD|SBP|BANK_TRANSFER|CASH>; cancelBooking <bookingId> <reason>; deleteRoom <roomId>";

    public static final String INVOICE_NUMBER_PREFIX = "INV-";
    public static final String MESSAGE_BOOKING_CONFIRMED = "Бронирование №%d подтверждено: %s, %s";
    public static final String MESSAGE_BOOKING_CANCELLED = "Бронирование №%d отменено: %s, %s";
    public static final String MESSAGE_BOOKING_REMINDER = "Напоминание: бронирование №%d, %s, %s";
    public static final String MESSAGE_PAYMENT_RECEIVED = "Оплата бронирования №%d получена: %s";
    public static final String MESSAGE_PAYMENT_FAILED = "Оплата бронирования №%d не прошла";
    public static final String MESSAGE_DATE_FORMAT = "dd.MM.yyyy HH:mm";

    public static final String XML_FEATURE_DISALLOW_DOCTYPE = "http://apache.org/xml/features/disallow-doctype-decl";

    public static final String ARGUMENT_ROOM = "room";
    public static final String ARGUMENT_PATH = "path";
    public static final String ARGUMENT_FILE_NAME = "fileName";

    private Constants() {
    }
}