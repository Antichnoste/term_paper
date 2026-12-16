package ru.itmo.pathologic.dto;

import java.math.BigDecimal;

public final class Views {
    private Views() {}

    public record StockView(Integer warehouseId, Integer resourceTypeId, BigDecimal quantity) {}

    public record MapView(
            Integer districtId, String name, boolean quarantine, String restrictions) {}
}
