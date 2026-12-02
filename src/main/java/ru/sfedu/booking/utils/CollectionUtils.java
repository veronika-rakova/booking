package ru.sfedu.booking.utils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.apache.log4j.Logger;

public final class CollectionUtils {

    private static final Logger log = Logger.getLogger(CollectionUtils.class);

    private CollectionUtils() {
    }

    public static <T> List<T> filter(List<T> items, Predicate<T> condition) {
        log.debug("filter[0]: start, items size = " + sizeOf(items) + ", condition is null = " + (condition == null));
        if (items == null) {
            log.error("filter[1]: items list is null, returning empty list");
            return new ArrayList<>();
        }
        if (condition == null) {
            log.warn("filter[2]: condition is null, returning copy of all items");
            return new ArrayList<>(items);
        }
        List<T> result = items.stream()
                .filter(Objects::nonNull)
                .filter(condition)
                .collect(Collectors.toList());
        log.debug("filter[3]: finished, result size = " + result.size());
        return result;
    }

    public static <T> List<T> sort(List<T> items, Comparator<T> comparator) {
        log.debug("sort[0]: start, items size = " + sizeOf(items) + ", comparator is null = " + (comparator == null));
        if (items == null) {
            log.error("sort[1]: items list is null, returning empty list");
            return new ArrayList<>();
        }
        List<T> result = items.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (comparator == null) {
            log.warn("sort[2]: comparator is null, returning items in original order");
            return result;
        }
        result.sort(comparator);
        log.debug("sort[3]: finished, result size = " + result.size());
        return result;
    }

    public static <T> Optional<T> findFirst(List<T> items, Predicate<T> condition) {
        log.debug("findFirst[0]: start, items size = " + sizeOf(items));
        if (items == null || condition == null) {
            log.error("findFirst[1]: items list or condition is null");
            return Optional.empty();
        }
        Optional<T> result = items.stream()
                .filter(Objects::nonNull)
                .filter(condition)
                .findFirst();
        log.debug("findFirst[2]: finished, found = " + result.isPresent());
        return result;
    }

    public static <T, K extends Comparable<? super K>> Map<K, Long> countBy(List<T> items, Function<T, K> classifier) {
        log.debug("countBy[0]: start, items size = " + sizeOf(items));
        if (items == null || classifier == null) {
            log.error("countBy[1]: items list or classifier is null, returning empty map");
            return new TreeMap<>();
        }
        Map<K, Long> result = items.stream()
                .filter(Objects::nonNull)
                .filter(item -> classifier.apply(item) != null)
                .collect(Collectors.groupingBy(classifier, TreeMap::new, Collectors.counting()));
        log.debug("countBy[2]: finished, result = " + result);
        return result;
    }

    public static <T, K extends Comparable<? super K>> Map<K, BigDecimal> sumBy(List<T> items, Function<T, K> classifier,
                                                                                Function<T, BigDecimal> valueGetter) {
        log.debug("sumBy[0]: start, items size = " + sizeOf(items));
        if (items == null || classifier == null || valueGetter == null) {
            log.error("sumBy[1]: items list, classifier or valueGetter is null, returning empty map");
            return new TreeMap<>();
        }
        Map<K, BigDecimal> result = items.stream()
                .filter(Objects::nonNull)
                .filter(item -> classifier.apply(item) != null && valueGetter.apply(item) != null)
                .collect(Collectors.groupingBy(classifier, TreeMap::new,
                        Collectors.reducing(BigDecimal.ZERO, valueGetter, BigDecimal::add)));
        result.replaceAll((key, value) -> MoneyUtils.round(value));
        log.debug("sumBy[2]: finished, result = " + result);
        return result;
    }

    public static <T> Long nextId(List<T> items, Function<T, Long> idGetter) {
        log.debug("nextId[0]: start, items size = " + sizeOf(items));
        if (items == null || idGetter == null) {
            log.error("nextId[1]: items list or idGetter is null, returning 1");
            return 1L;
        }
        long maxId = items.stream()
                .filter(Objects::nonNull)
                .map(idGetter)
                .filter(Objects::nonNull)
                .mapToLong(Long::longValue)
                .max()
                .orElse(0L);
        Long result = maxId + 1;
        log.debug("nextId[2]: max id = " + maxId + ", next id = " + result);
        return result;
    }

    private static String sizeOf(List<?> items) {
        return items == null ? "null" : String.valueOf(items.size());
    }
}