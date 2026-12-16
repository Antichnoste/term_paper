package ru.itmo.pathologic.repository;

import jakarta.persistence.EntityManager;
import java.sql.Array;
import java.sql.PreparedStatement;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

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
