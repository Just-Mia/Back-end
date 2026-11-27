package com.example.printershop.notification;

import com.example.printershop.common.dto.MailMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;


@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);

    private final List<NotificationReceipt> sent = new CopyOnWriteArrayList<>();
    private final long delayMs;

    public NotificationController(@Value("${notification.simulated-delay-ms:1000}") long delayMs) {
        this.delayMs = delayMs;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public NotificationReceipt send(@RequestBody MailMessage message) {
        sleep(delayMs);
        NotificationReceipt receipt = new NotificationReceipt(UUID.randomUUID().toString(), message.to(), "SENT");
        sent.add(receipt);
        log.info("[Mail] sent '{}' to {}", message.subject(), message.to());
        return receipt;
    }

    @GetMapping
    public List<NotificationReceipt> history() {
        return List.copyOf(sent);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while sending", e);
        }
    }
}
