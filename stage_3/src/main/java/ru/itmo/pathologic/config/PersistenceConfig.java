package ru.itmo.pathologic.config;

import jakarta.persistence.EntityManagerFactory;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

/** Общий менеджер транзакций для JPA и JDBC, использующих одно подключение к PostgreSQL. */
@Configuration
public class PersistenceConfig {
    /** Один DataSource позволяет JdbcTemplate присоединиться к уже открытой JPA-транзакции. */
    @Bean
    PlatformTransactionManager transactionManager(
            EntityManagerFactory entities, DataSource dataSource) {
        JpaTransactionManager manager = new JpaTransactionManager(entities);
        manager.setDataSource(dataSource);
        return manager;
    }
}
