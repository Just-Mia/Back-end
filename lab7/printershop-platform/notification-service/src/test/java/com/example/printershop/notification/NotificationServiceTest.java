package com.example.printershop.notification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;



@SpringBootTest(properties = "notification.simulated-delay-ms=0")
class NotificationServiceTest {



    @Autowired
    private WebApplicationContext context;



    @Autowired
    private Environment environment;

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
    void sendAcceptsAMailAndReturnsReceipt() throws Exception {
        mockMvc.perform(post("/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"to\":\"customer\",\"subject\":\"Hi\",\"body\":\"Hello\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.to").value("customer"))
                .andExpect(jsonPath("$.status").value("SENT"));
    }

    @Test
    void sentMailsAppearInHistory() throws Exception {
        mockMvc.perform(post("/notifications")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"to\":\"history-user\",\"subject\":\"S\",\"body\":\"B\"}"));

        mockMvc.perform(get("/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.to == 'history-user')]").isNotEmpty());
    }
}
