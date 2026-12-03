package ru.sfedu.booking.utils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ConfigurationUtil {

    String getConfigPath();

    Optional<String> getString(String key);

    Optional<Integer> getInt(String key);

    List<String> getList(String key);

    Map<Integer, String> getMap(String key);
}