package ru.itmo.pathologic.config;

import jakarta.persistence.EntityManagerFactory;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class PersistenceConfig {
    @Bean PlatformTransactionManager transactionManager(EntityManagerFactory entities,DataSource dataSource) {
        var manager=new JpaTransactionManager(entities);
        manager.setDataSource(dataSource);
        return manager;
    }
}
