package ru.itmo.pathologic.config;

import org.hibernate.boot.model.naming.Identifier;
import org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl;
import org.hibernate.engine.jdbc.env.spi.JdbcEnvironment;

/**
 * Добавляет префикс к именам таблиц, чтобы курсовая не пересекалась с другим проектом в s466113.
 */
public class PathologicNamingStrategy extends PhysicalNamingStrategyStandardImpl {
    @Override
    public Identifier toPhysicalTableName(Identifier name, JdbcEnvironment environment) {
        return name == null
                ? null
                : Identifier.toIdentifier("pathologic_" + name.getText(), name.isQuoted());
    }
}
