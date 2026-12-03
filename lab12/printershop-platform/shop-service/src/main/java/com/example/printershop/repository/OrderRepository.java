package com.example.printershop.repository;

import com.example.printershop.domain.dto.OrderRow;
import com.example.printershop.domain.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import java.time.OffsetDateTime;
import java.util.List;


public interface OrderRepository extends JpaRepository<Order, Integer> {

    @Query("SELECT DISTINCT o FROM Order o " + "JOIN FETCH o.items oi " + "JOIN FETCH oi.product " + "WHERE o.customerUsername = :username")
    List<Order> findByCustomerUsername(@Param("username") String username);


    @Query("SELECT o FROM Order o WHERE o.followUpSentAt IS NULL AND o.followUpAttempts < :maxAttempts " + "AND o.createdAt < :cutoff ORDER BY o.id")
    List<Order> findPendingFollowUps(@Param("maxAttempts") int maxAttempts, @Param("cutoff") OffsetDateTime cutoff, Pageable pageable);

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(OffsetDateTime from, OffsetDateTime to);

    @Query("SELECT COALESCE(SUM(i.quantity), 0L) FROM OrderItem i " + "WHERE i.order.createdAt >= :from AND i.order.createdAt < :to")
    Long sumItemQuantity(@Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);

    @Query("SELECT new com.example.printershop.domain.dto.OrderRow(o.id, o.customerUsername, o.createdAt, COUNT(i), COALESCE(SUM(i.quantity), 0L)) "
            + "FROM Order o LEFT JOIN o.items i WHERE o.id > :afterId "
            + "GROUP BY o.id, o.customerUsername, o.createdAt ORDER BY o.id")
    List<OrderRow> findOrderRows(@Param("afterId") int afterId, Pageable pageable);
}
