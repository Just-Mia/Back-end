package com.example.printershop.notification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@SpringBootTest(properties = {"spring.kafka.listener.auto-startup=false", "KAFKA_BOOTSTRAP_SERVERS=kafka:9092"})
class NotificationServiceTest {


    @Autowired
    private WebApplicationContext context;



    @Autowired
    private Environment environment;

    @Autowired
    private NotificationStore store;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void ownApplicationYmlDefinesOwnPortAndName() {
        assertThat(environment.getProperty("server.port")).isEqualTo("8082");
        assertThat(environment.getProperty("spring.application.name")).isEqualTo("notification-service");
    }

    @Test
    void brokerAddressComesFromTheEnvironmentVariable() {
        assertThat(environment.getProperty("spring.kafka.bootstrap-servers")).isEqualTo("kafka:9092");
    }

    @Test
    void processedNotificationsAreVisibleThroughTheEndpoint() throws Exception {
        store.addOnce("endpoint-event", "history-user", "Order #1 confirmed");

        mockMvc.perform(get("/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.to == 'history-user')]").isNotEmpty());
    }
}
