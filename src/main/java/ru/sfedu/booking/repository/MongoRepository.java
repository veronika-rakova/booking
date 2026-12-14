package ru.sfedu.booking.repository;

import java.util.List;
import java.util.Optional;

/**
 * Единый интерфейс хранилища одной сущности: создать, прочитать, изменить, удалить.
 * Отказ («не найдено», «уже есть») возвращается как false или пустой результат,
 * технический сбой хранилища — исключение DataSourceException.
 *
 * @param <T>  класс сущности
 * @param <ID> тип идентификатора
 */
public interface MongoRepository<T, ID> {

    /**
     * Сохраняет новую запись. Если id не задан, он генерируется и записывается в объект.
     *
     * @param entity новая сущность
     * @return true — создано, false — передан null или такой id уже занят
     */
    boolean create(T entity);

    /**
     * Ищет запись по идентификатору.
     *
     * @param id идентификатор
     * @return найденная сущность или пустой Optional
     */
    Optional<T> findById(ID id);

    /**
     * Читает все записи.
     *
     * @return список сущностей, возможно пустой
     */
    List<T> findAll();

    /**
     * Ищет записи, у которых поле в хранилище равно значению.
     *
     * @param field имя поля в хранилище
     * @param value искомое значение
     * @return список найденных сущностей
     */
    List<T> findByField(String field, Object value);

    /**
     * Заменяет существующую запись с тем же id.
     *
     * @param entity сущность с новыми значениями
     * @return true — изменено, false — записи с таким id нет
     */
    boolean update(T entity);

    /**
     * Удаляет запись по идентификатору.
     *
     * @param id идентификатор
     * @return true — удалено, false — записи с таким id нет
     */
    boolean deleteById(ID id);

    /**
     * Считает записи.
     *
     * @return количество записей
     */
    long count();
}