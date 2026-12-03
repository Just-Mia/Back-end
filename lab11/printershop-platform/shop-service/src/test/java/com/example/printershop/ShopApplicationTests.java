package com.example.printershop;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

@SpringBootTest

class ShopApplicationTests {
    static {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }


    @BeforeAll
    static void infrastructureIsUp() {
        assumeTrue(isReachable(5435) && isReachable(8081),
                "PostgreSQL (5435) and Keycloak (8081) are not running - start them with docker compose");
    }



    private static boolean isReachable(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("localhost", port), 500);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    @Test
    void contextLoads() {
    }
}
