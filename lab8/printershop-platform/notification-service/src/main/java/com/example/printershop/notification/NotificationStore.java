package com.example.printershop.notification;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;


@Component
public class NotificationStore {
    private final List<NotificationReceipt> sent = new CopyOnWriteArrayList<>();
    private final Set<String> processedEvents = ConcurrentHashMap.newKeySet();

    public boolean addOnce(String eventId, String to, String subject) {
        if (!processedEvents.add(eventId)) {
            return false;
        }
        sent.add(new NotificationReceipt(eventId, to, subject, "SENT"));
        return true;
    }

    public List<NotificationReceipt> all() {
        return List.copyOf(sent);
    }
}
