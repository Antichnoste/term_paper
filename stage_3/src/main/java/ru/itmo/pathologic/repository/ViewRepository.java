package ru.itmo.pathologic.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.itmo.pathologic.dto.Views;
import java.util.List;

/** Чтение SQL-представлений. Остатки и публичная карта рассчитываются средствами PostgreSQL. */
@Repository
@RequiredArgsConstructor
public class ViewRepository {
    private final JdbcTemplate jdbc;

    public List<Views.MapView> publicMap() {
        return jdbc.query(
                "SELECT district_id,name,quarantine,restrictions FROM pathologic_public_map ORDER BY district_id",
                (r, n) ->
                        new Views.MapView(
                                r.getInt(1), r.getString(2), r.getBoolean(3), r.getString(4)));
    }

    public List<Views.StockView> stock() {
        return jdbc.query(
                "SELECT warehouse_id,resource_type_id,quantity FROM pathologic_stock ORDER BY warehouse_id,resource_type_id",
                (r, n) -> new Views.StockView(r.getInt(1), r.getInt(2), r.getBigDecimal(3)));
    }
}
