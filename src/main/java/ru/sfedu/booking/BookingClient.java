package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.apache.log4j.Logger;

import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.bookings.Booking;
import ru.sfedu.booking.model.bookings.BookingStatus;
import ru.sfedu.booking.model.bookings.Review;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.history.HistoryContent;
import ru.sfedu.booking.model.history.HistoryStatus;
import ru.sfedu.booking.model.notifications.Notification;
import ru.sfedu.booking.model.payments.Invoice;
import ru.sfedu.booking.model.payments.Payment;
import ru.sfedu.booking.model.payments.PromoCode;
import ru.sfedu.booking.model.payments.Refund;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.users.Admin;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.repository.DataStorage;
import ru.sfedu.booking.repository.EntityCatalog;
import ru.sfedu.booking.repository.MongoConnection;
import ru.sfedu.booking.service.BookingService;
import ru.sfedu.booking.service.CrudService;
import ru.sfedu.booking.service.HistoryRecorder;
import ru.sfedu.booking.service.HistoryService;
import ru.sfedu.booking.service.PaymentService;
import ru.sfedu.booking.service.PromoCodeService;
import ru.sfedu.booking.service.ReviewService;
import ru.sfedu.booking.service.RoomService;
import ru.sfedu.booking.service.StatisticsService;
import ru.sfedu.booking.service.StoredDataService;
import ru.sfedu.booking.utils.ConfigurationUtil;
import ru.sfedu.booking.utils.PropertiesConfigurationUtil;

/**
 * Единая точка входа в приложение. Создаёт и держит подключение к MongoDB, даёт CRUD по всем сущностям
 * и бизнес-операции. Каждая изменяющая операция записывается в историю: SUCCESS — выполнена, FAULT — отказ.
 *
 * <p>Методы бывают двух видов: с id (работают с сохранёнными данными) и со списками (работают
 * с переданными объектами и ничего, кроме истории, не сохраняют).</p>
 */
public class BookingClient implements AutoCloseable {

    private static final Logger log = Logger.getLogger(BookingClient.class);

    private final RoomService roomService = new RoomService();
    private final BookingService bookingService = new BookingService();
    private final PaymentService paymentService = new PaymentService();
    private final PromoCodeService promoCodeService = new PromoCodeService();
    private final HistoryService historyService = new HistoryService();
    private final StatisticsService statisticsService = new StatisticsService();
    private final ReviewService reviewService = new ReviewService();

    private final MongoConnection connection;
    private final DataStorage storage;
    private final HistoryRecorder recorder;
    private final StoredDataService stored;

    /**
     * Подключается к рабочей базе, параметры берутся из environment.properties.
     */
    public BookingClient() {
        this(new PropertiesConfigurationUtil(), Constants.MONGO_DATABASE, Constants.MONGO_COLLECTION);
    }

    /**
     * Подключается к базе, имя которой лежит в конфигурации под указанным ключом.
     *
     * @param config               источник настроек
     * @param databaseKey          ключ имени базы
     * @param historyCollectionKey ключ имени коллекции истории
     */
    public BookingClient(ConfigurationUtil config, String databaseKey, String historyCollectionKey) {
        this(connect(config, databaseKey), config.getString(historyCollectionKey).orElse(Constants.COLLECTION_HISTORY));
    }

    /**
     * Работает с готовым хранилищем без подключения к MongoDB. Нужен для тестов.
     *
     * @param storage хранилище, например DataStorage.inMemory()
     */
    public BookingClient(DataStorage storage) {
        this(null, storage);
    }

    private BookingClient(Optional<MongoConnection> connected, String historyCollection) {
        this(connected.orElse(null), connected.isPresent()
                ? DataStorage.mongo(connected.get().getDatabase(), historyCollection)
                : DataStorage.inMemory());
    }

    private BookingClient(MongoConnection connection, DataStorage storage) {
        this.connection = connection;
        this.storage = storage;
        this.recorder = new HistoryRecorder(storage.history());
        this.stored = new StoredDataService(storage, recorder, roomService, bookingService, paymentService,
                promoCodeService, reviewService);
        log.info("BookingClient[0]: application started, MongoDB is used = " + (connection != null));
    }

    private static Optional<MongoConnection> connect(ConfigurationUtil config, String databaseKey) {
        try {
            MongoConnection connection = new MongoConnection(config, databaseKey);
            if (connection.isAvailable()) {
                return Optional.of(connection);
            }
            connection.close();
        } catch (DataSourceException e) {
            log.error("connect[0]: " + e.getMessage());
        }
        log.error("connect[1]: MongoDB is not available, data and history are kept in memory until the program stops");
        return Optional.empty();
    }

    /**
     * Проверяет, подключено ли приложение к MongoDB прямо сейчас.
     *
     * @return true — сервер отвечает, false — данные хранятся только в памяти или связь потеряна
     */
    public boolean isMongoAvailable() {
        return connection != null && connection.isAvailable();
    }

    /**
     * Закрывает подключение к MongoDB. В try-with-resources вызывается автоматически.
     */
    @Override
    public void close() {
        if (connection != null) {
            connection.close();
        }
        log.info("close[0]: application stopped");
    }

    /**
     * Выполняет изменяющую операцию: перехватывает сбой хранилища и пишет результат в историю.
     */
    private <T> Optional<T> execute(String name, Class<?> type, Object request, Supplier<Optional<T>> operation) {
        log.debug("execute[0]: " + name);
        Optional<T> result;
        try {
            result = operation.get();
        } catch (DataSourceException e) {
            log.error("execute[1]: " + name + " failed: " + e.getMessage());
            result = Optional.empty();
        }
        if (result.isPresent()) {
            recorder.record(name, type, result.get(), HistoryStatus.SUCCESS);
        } else {
            recorder.record(name, type, request, HistoryStatus.FAULT);
        }
        return result;
    }

    /**
     * Выполняет чтение: при сбое хранилища возвращает запасной (пустой) результат.
     */
    private <T> T read(String name, T fallback, Supplier<T> operation) {
        log.debug("read[0]: " + name);
        try {
            return operation.get();
        } catch (DataSourceException e) {
            log.error("read[1]: " + name + " failed: " + e.getMessage());
            return fallback;
        }
    }

    /**
     * Собирает параметры запроса для истории: имя, значение, имя, значение…
     */
    private static Map<String, Object> params(Object... namesAndValues) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            result.put(String.valueOf(namesAndValues[i]), namesAndValues[i + 1]);
        }
        return result;
    }

    /**
     * Пишет в лог сведения о системе, на которой запущено приложение.
     */
    public void logBasicSystemInfo() {
        log.info("Launching the application...");
        log.info("Operating System: " + System.getProperty("os.name") + " " + System.getProperty("os.version"));
        log.info("JRE: " + System.getProperty("java.version"));
        log.info("Java Launched From: " + System.getProperty("java.home"));
        log.info("Class Path: " + System.getProperty("java.class.path"));
        log.info("Library Path: " + System.getProperty("java.library.path"));
        log.info("User Home Directory: " + System.getProperty("user.home"));
        log.info("User Working Directory: " + System.getProperty("user.dir"));
        log.info("Test INFO logging.");
    }

    // ---------- CRUD по каждой сущности ----------

    /**
     * CRUD клиентов.
     *
     * @return объект с методами create, findById, findAll, update, delete
     */
    public CrudService<Client, Long> clients() {
        return stored.crud(EntityCatalog.CLIENT);
    }

    /**
     * CRUD администраторов.
     *
     * @return объект с методами create, findById, findAll, update, delete
     */
    public CrudService<Admin, Long> admins() {
        return stored.crud(EntityCatalog.ADMIN);
    }

    /**
     * CRUD уведомлений.
     *
     * @return объект с методами create, findById, findAll, update, delete
     */
    public CrudService<Notification, Long> notifications() {
        return stored.crud(EntityCatalog.NOTIFICATION);
    }

    /**
     * CRUD помещений.
     *
     * @return объект с методами create, findById, findAll, update, delete
     */
    public CrudService<Room, Long> rooms() {
        return stored.crud(EntityCatalog.ROOM);
    }

    /**
     * CRUD слотов доступности.
     *
     * @return объект с методами create, findById, findAll, update, delete
     */
    public CrudService<AvailabilitySlot, Long> slots() {
        return stored.crud(EntityCatalog.SLOT);
    }

    /**
     * CRUD бронирований.
     *
     * @return объект с методами create, findById, findAll, update, delete
     */
    public CrudService<Booking, Long> bookings() {
        return stored.crud(EntityCatalog.BOOKING);
    }

    /**
     * CRUD отзывов.
     *
     * @return объект с методами create, findById, findAll, update, delete
     */
    public CrudService<Review, Long> reviews() {
        return stored.crud(EntityCatalog.REVIEW);
    }

    /**
     * CRUD оплат.
     *
     * @return объект с методами create, findById, findAll, update, delete
     */
    public CrudService<Payment, Long> payments() {
        return stored.crud(EntityCatalog.PAYMENT);
    }

    /**
     * CRUD счетов.
     *
     * @return объект с методами create, findById, findAll, update, delete
     */
    public CrudService<Invoice, Long> invoices() {
        return stored.crud(EntityCatalog.INVOICE);
    }

    /**
     * CRUD возвратов.
     *
     * @return объект с методами create, findById, findAll, update, delete
     */
    public CrudService<Refund, Long> refunds() {
        return stored.crud(EntityCatalog.REFUND);
    }

    /**
     * CRUD промокодов.
     *
     * @return объект с методами create, findById, findAll, update, delete
     */
    public CrudService<PromoCode, Long> promoCodes() {
        return stored.crud(EntityCatalog.PROMO_CODE);
    }

    /**
     * CRUD записей истории изменений.
     *
     * @return объект с методами create, findById, findAll, update, delete
     */
    public CrudService<HistoryContent, UUID> history() {
        return new CrudService<>(storage, EntityCatalog.HISTORY, storage.history(), recorder);
    }

    // ---------- Клиенты ----------

    /**
     * Регистрирует клиента: email должен быть правильным и незанятым, статус становится ACTIVE.
     *
     * @param client клиент
     * @param now текущие дата и время
     * @return сохранённый клиент с id или пустой Optional при отказе
     */
    public Optional<Client> registerClient(Client client, LocalDateTime now) {
        return execute("registerClient", Client.class, client, () -> stored.registerClient(client, now));
    }

    // ---------- Просмотр помещений ----------

    /**
     * Возвращает сохранённые помещения со статусом AVAILABLE.
     *
     * @return список доступных помещений
     */
    public List<Room> getAvailableRooms() {
        return read("getAvailableRooms", new ArrayList<>(),
                () -> roomService.getAvailableRooms(stored.readAll(Room.class)));
    }

    /**
     * Отбирает из списка помещения со статусом AVAILABLE.
     *
     * @param rooms список помещений
     * @return список доступных помещений
     */
    public List<Room> getAvailableRooms(List<Room> rooms) {
        return roomService.getAvailableRooms(rooms);
    }

    /**
     * Отбирает сохранённые помещения по условию, например RoomService.byMinCapacity(10).
     *
     * @param condition условие отбора; null — без отбора
     * @return подходящие помещения
     */
    public List<Room> filterRooms(Predicate<Room> condition) {
        return read("filterRooms", new ArrayList<>(),
                () -> roomService.filterRooms(stored.readAll(Room.class), condition));
    }

    /**
     * Отбирает помещения из списка по условию.
     *
     * @param rooms список помещений
     * @param condition условие отбора; null — без отбора
     * @return подходящие помещения
     */
    public List<Room> filterRooms(List<Room> rooms, Predicate<Room> condition) {
        return roomService.filterRooms(rooms, condition);
    }

    /**
     * Сортирует сохранённые помещения, например RoomService.byHourlyRate().
     *
     * @param comparator порядок сортировки; null — без сортировки
     * @return помещения в нужном порядке
     */
    public List<Room> sortRooms(Comparator<Room> comparator) {
        return read("sortRooms", new ArrayList<>(),
                () -> roomService.sortRooms(stored.readAll(Room.class), comparator));
    }

    /**
     * Сортирует копию списка помещений.
     *
     * @param rooms список помещений
     * @param comparator порядок сортировки; null — без сортировки
     * @return помещения в нужном порядке
     */
    public List<Room> sortRooms(List<Room> rooms, Comparator<Room> comparator) {
        return roomService.sortRooms(rooms, comparator);
    }

    /**
     * Показывает сохранённое помещение вместе со слотами.
     *
     * @param roomId id помещения
     * @return помещение или пустой Optional, если его нет
     */
    public Optional<Room> getRoomInfo(Long roomId) {
        return read("getRoomInfo", Optional.empty(),
                () -> roomService.getRoomInfo(stored.readAll(Room.class), roomId));
    }

    /**
     * Ищет помещение в списке.
     *
     * @param rooms список помещений
     * @param roomId id помещения
     * @return помещение или пустой Optional, если его нет
     */
    public Optional<Room> getRoomInfo(List<Room> rooms, Long roomId) {
        return roomService.getRoomInfo(rooms, roomId);
    }

    // ---------- Управление помещениями ----------

    /**
     * Добавляет помещение и его слоты доступности в хранилище.
     *
     * @param room помещение
     * @param now текущие дата и время
     * @return сохранённое помещение с id или пустой Optional при отказе
     */
    public Optional<Room> addRoom(Room room, LocalDateTime now) {
        return execute("addRoom", Room.class, room, () -> stored.addRoom(room, now));
    }

    /**
     * Добавляет помещение в список.
     *
     * @param rooms список помещений
     * @param room помещение
     * @param now текущие дата и время
     * @return добавленное помещение или пустой Optional при отказе
     */
    public Optional<Room> addRoom(List<Room> rooms, Room room, LocalDateTime now) {
        return execute("addRoom", Room.class, room, () -> roomService.addRoom(rooms, room, now));
    }

    /**
     * Редактирует сохранённое помещение. Слоты меняются через slots().
     *
     * @param changes новые значения, id указывает, какое помещение менять
     * @return изменённое помещение или пустой Optional при отказе
     */
    public Optional<Room> updateRoom(Room changes) {
        return execute("updateRoom", Room.class, changes, () -> stored.updateRoom(changes));
    }

    /**
     * Редактирует помещение в списке.
     *
     * @param rooms список помещений
     * @param changes новые значения, id указывает, какое помещение менять
     * @return изменённое помещение или пустой Optional при отказе
     */
    public Optional<Room> updateRoom(List<Room> rooms, Room changes) {
        return execute("updateRoom", Room.class, changes, () -> roomService.updateRoom(rooms, changes));
    }

    /**
     * Удаляет помещение вместе со слотами. Помещение с бронированиями удалить нельзя, его переводят в INACTIVE.
     *
     * @param roomId id помещения
     * @return true — удалено, false — отказ
     */
    public boolean deleteRoom(Long roomId) {
        return execute("deleteRoom", Room.class, params(Constants.FIELD_ID, roomId), () -> stored.deleteRoom(roomId)).isPresent();
    }

    /**
     * Удаляет помещение из списка, если у него нет активных бронирований.
     *
     * @param rooms список помещений
     * @param bookings список бронирований
     * @param roomId id помещения
     * @return true — удалено, false — отказ
     */
    public boolean deleteRoom(List<Room> rooms, List<Booking> bookings, Long roomId) {
        Optional<Room> room = roomService.getRoomInfo(rooms, roomId);
        return execute("deleteRoom", Room.class, params(Constants.FIELD_ID, roomId),
                () -> roomService.deleteRoom(rooms, bookings, roomId) ? room : Optional.empty()).isPresent();
    }

    // ---------- Бронирования ----------

    /**
     * Создаёт и сохраняет бронирование: проверяет клиента, помещение, вместимость, слоты и пересечения.
     *
     * @param clientId id клиента
     * @param roomId id помещения
     * @param start начало
     * @param end окончание
     * @param attendeesCount число участников, больше 0 и не больше вместимости
     * @param now текущие дата и время
     * @return бронирование PENDING с рассчитанной ценой или пустой Optional при отказе
     */
    public Optional<Booking> createBooking(
            Long clientId, Long roomId, LocalDateTime start, LocalDateTime end, int attendeesCount,
            LocalDateTime now) {
        return execute("createBooking", Booking.class, params(Constants.REF_CLIENT, clientId, Constants.REF_ROOM, roomId),
                () -> stored.createBooking(clientId, roomId, start, end, attendeesCount, now));
    }

    /**
     * Создаёт бронирование и добавляет его в список.
     *
     * @param bookings список бронирований
     * @param client клиент
     * @param room помещение
     * @param start начало
     * @param end окончание
     * @param attendeesCount число участников, больше 0 и не больше вместимости
     * @param now текущие дата и время
     * @return бронирование PENDING с рассчитанной ценой или пустой Optional при отказе
     */
    public Optional<Booking> createBooking(
            List<Booking> bookings, Client client, Room room, LocalDateTime start, LocalDateTime end,
            int attendeesCount, LocalDateTime now) {
        return execute("createBooking", Booking.class, room,
                () -> bookingService.createBooking(bookings, client, room, start, end, attendeesCount, now));
    }

    /**
     * Повторяет сохранённое бронирование на новую дату с той же длительностью.
     *
     * @param bookingId id бронирования
     * @param newStart новое начало
     * @param now текущие дата и время
     * @return новое бронирование или пустой Optional при отказе
     */
    public Optional<Booking> repeatBooking(Long bookingId, LocalDateTime newStart, LocalDateTime now) {
        return execute("repeatBooking", Booking.class, params(Constants.FIELD_ID, bookingId),
                () -> stored.repeatBooking(bookingId, newStart, now));
    }

    /**
     * Повторяет бронирование на новую дату.
     *
     * @param bookings список бронирований
     * @param original бронирование, которое нужно повторить
     * @param newStart новое начало
     * @param now текущие дата и время
     * @return новое бронирование или пустой Optional при отказе
     */
    public Optional<Booking> repeatBooking(
            List<Booking> bookings, Booking original, LocalDateTime newStart, LocalDateTime now) {
        return execute("repeatBooking", Booking.class, original,
                () -> bookingService.repeatBooking(bookings, original, newStart, now));
    }

    /**
     * Переносит сохранённое неоплаченное бронирование и пересчитывает цену.
     *
     * @param bookingId id бронирования
     * @param newStart новое начало
     * @param newEnd новое окончание
     * @param now текущие дата и время
     * @return изменённое бронирование или пустой Optional при отказе
     */
    public Optional<Booking> changeBooking(
            Long bookingId, LocalDateTime newStart, LocalDateTime newEnd, LocalDateTime now) {
        return execute("changeBooking", Booking.class, params(Constants.FIELD_ID, bookingId),
                () -> stored.changeBooking(bookingId, newStart, newEnd, now));
    }

    /**
     * Переносит неоплаченное бронирование и пересчитывает цену.
     *
     * @param bookings список бронирований
     * @param booking бронирование
     * @param newStart новое начало
     * @param newEnd новое окончание
     * @param now текущие дата и время
     * @return изменённое бронирование или пустой Optional при отказе
     */
    public Optional<Booking> changeBooking(
            List<Booking> bookings, Booking booking, LocalDateTime newStart, LocalDateTime newEnd,
            LocalDateTime now) {
        return execute("changeBooking", Booking.class, booking,
                () -> bookingService.changeBooking(bookings, booking, newStart, newEnd, now));
    }

    /**
     * Продлевает сохранённое неоплаченное бронирование.
     *
     * @param bookingId id бронирования
     * @param extraHours на сколько часов продлить, больше 0
     * @param now текущие дата и время
     * @return продлённое бронирование или пустой Optional при отказе
     */
    public Optional<Booking> extendBooking(Long bookingId, int extraHours, LocalDateTime now) {
        return execute("extendBooking", Booking.class, params(Constants.FIELD_ID, bookingId),
                () -> stored.extendBooking(bookingId, extraHours, now));
    }

    /**
     * Продлевает неоплаченное бронирование.
     *
     * @param bookings список бронирований
     * @param booking бронирование
     * @param extraHours на сколько часов продлить, больше 0
     * @param now текущие дата и время
     * @return продлённое бронирование или пустой Optional при отказе
     */
    public Optional<Booking> extendBooking(List<Booking> bookings, Booking booking, int extraHours, LocalDateTime now) {
        return execute("extendBooking", Booking.class, booking,
                () -> bookingService.extendBooking(bookings, booking, extraHours, now));
    }

    /**
     * Отменяет сохранённое бронирование до его начала и уведомляет клиента.
     *
     * @param bookingId id бронирования
     * @param reason причина
     * @param now текущие дата и время
     * @return отменённое бронирование или пустой Optional при отказе
     */
    public Optional<Booking> cancelBooking(Long bookingId, String reason, LocalDateTime now) {
        return execute("cancelBooking", Booking.class, params(Constants.FIELD_ID, bookingId),
                () -> stored.cancelBooking(bookingId, reason, now));
    }

    /**
     * Отменяет бронирование до его начала.
     *
     * @param booking бронирование
     * @param reason причина
     * @param now текущие дата и время
     * @return отменённое бронирование или пустой Optional при отказе
     */
    public Optional<Booking> cancelBooking(Booking booking, String reason, LocalDateTime now) {
        return execute("cancelBooking", Booking.class, booking,
                () -> bookingService.cancelBooking(booking, reason, now));
    }

    /**
     * Переводит оплаченные и уже прошедшие бронирования в COMPLETED.
     *
     * @param now текущие дата и время
     * @return завершённые бронирования
     */
    public List<Booking> completeFinishedBookings(LocalDateTime now) {
        List<Booking> completed = read("completeFinishedBookings", new ArrayList<>(),
                () -> stored.completeFinishedBookings(now));
        for (Booking booking : completed) {
            recorder.record("completeFinishedBookings", Booking.class, booking, HistoryStatus.SUCCESS);
        }
        return completed;
    }

    // ---------- Оплата, возврат и промокоды ----------

    /**
     * Выбирает способ оплаты.
     *
     * @param client клиент
     * @param requestedMethod способ, выбранный клиентом; null — взять предпочитаемый
     * @return способ оплаты или пустой Optional, если выбрать нечего
     */
    public Optional<PaymentMethod> choosePaymentMethod(Client client, PaymentMethod requestedMethod) {
        return paymentService.choosePaymentMethod(client, requestedMethod);
    }

    /**
     * Считает сумму со скидкой.
     *
     * @param amount сумма, больше 0
     * @param promoCode промокод
     * @param date дата, на которую проверяется промокод
     * @return новая сумма или пустой Optional, если промокод не действует
     */
    public Optional<BigDecimal> applyPromoCode(BigDecimal amount, PromoCode promoCode, LocalDate date) {
        return paymentService.applyPromoCode(amount, promoCode, date);
    }

    /**
     * Оплачивает сохранённое бронирование: создаёт оплату, счёт и уведомления, бронирование становится CONFIRMED.
     *
     * @param bookingId id бронирования
     * @param requestedMethod способ, выбранный клиентом; null — взять предпочитаемый
     * @param code текст промокода; null — без скидки
     * @param now текущие дата и время
     * @return оплата со счётом или пустой Optional при отказе
     */
    public Optional<Payment> payBooking(Long bookingId, PaymentMethod requestedMethod, String code, LocalDateTime now) {
        return execute("payBooking", Payment.class, params(Constants.FIELD_ID, bookingId),
                () -> stored.payBooking(bookingId, requestedMethod, code, now));
    }

    /**
     * Оплачивает бронирование и добавляет оплату в список.
     *
     * @param payments список оплат
     * @param booking бронирование
     * @param method способ оплаты
     * @param promoCode промокод; null — без скидки
     * @param now текущие дата и время
     * @return оплата со счётом или пустой Optional при отказе
     */
    public Optional<Payment> payBooking(
            List<Payment> payments, Booking booking, PaymentMethod method, PromoCode promoCode, LocalDateTime now) {
        return execute("payBooking", Payment.class, booking,
                () -> paymentService.payBooking(payments, booking, method, promoCode, now));
    }

    /**
     * Возвращает деньги за сохранённое отменённое бронирование.
     *
     * @param bookingId id бронирования
     * @param reason причина
     * @param now текущие дата и время
     * @return возврат или пустой Optional при отказе
     */
    public Optional<Refund> refundPayment(Long bookingId, String reason, LocalDateTime now) {
        return execute("refundPayment", Refund.class, params(Constants.FIELD_ID, bookingId),
                () -> stored.refundPayment(bookingId, reason, now));
    }

    /**
     * Возвращает деньги за отменённое бронирование.
     *
     * @param booking бронирование
     * @param reason причина
     * @param now текущие дата и время
     * @return возврат или пустой Optional при отказе
     */
    public Optional<Refund> refundPayment(Booking booking, String reason, LocalDateTime now) {
        return execute("refundPayment", Refund.class, booking,
                () -> paymentService.refundPayment(booking, reason, now));
    }

    /**
     * Создаёт и сохраняет промокод.
     *
     * @param code текст промокода
     * @param discountPercent скидка в процентах, 1–100
     * @param validFrom первый день действия
     * @param validTo последний день действия
     * @return промокод или пустой Optional при отказе
     */
    public Optional<PromoCode> createPromoCode(
            String code, int discountPercent, LocalDate validFrom, LocalDate validTo) {
        return execute("createPromoCode", PromoCode.class, params(Constants.FIELD_CODE, code),
                () -> stored.createPromoCode(code, discountPercent, validFrom, validTo));
    }

    /**
     * Создаёт промокод и добавляет его в список.
     *
     * @param promoCodes список промокодов
     * @param code текст промокода
     * @param discountPercent скидка в процентах, 1–100
     * @param validFrom первый день действия
     * @param validTo последний день действия
     * @return промокод или пустой Optional при отказе
     */
    public Optional<PromoCode> createPromoCode(
            List<PromoCode> promoCodes, String code, int discountPercent, LocalDate validFrom, LocalDate validTo) {
        return execute("createPromoCode", PromoCode.class, params(Constants.FIELD_CODE, code),
                () -> promoCodeService.createPromoCode(promoCodes, code, discountPercent, validFrom, validTo));
    }

    /**
     * Отключает сохранённый промокод.
     *
     * @param code текст промокода
     * @return отключённый промокод или пустой Optional, если его нет
     */
    public Optional<PromoCode> deactivatePromoCode(String code) {
        return execute("deactivatePromoCode", PromoCode.class, params(Constants.FIELD_CODE, code),
                () -> stored.deactivatePromoCode(code));
    }

    /**
     * Отключает промокод из списка.
     *
     * @param promoCodes список промокодов
     * @param code текст промокода
     * @return отключённый промокод или пустой Optional, если его нет
     */
    public Optional<PromoCode> deactivatePromoCode(List<PromoCode> promoCodes, String code) {
        return execute("deactivatePromoCode", PromoCode.class, params(Constants.FIELD_CODE, code),
                () -> promoCodeService.deactivatePromoCode(promoCodes, code));
    }

    // ---------- История бронирований ----------

    /**
     * Возвращает сохранённые бронирования клиента, новые сверху.
     *
     * @param clientId id клиента
     * @return история клиента, пустая, если клиента нет
     */
    public List<Booking> getBookingHistory(Long clientId) {
        return read("getBookingHistory", new ArrayList<>(), () -> {
            Client client = stored.read(Client.class, clientId).orElse(null);
            return client == null ? new ArrayList<>() : historyService.getBookingHistory(client.getBookings(), client);
        });
    }

    /**
     * Отбирает из списка бронирования клиента, новые сверху.
     *
     * @param bookings список бронирований
     * @param client клиент
     * @return история клиента
     */
    public List<Booking> getBookingHistory(List<Booking> bookings, Client client) {
        return historyService.getBookingHistory(bookings, client);
    }

    /**
     * Отбирает сохранённую историю клиента по датам начала, границы включены.
     *
     * @param clientId id клиента
     * @param from начало периода
     * @param to конец периода
     * @return бронирования за период
     */
    public List<Booking> filterHistoryByDates(Long clientId, LocalDate from, LocalDate to) {
        return historyService.filterHistoryByDates(getBookingHistory(clientId), from, to);
    }

    /**
     * Отбирает историю по датам начала, границы включены.
     *
     * @param history история бронирований
     * @param from начало периода
     * @param to конец периода
     * @return бронирования за период
     */
    public List<Booking> filterHistoryByDates(List<Booking> history, LocalDate from, LocalDate to) {
        return historyService.filterHistoryByDates(history, from, to);
    }

    /**
     * Отбирает сохранённую историю клиента по статусу.
     *
     * @param clientId id клиента
     * @param status статус бронирования
     * @return бронирования с этим статусом
     */
    public List<Booking> filterHistoryByStatus(Long clientId, BookingStatus status) {
        return historyService.filterHistoryByStatus(getBookingHistory(clientId), status);
    }

    /**
     * Отбирает историю по статусу.
     *
     * @param history история бронирований
     * @param status статус бронирования
     * @return бронирования с этим статусом
     */
    public List<Booking> filterHistoryByStatus(List<Booking> history, BookingStatus status) {
        return historyService.filterHistoryByStatus(history, status);
    }

    /**
     * Описывает сохранённое бронирование одной строкой.
     *
     * @param bookingId id бронирования
     * @return описание или пустой Optional, если бронирования нет
     */
    public Optional<String> getBookingDetails(Long bookingId) {
        return read("getBookingDetails", Optional.empty(),
                () -> historyService.getBookingDetails(stored.readAll(Booking.class), bookingId));
    }

    /**
     * Описывает бронирование из списка одной строкой.
     *
     * @param bookings список бронирований
     * @param bookingId id бронирования
     * @return описание или пустой Optional, если бронирования нет
     */
    public Optional<String> getBookingDetails(List<Booking> bookings, Long bookingId) {
        return historyService.getBookingDetails(bookings, bookingId);
    }

    /**
     * Превращает историю в строки CSV.
     *
     * @param history история бронирований
     * @return строки, первая — заголовок
     */
    public List<String> exportHistoryToCsv(List<Booking> history) {
        return historyService.exportHistoryToCsv(history);
    }

    /**
     * Записывает сохранённую историю клиента в CSV-файл.
     *
     * @param clientId id клиента
     * @param path путь к файлу
     * @return true — файл записан, false — клиента нет или файл записать нельзя
     */
    public boolean exportHistoryToFile(Long clientId, String path) {
        boolean clientExists = read("exportHistoryToFile", false, () -> stored.read(Client.class, clientId).isPresent());
        return clientExists && historyService.exportHistoryToFile(getBookingHistory(clientId), path);
    }

    // ---------- Статистика ----------

    /**
     * Считает сохранённые неотменённые бронирования по помещениям.
     *
     * @return название помещения → количество
     */
    public Map<String, Long> getRoomStatistics() {
        return read("getRoomStatistics", new TreeMap<>(), () -> getRoomStatistics(stored.readAll(Booking.class)));
    }

    /**
     * Считает неотменённые бронирования по помещениям.
     *
     * @param bookings список бронирований
     * @return название помещения → количество
     */
    public Map<String, Long> getRoomStatistics(List<Booking> bookings) {
        return statisticsService.getRoomStatistics(bookings);
    }

    /**
     * Считает сохранённые неотменённые бронирования по датам.
     *
     * @return дата → количество
     */
    public Map<LocalDate, Long> getDateStatistics() {
        return read("getDateStatistics", new TreeMap<>(), () -> getDateStatistics(stored.readAll(Booking.class)));
    }

    /**
     * Считает неотменённые бронирования по датам.
     *
     * @param bookings список бронирований
     * @return дата → количество
     */
    public Map<LocalDate, Long> getDateStatistics(List<Booking> bookings) {
        return statisticsService.getDateStatistics(bookings);
    }

    /**
     * Считает сумму сохранённых оплат по способам, возвращённые оплаты не входят.
     *
     * @return способ оплаты → сумма
     */
    public Map<PaymentMethod, BigDecimal> getPaymentStatistics() {
        return read("getPaymentStatistics", new TreeMap<>(),
                () -> getPaymentStatistics(stored.readAll(Payment.class)));
    }

    /**
     * Считает сумму оплат по способам, возвращённые оплаты не входят.
     *
     * @param payments список оплат
     * @return способ оплаты → сумма
     */
    public Map<PaymentMethod, BigDecimal> getPaymentStatistics(List<Payment> payments) {
        return statisticsService.getPaymentStatistics(payments);
    }

    // ---------- Отзывы ----------

    /**
     * Оставляет отзыв о сохранённом завершённом бронировании. Оплаченное и уже прошедшее завершается само.
     *
     * @param bookingId id бронирования
     * @param rating оценка от 1 до 5
     * @param comment текст отзыва
     * @param now текущие дата и время
     * @return отзыв или пустой Optional при отказе
     */
    public Optional<Review> leaveReview(Long bookingId, int rating, String comment, LocalDateTime now) {
        return execute("leaveReview", Review.class, params(Constants.FIELD_ID, bookingId),
                () -> stored.leaveReview(bookingId, rating, comment, now));
    }

    /**
     * Оставляет отзыв о завершённом бронировании.
     *
     * @param booking бронирование
     * @param rating оценка от 1 до 5
     * @param comment текст отзыва
     * @param now текущие дата и время
     * @return отзыв или пустой Optional при отказе
     */
    public Optional<Review> leaveReview(Booking booking, int rating, String comment, LocalDateTime now) {
        return execute("leaveReview", Review.class, booking,
                () -> reviewService.leaveReview(booking, rating, comment, now));
    }

    /**
     * Возвращает сохранённые отзывы о помещении, новые сверху.
     *
     * @param roomId id помещения
     * @return список отзывов
     */
    public List<Review> getRoomReviews(Long roomId) {
        return read("getRoomReviews", new ArrayList<>(), () -> getRoomReviews(stored.readAll(Booking.class), roomId));
    }

    /**
     * Собирает отзывы о помещении, новые сверху.
     *
     * @param bookings список бронирований
     * @param roomId id помещения
     * @return список отзывов
     */
    public List<Review> getRoomReviews(List<Booking> bookings, Long roomId) {
        return reviewService.getRoomReviews(bookings, roomId);
    }

    /**
     * Считает среднюю оценку помещения по сохранённым отзывам.
     *
     * @param roomId id помещения
     * @return оценка или пустой Optional, если отзывов нет
     */
    public Optional<BigDecimal> getAverageRating(Long roomId) {
        return read("getAverageRating", Optional.empty(),
                () -> getAverageRating(stored.readAll(Booking.class), roomId));
    }

    /**
     * Считает среднюю оценку помещения.
     *
     * @param bookings список бронирований
     * @param roomId id помещения
     * @return оценка или пустой Optional, если отзывов нет
     */
    public Optional<BigDecimal> getAverageRating(List<Booking> bookings, Long roomId) {
        return reviewService.getAverageRating(bookings, roomId);
    }

    // ---------- Уведомления ----------

    /**
     * Создаёт напоминания об оплаченных бронированиях на ближайшие сутки. Повторно одно и то же не создаётся.
     *
     * @param now текущие дата и время
     * @return созданные напоминания
     */
    public List<Notification> sendReminders(LocalDateTime now) {
        List<Notification> sent = read("sendReminders", new ArrayList<>(), () -> stored.sendReminders(now));
        for (Notification reminder : sent) {
            recorder.record("sendReminders", Notification.class, reminder, HistoryStatus.SUCCESS);
        }
        return sent;
    }

    /**
     * Возвращает уведомления клиента.
     *
     * @param clientId id клиента
     * @return список уведомлений
     */
    public List<Notification> getNotifications(Long clientId) {
        return notifications().findByField(Constants.REF_USER, clientId);
    }

}