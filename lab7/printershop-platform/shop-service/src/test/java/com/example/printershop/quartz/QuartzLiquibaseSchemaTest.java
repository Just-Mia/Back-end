package com.example.printershop.quartz;

import liquibase.integration.spring.SpringLiquibase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;


class QuartzLiquibaseSchemaTest {

    private static final List<String> QUARTZ_TABLES = List.of(
            "qrtz_job_details", "qrtz_triggers", "qrtz_simple_triggers", "qrtz_cron_triggers",
            "qrtz_simprop_triggers", "qrtz_blob_triggers", "qrtz_calendars", "qrtz_paused_trigger_grps",
            "qrtz_fired_triggers", "qrtz_scheduler_state", "qrtz_locks");


    @Test
    @DisplayName("Liquibase створює всі 11 таблиць QRTZ_* (changeset 003) та структури для завдань (changeset 002)")
    void liquibaseCreatesQuartzTables() throws Exception {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:quartz_schema;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");

        SpringLiquibase liquibase = new SpringLiquibase();
        liquibase.setDataSource(dataSource);
        liquibase.setResourceLoader(new DefaultResourceLoader());
        liquibase.setChangeLog("classpath:db/changelog/changelog-master.xml");
        liquibase.afterPropertiesSet();

        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        List<String> tables = jdbc.queryForList(
                "select lower(table_name) from information_schema.tables", String.class);
        assertThat(tables).containsAll(QUARTZ_TABLES).contains("daily_order_reports");

        Integer followUpColumns = jdbc.queryForObject(
                "select count(*) from information_schema.columns where lower(table_name) = 'orders' "
                        + "and lower(column_name) in ('follow_up_sent_at', 'follow_up_attempts')", Integer.class);
        assertThat(followUpColumns).isEqualTo(2);

        Integer quartzChangeSets = jdbc.queryForObject(
                "select count(*) from databasechangelog where id = '003-create-quartz-tables'", Integer.class);
        assertThat(quartzChangeSets).isEqualTo(1);
    }


    @Test
    @DisplayName("Spring Boot налаштований на JDBC job store і не створює схему сам (initialize-schema: never)")
    void springBootIsConfiguredNotToCreateTheSchema() throws Exception {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));
        Properties properties = yaml.getObject();


        assertThat(properties.getProperty("spring.quartz.job-store-type")).isEqualTo("jdbc");
        assertThat(properties.getProperty("spring.quartz.jdbc.initialize-schema")).isEqualTo("never");
    }
}
