package ru.sfedu.booking;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.apache.log4j.Logger;

import ru.sfedu.booking.exception.DataSourceException;
import ru.sfedu.booking.model.common.PaymentMethod;
import ru.sfedu.booking.model.rooms.AvailabilitySlot;
import ru.sfedu.booking.model.rooms.Room;
import ru.sfedu.booking.model.rooms.RoomStatus;
import ru.sfedu.booking.model.users.Client;
import ru.sfedu.booking.repository.StorageType;
import ru.sfedu.booking.utils.ConfigurationUtil;
import ru.sfedu.booking.utils.JsonConverter;
import ru.sfedu.booking.utils.PropertiesConfigurationUtil;

public final class Main {

    static final int DONE = 0;
    static final int WRONG_COMMAND = 1;
    static final int STORAGE_FAILURE = 2;
    static final int REFUSED = 3;

    private static final Logger log = Logger.getLogger(Main.class);

    private static final LocalTime OPEN_TIME = LocalTime.of(8, 0);
    private static final LocalTime CLOSE_TIME = LocalTime.of(22, 0);

    private Main() {
    }

    public static void main(String[] args) {
        int code = run(new PropertiesConfigurationUtil(), args);
        if (code != DONE) {
            System.exit(code);
        }
    }

    static int run(ConfigurationUtil config, String... args) {
        try {
            StorageType type = StorageType.valueOf(argument(args, 0).toUpperCase(Locale.ROOT));
            String operation = argument(args, 1);
            try (BookingClient api = new BookingClient(config, type)) {
                if (api.getStorageType() != type) {
                    log.error("run[0]: storage " + type + " is not available, operation is not started");
                    return STORAGE_FAILURE;
                }
                return report(operation, execute(api, operation, args));
            }
        } catch (DataSourceException e) {
            log.error("run[1]: storage failure: " + e.getMessage());
            return STORAGE_FAILURE;
        } catch (IllegalArgumentException | DateTimeException e) {
            log.error("run[2]: wrong command: " + e.getMessage());
            log.info(Constants.MESSAGE_USAGE);
            return WRONG_COMMAND;
        }
    }

    private static int report(String operation, Optional<List<?>> result) {
        if (result.isEmpty()) {
            log.warn("report[0]: " + operation + " is refused by business rules, see messages above");
            return REFUSED;
        }
        for (Object item : result.get()) {
            log.info("report[1]: " + (item instanceof Map<?, ?> ? item : JsonConverter.toJson(JsonConverter.objectToMap(item))));
        }
        log.info("report[2]: " + operation + " is done, results = " + result.get().size());
        return DONE;
    }

    private static Optional<List<?>> execute(BookingClient api, String operation, String[] args) {
        LocalDateTime now = LocalDateTime.now();
        return switch (operation) {
            case "rooms" -> Optional.of(api.rooms().findAll());
            case "bookings" -> Optional.of(api.getBookingHistory(number(args, 2)));
            case "history" -> Optional.of(api.history().findAll());
            case "statistics" -> Optional.of(List.of(api.getRoomStatistics(), api.getPaymentStatistics()));
            case "registerClient" -> one(api.registerClient(newClient(args), now));
            case "addRoom" -> one(api.addRoom(newRoom(args), now));
            case "createBooking" -> {
                LocalDateTime start = LocalDateTime.parse(argument(args, 4));
                yield one(api.createBooking(number(args, 2), number(args, 3), start, start.plusHours(number(args, 5)),
                        Math.toIntExact(number(args, 6)), now));
            }
            case "payBooking" -> one(api.payBooking(number(args, 2), PaymentMethod.valueOf(argument(args, 3)), null, now));
            case "cancelBooking" -> one(api.cancelBooking(number(args, 2), argument(args, 3), now));
            case "deleteRoom" -> api.deleteRoom(number(args, 2)) ? Optional.of(List.of()) : Optional.empty();
            default -> throw new IllegalArgumentException("unknown operation " + operation);
        };
    }

    private static Optional<List<?>> one(Optional<?> result) {
        return result.map(List::of);
    }

    private static Client newClient(String[] args) {
        Client client = new Client();
        client.setEmail(argument(args, 2));
        client.setFirstName(argument(args, 3));
        return client;
    }

    private static Room newRoom(String[] args) {
        Room room = new Room();
        room.setName(argument(args, 2));
        room.setCapacity(Math.toIntExact(number(args, 3)));
        room.setHourlyRate(new BigDecimal(argument(args, 4)));
        room.setStatus(RoomStatus.AVAILABLE);
        for (DayOfWeek day : DayOfWeek.values()) {
            AvailabilitySlot slot = new AvailabilitySlot();
            slot.setRoom(room);
            slot.setDayOfWeek(day);
            slot.setOpenTime(OPEN_TIME);
            slot.setCloseTime(CLOSE_TIME);
            slot.setActive(true);
            room.getSlots().add(slot);
        }
        return room;
    }

    private static String argument(String[] args, int index) {
        if (index >= args.length || args[index].isBlank()) {
            throw new IllegalArgumentException("argument " + (index + 1) + " is missing");
        }
        return args[index].trim();
    }

    private static Long number(String[] args, int index) {
        return Long.valueOf(argument(args, index));
    }
}