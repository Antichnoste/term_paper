package ru.itmo.pathologic.repository;

import lombok.RequiredArgsConstructor;
import jakarta.persistence.EntityManager;
import java.sql.Array;
import java.sql.PreparedStatement;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/**
 * Вызывает операции PL/pgSQL в общей транзакции JPA и JDBC, не дублируя их алгоритмы в Java.
 *
 * <p>MANDATORY требует открытую транзакцию сервиса. Перед вызовом flush отправляет изменения JPA, а
 * clear после вызова исключает чтение устаревших сущностей, измененных SQL-процедурой.
 */
@Repository
@Transactional(propagation = Propagation.MANDATORY)
@RequiredArgsConstructor
public class CriticalOperations {
    private final JdbcTemplate jdbc;
    private final EntityManager entities;

    public int changeQuarantine(
            int district,
            int assessment,
            String action,
            String restrictions,
            String reason,
            int author) {
        // Передаем в БД еще не отправленные изменения JPA до выполнения SQL-процедуры.
        entities.flush();
        Integer id =
                jdbc.queryForObject(
                        "SELECT pathologic_change_quarantine(?,?,?,?,?,?)",
                        Integer.class,
                        district,
                        assessment,
                        action,
                        restrictions,
                        reason,
                        author);
        // Процедура могла изменить те же строки: убираем устаревшие сущности из контекста JPA.
        entities.clear();
        return id;
    }

    public void dispatchDelivery(int trip, int author) {
        entities.flush();
        jdbc.update("CALL pathologic_dispatch_delivery(?,?)", trip, author);
        entities.clear();
    }

    public void finishTrip(int trip, String confirmation, int author) {
        entities.flush();
        jdbc.update("CALL pathologic_finish_trip(?,?,?)", trip, confirmation, author);
        entities.clear();
    }

    public int receiveResource(int trip, int resource, int author) {
        entities.flush();
        Integer id =
                jdbc.queryForObject(
                        "SELECT pathologic_receive_resource(?,?,?)",
                        Integer.class,
                        trip,
                        resource,
                        author);
        entities.clear();
        return id;
    }

    /** Метки передаются как PostgreSQL text[], включая корректный пустой массив. */
    public void finishExpedition(int expedition, String report, List<String> labels) {
        entities.flush();
        ConnectionCallback<Void> finish = connection -> {
            Array labelsArray = connection.createArrayOf("text", labels.toArray(new String[0]));
            try (PreparedStatement call =
                    connection.prepareStatement("CALL pathologic_finish_expedition(?,?,?)")) {
                call.setInt(1, expedition);
                call.setString(2, report);
                call.setArray(3, labelsArray);
                call.execute();
            } finally {
                labelsArray.free();
            }
            return null;
        };
        jdbc.execute(finish);
        entities.clear();
    }

    public void completeRelocation(int relocation) {
        entities.flush();
        jdbc.update("CALL pathologic_complete_relocation(?)", relocation);
        entities.clear();
    }
}
