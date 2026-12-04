package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.common.event.DomainEvent;
import com.aircargo.common.event.EventStore;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DomainEventJpaAdapterTest {

    @Autowired
    private EventStore eventStore;

    @Autowired
    private EntityManager entityManager;

    @Test
    void append_load_currentVersion_exists_roundTrip() {
        String aggregateType = "AppUser";
        String aggregateId = UUID.randomUUID().toString();

        assertFalse(eventStore.exists(aggregateType, aggregateId));
        assertEquals(0, eventStore.currentVersion(aggregateType, aggregateId));
        assertTrue(eventStore.load(aggregateType, aggregateId).isEmpty());

        UUID id1 = UUID.randomUUID();
        DomainEvent e1 = new DomainEvent(id1, aggregateType, aggregateId, "AppUserCreated",
                "{\"email\":\"a@x.com\"}", 0, null, null, OffsetDateTime.now());
        // version < 1 is normalized to 1 in the record compact ctor
        eventStore.append(e1);

        assertTrue(eventStore.exists(aggregateType, aggregateId));
        assertEquals(1, eventStore.currentVersion(aggregateType, aggregateId));
        List<DomainEvent> loaded = eventStore.load(aggregateType, aggregateId);
        assertEquals(1, loaded.size());
        assertEquals("AppUserCreated", loaded.get(0).eventType());
        assertEquals(1, loaded.get(0).version());
        assertEquals(id1, loaded.get(0).id());

        // second event increments version
        UUID id2 = UUID.randomUUID();
        DomainEvent e2 = new DomainEvent(id2, aggregateType, aggregateId, "AppUserUpdated",
                "{\"email\":\"b@x.com\"}", 2, null, null, OffsetDateTime.now());
        eventStore.append(e2);

        assertEquals(2, eventStore.currentVersion(aggregateType, aggregateId));
        List<DomainEvent> all = eventStore.load(aggregateType, aggregateId);
        assertEquals(2, all.size());
        assertEquals("AppUserCreated", all.get(0).eventType());
        assertEquals("AppUserUpdated", all.get(1).eventType());

        // loadAfter(version=1) returns only events after version 1
        List<DomainEvent> after = eventStore.loadAfter(aggregateType, aggregateId, 1);
        assertEquals(1, after.size());
        assertEquals("AppUserUpdated", after.get(0).eventType());
    }

    @Test
    void load_unknownAggregate_returnsEmpty() {
        List<DomainEvent> loaded = eventStore.load("AppUser", UUID.randomUUID().toString());
        assertTrue(loaded.isEmpty());
        assertEquals(0, eventStore.currentVersion("AppUser", UUID.randomUUID().toString()));
        assertFalse(eventStore.exists("AppUser", UUID.randomUUID().toString()));
    }
}