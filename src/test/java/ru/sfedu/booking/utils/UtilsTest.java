package ru.sfedu.booking.utils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

public class UtilsTest {

    private List<String> words;
    private List<Integer> numbers;

    @Before
    public void setUp() {
        words = new ArrayList<>(Arrays.asList("pear", "apple", null, "plum", "banana"));
        numbers = new ArrayList<>(Arrays.asList(5, 3, 8, 1));
    }

    @Test
    public void testFilterGeneric() {
        List<String> result = CollectionUtils.filter(words, word -> word.startsWith("p"));
        List<Integer> even = CollectionUtils.filter(numbers, number -> number % 2 == 0);
        System.out.println("Words with p: " + result + ", even numbers: " + even);
        Assert.assertEquals(Arrays.asList("pear", "plum"), result);
        Assert.assertEquals(Arrays.asList(8), even);
        Assert.assertEquals(5, words.size());
    }

    @Test
    public void testFilterNullListOrCondition() {
        List<String> nullList = CollectionUtils.filter(null, word -> true);
        List<String> nullCondition = CollectionUtils.filter(words, null);
        System.out.println("Null list: " + nullList + ", null condition: " + nullCondition);
        Assert.assertTrue(nullList.isEmpty());
        Assert.assertEquals(5, nullCondition.size());
    }

    @Test
    public void testSortGeneric() {
        List<String> byLength = CollectionUtils.sort(words, Comparator.comparing(String::length));
        List<Integer> descending = CollectionUtils.sort(numbers, Comparator.reverseOrder());
        System.out.println("Words by length: " + byLength + ", numbers desc: " + descending);
        Assert.assertEquals("pear", byLength.get(0));
        Assert.assertEquals("banana", byLength.get(3));
        Assert.assertEquals(Arrays.asList(8, 5, 3, 1), descending);
        Assert.assertEquals(Integer.valueOf(5), numbers.get(0));
    }

    @Test
    public void testSortNullListOrComparator() {
        List<Integer> nullList = CollectionUtils.sort(null, Comparator.<Integer>naturalOrder());
        List<Integer> nullComparator = CollectionUtils.sort(numbers, null);
        System.out.println("Null list: " + nullList + ", null comparator: " + nullComparator);
        Assert.assertTrue(nullList.isEmpty());
        Assert.assertEquals(numbers, nullComparator);
    }

    @Test
    public void testFindFirst() {
        Optional<Integer> found = CollectionUtils.findFirst(numbers, number -> number > 4);
        Optional<Integer> notFound = CollectionUtils.findFirst(numbers, number -> number > 100);
        System.out.println("First > 4: " + found.orElse(null) + ", first > 100 present: " + notFound.isPresent());
        Assert.assertEquals(Integer.valueOf(5), found.get());
        Assert.assertFalse(notFound.isPresent());
    }

    @Test
    public void testCountBy() {
        Map<Integer, Long> byLength = CollectionUtils.countBy(words, String::length);
        System.out.println("Words count by length: " + byLength);
        Assert.assertEquals(Long.valueOf(2L), byLength.get(4));
        Assert.assertEquals(Long.valueOf(1L), byLength.get(5));
        Assert.assertEquals(Long.valueOf(1L), byLength.get(6));
    }

    @Test
    public void testSumBy() {
        List<String> prices = Arrays.asList("a:10.005", "a:5", "b:1.1");
        Map<String, BigDecimal> sums = CollectionUtils.sumBy(prices,
                item -> item.split(":")[0], item -> new BigDecimal(item.split(":")[1]));
        System.out.println("Sums by key: " + sums);
        Assert.assertEquals(new BigDecimal("15.01"), sums.get("a"));
        Assert.assertEquals(new BigDecimal("1.10"), sums.get("b"));
    }

    @Test
    public void testNextId() {
        Long next = CollectionUtils.nextId(Arrays.asList(3L, 7L, 5L), id -> id);
        Long first = CollectionUtils.nextId(new ArrayList<Long>(), id -> id);
        System.out.println("Next id: " + next + ", first id: " + first);
        Assert.assertEquals(Long.valueOf(8L), next);
        Assert.assertEquals(Long.valueOf(1L), first);
    }

    @Test
    public void testRoundHalfUp() {
        BigDecimal up = MoneyUtils.round(new BigDecimal("2.345"));
        BigDecimal down = MoneyUtils.round(new BigDecimal("2.344"));
        BigDecimal nullValue = MoneyUtils.round(null);
        System.out.println("2.345 -> " + up + ", 2.344 -> " + down + ", null -> " + nullValue);
        Assert.assertEquals(new BigDecimal("2.35"), up);
        Assert.assertEquals(new BigDecimal("2.34"), down);
        Assert.assertEquals(new BigDecimal("0.00"), nullValue);
    }

    @Test
    public void testCalculatePrice() {
        BigDecimal ninetyMinutes = MoneyUtils.calculatePrice(new BigDecimal("1000.00"), 90);
        BigDecimal twentyMinutes = MoneyUtils.calculatePrice(new BigDecimal("100.00"), 20);
        BigDecimal zeroMinutes = MoneyUtils.calculatePrice(new BigDecimal("100.00"), 0);
        System.out.println("90 min = " + ninetyMinutes + ", 20 min = " + twentyMinutes + ", 0 min = " + zeroMinutes);
        Assert.assertEquals(new BigDecimal("1500.00"), ninetyMinutes);
        Assert.assertEquals(new BigDecimal("33.33"), twentyMinutes);
        Assert.assertEquals(new BigDecimal("0.00"), zeroMinutes);
    }

    @Test
    public void testApplyDiscount() {
        BigDecimal tenPercent = MoneyUtils.applyDiscount(new BigDecimal("199.99"), 10);
        BigDecimal wrongPercent = MoneyUtils.applyDiscount(new BigDecimal("100"), 120);
        System.out.println("199.99 - 10% = " + tenPercent + ", 100 with 120% = " + wrongPercent);
        Assert.assertEquals(new BigDecimal("179.99"), tenPercent);
        Assert.assertEquals(new BigDecimal("100.00"), wrongPercent);
    }
}