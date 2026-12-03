package com.example.printershop.audit;

import liquibase.integration.spring.SpringLiquibase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class AuditLiquibaseSchemaTest {

    private static final List<String> TABLES = List.of(
            "revinfo", "products_aud", "orders_aud", "order_items_aud",
            "batch_job_instance", "batch_job_execution", "batch_job_execution_params", "batch_step_execution",
            "batch_step_execution_context", "batch_job_execution_context");

    @Test
    @DisplayName("Liquibase створює audit-таблиці та таблиці Spring Batch")
    void liquibaseCreatesAuditAndBatchTables() throws Exception {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:audit_schema;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");

        SpringLiquibase liquibase = new SpringLiquibase();
        liquibase.setDataSource(dataSource);
        liquibase.setResourceLoader(new DefaultResourceLoader());
        liquibase.setChangeLog("classpath:db/changelog/changelog-master.xml");
        liquibase.afterPropertiesSet();

        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        List<String> tables = jdbc.queryForList("select lower(table_name) from information_schema.tables", String.class);
        assertThat(tables).containsAll(TABLES);

        Integer auditColumns = jdbc.queryForObject(
                "select count(*) from information_schema.columns where lower(table_name) = 'products' "
                        + "and lower(column_name) in ('created_at', 'created_by', 'updated_at', 'updated_by')",
                Integer.class);
        assertThat(auditColumns).isEqualTo(4);
    }

    @Test
    @DisplayName("Spring Batch не створює схему автоматично")
    void batchSchemaIsNotInitializedAutomatically() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));
        Properties properties = yaml.getObject();

        assertThat(properties.getProperty("spring.batch.jdbc.initialize-schema")).isEqualTo("never");
        assertThat(properties.getProperty("spring.batch.job.enabled")).isEqualTo("false");
    }
}
