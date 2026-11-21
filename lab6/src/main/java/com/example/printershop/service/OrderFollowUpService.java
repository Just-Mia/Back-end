package com.example.printershop.service;

import com.example.printershop.domain.model.Order;
import com.example.printershop.integration.MailGateway;
import com.example.printershop.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;


@Slf4j
@Service
@RequiredArgsConstructor

public class OrderFollowUpService {

    private final OrderRepository orderRepository;
    private final MailGateway mailGateway;
    private final Clock clock;


    @Transactional
    public int sendFollowUps(int batchSize, long minAgeMinutes, int maxAttempts) {
        if (batchSize < 1) {
            throw new IllegalArgumentException("batchSize must be positive, was " + batchSize);
        }
        if (minAgeMinutes < 0) {
            throw new IllegalArgumentException("minAgeMinutes must not be negative, was " + minAgeMinutes);
        }
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be positive, was " + maxAttempts);
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Order> pending = orderRepository.findPendingFollowUps(
                maxAttempts, now.minusMinutes(minAgeMinutes), PageRequest.of(0, batchSize));
        if (pending.isEmpty()) {
            return 0;
        }

        int sent = 0;
        for (Order order : pending) {
            try {
                mailGateway.send(order.getCustomerUsername(),
                        "How was your order #" + order.getId() + "?",
                        "Your order #" + order.getId() + " was placed a while ago - please tell us how it went.");
                order.setFollowUpSentAt(now);
                sent++;
            } catch (RuntimeException e) {
                order.setFollowUpAttempts(order.getFollowUpAttempts() + 1);
                if (order.getFollowUpAttempts() >= maxAttempts) {
                    log.error("[FollowUp] order {} - giving up after {} failed attempt(s)",
                            order.getId(), order.getFollowUpAttempts(), e);
                } else {
                    log.warn("[FollowUp] order {} - attempt {}/{} failed, will retry on a later run: {}",
                            order.getId(), order.getFollowUpAttempts(), maxAttempts, e.getMessage());
                }
            }
        }
        orderRepository.saveAll(pending);
        return sent;
    }
}
