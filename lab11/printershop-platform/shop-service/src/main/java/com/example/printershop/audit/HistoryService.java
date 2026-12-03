package com.example.printershop.audit;

import com.example.printershop.domain.model.Order;
import com.example.printershop.domain.model.OrderItem;
import com.example.printershop.domain.model.Product;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceUnitUtil;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HistoryService {

    private static final Map<String, Class<?>> TYPES = Map.of(
            "products", Product.class,
            "orders", Order.class,
            "order-items", OrderItem.class);

    @PersistenceContext
    private EntityManager entityManager;

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public List<RevisionView> history(String entity, Integer id) {
        Class<?> type = TYPES.get(entity);
        if (type == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown entity: " + entity);
        }
        AuditReader reader = AuditReaderFactory.get(entityManager);
        List<Object[]> rows = (List<Object[]>) reader.createQuery()
                .forRevisionsOfEntity(type, false, true)
                .add(AuditEntity.id().eq(id))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();

        PersistenceUnitUtil util = entityManager.getEntityManagerFactory().getPersistenceUnitUtil();
        List<RevisionView> result = new ArrayList<>();
        for (Object[] row : rows) {
            AuditRevision revision = (AuditRevision) row[1];
            RevisionType revisionType = (RevisionType) row[2];
            result.add(new RevisionView(revision.getId(), Instant.ofEpochMilli(revision.getTimestamp()),
                    revision.getAuthor(), revisionType.name(), snapshot(row[0], util)));
        }
        return result;
    }

    private Map<String, Object> snapshot(Object entity, PersistenceUnitUtil util) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Class<?> c = entity.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || Collection.class.isAssignableFrom(field.getType())) {
                    continue;
                }
                field.setAccessible(true);
                try {
                    Object value = field.get(entity);
                    if (field.getType().isAnnotationPresent(Entity.class)) {
                        values.put(field.getName() + "Id", value == null ? null : util.getIdentifier(value));
                    } else {
                        values.put(field.getName(), value);
                    }
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return values;
    }
}
