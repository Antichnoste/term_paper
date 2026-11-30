package ru.itmo.pathologic.config;

import org.hibernate.boot.model.naming.Identifier;
import org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl;
import org.hibernate.engine.jdbc.env.spi.JdbcEnvironment;

/** Keeps the logical stage-2 table names while isolating deployment in s466113. */
public class PathologicNamingStrategy extends PhysicalNamingStrategyStandardImpl {
    @Override public Identifier toPhysicalTableName(Identifier name,JdbcEnvironment environment) {
        return name==null?null:Identifier.toIdentifier("pathologic_"+name.getText(),name.isQuoted());
    }
}
