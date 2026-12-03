package ru.sfedu.booking.utils;

import java.net.URL;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.After;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import ru.sfedu.booking.Constants;

public abstract class ConfigurationUtilTestBase {

    private static final String MISSING_KEY = "no.such.key";
    private static final String MISSING_FILE = "missing-environment.cfg";

    protected ConfigurationUtil util;
    private String originalPath;

    protected abstract ConfigurationUtil createUtil();

    protected abstract String getPathPropertyName();

    protected abstract String getDefaultPath();

    protected abstract String getAlternativeFileName();

    @Before
    public void setUp() {
        originalPath = System.getProperty(getPathPropertyName());
        System.clearProperty(getPathPropertyName());
        util = createUtil();
    }

    @After
    public void tearDown() {
        if (originalPath == null) {
            System.clearProperty(getPathPropertyName());
        } else {
            System.setProperty(getPathPropertyName(), originalPath);
        }
    }

    @Test
    public void testGetPlanetsList() {
        List<String> planets = util.getList(Constants.PLANETS);
        System.out.println(getClass().getSimpleName() + " planets: " + planets);
        Assert.assertEquals(Arrays.asList("Земля", "Сатурн", "Марс", "Венера"), planets);
    }

    @Test
    public void testGetMonthsMap() {
        Map<Integer, String> months = util.getMap(Constants.MONTHS);
        System.out.println(getClass().getSimpleName() + " months: " + months);
        Assert.assertEquals(12, months.size());
        Assert.assertEquals("Январь", months.get(1));
        Assert.assertEquals("Июнь", months.get(6));
        Assert.assertEquals("Декабрь", months.get(12));
    }

    @Test
    public void testDefaultPath() {
        String path = util.getConfigPath();
        Optional<String> host = util.getString(Constants.MONGO_HOST);
        Optional<Integer> port = util.getInt(Constants.MONGO_PORT);
        Optional<String> testDatabase = util.getString(Constants.MONGO_TEST_DATABASE);
        System.out.println(getClass().getSimpleName() + " default path: " + path + ", host: " + host.orElse(null)
                + ", port: " + port.orElse(null) + ", test database: " + testDatabase.orElse(null));
        Assert.assertEquals(getDefaultPath(), path);
        Assert.assertEquals(Optional.of("localhost"), host);
        Assert.assertEquals(Optional.of(27017), port);
        Assert.assertEquals(Optional.of("booking_history_test"), testDatabase);
    }

    @Test
    public void testOverridePathBySystemProperty() throws Exception {
        URL resource = getClass().getClassLoader().getResource(getAlternativeFileName());
        Assert.assertNotNull(resource);
        String alternativePath = Paths.get(resource.toURI()).toString();
        System.setProperty(getPathPropertyName(), alternativePath);
        List<String> planets = util.getList(Constants.PLANETS);
        Map<Integer, String> months = util.getMap(Constants.MONTHS);
        Optional<String> host = util.getString(Constants.MONGO_HOST);
        System.out.println(getClass().getSimpleName() + " path: " + util.getConfigPath());
        System.out.println(getClass().getSimpleName() + " alternative planets: " + planets + ", months: " + months
                + ", host: " + host.orElse(null));
        Assert.assertEquals(alternativePath, util.getConfigPath());
        Assert.assertEquals(Arrays.asList("Меркурий", "Юпитер", "Нептун"), planets);
        Assert.assertEquals(3, months.size());
        Assert.assertEquals("Июнь", months.get(6));
        Assert.assertEquals(Optional.of("127.0.0.1"), host);
    }

    @Test
    public void testMissingKey() {
        Optional<String> value = util.getString(MISSING_KEY);
        Optional<Integer> number = util.getInt(MISSING_KEY);
        List<String> list = util.getList(MISSING_KEY);
        Map<Integer, String> map = util.getMap(MISSING_KEY);
        System.out.println(getClass().getSimpleName() + " missing key: " + value + ", " + number + ", " + list + ", " + map);
        Assert.assertFalse(value.isPresent());
        Assert.assertFalse(number.isPresent());
        Assert.assertTrue(list.isEmpty());
        Assert.assertTrue(map.isEmpty());
    }

    @Test
    public void testMissingFile() {
        System.setProperty(getPathPropertyName(), MISSING_FILE);
        List<String> planets = util.getList(Constants.PLANETS);
        Map<Integer, String> months = util.getMap(Constants.MONTHS);
        Optional<String> host = util.getString(Constants.MONGO_HOST);
        System.out.println(getClass().getSimpleName() + " missing file: " + planets + ", " + months + ", " + host);
        Assert.assertTrue(planets.isEmpty());
        Assert.assertTrue(months.isEmpty());
        Assert.assertFalse(host.isPresent());
    }

    @Test
    public void testPathFromCommandLine() {
        Assume.assumeNotNull(originalPath);
        System.setProperty(getPathPropertyName(), originalPath);
        List<String> planets = util.getList(Constants.PLANETS);
        System.out.println(getClass().getSimpleName() + " path from -D: " + util.getConfigPath() + ", planets: " + planets);
        Assert.assertEquals(originalPath, util.getConfigPath());
        Assert.assertFalse(planets.isEmpty());
    }
}