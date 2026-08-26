package com.policypulse.api;

import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PolicyOptimisticLockingIntegrationTest {
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16");

    @Test
    void postgresContainerStarts() {
        assertTrue(postgres.isRunning());
    }
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentUpdates_whenSecondUpdateUsesStaleVersion_throwsOptimisticLockException() {

        // 1. Create one policy first
        EntityManager setupEm = entityManagerFactory.createEntityManager();
        setupEm.getTransaction().begin();

        Policy policy = new Policy();
        policy.setPolicyNumber("POL-LOCK-001");
        policy.setHolderName("Test Holder");
        policy.setStatus("ACTIVE");
        policy.setPremium(new BigDecimal("500.00"));

        setupEm.persist(policy);
        setupEm.getTransaction().commit();

        Long policyId = policy.getId();
        setupEm.close();

        // 2. Simulate two independent requests
        EntityManager em1 = entityManagerFactory.createEntityManager();
        EntityManager em2 = entityManagerFactory.createEntityManager();

        em1.getTransaction().begin();
        em2.getTransaction().begin();

        Policy policyFromRequestA = em1.find(Policy.class, policyId);
        Policy policyFromRequestB = em2.find(Policy.class, policyId);

        // Both currently hold the same version

        // 3. Request A updates first
        policyFromRequestA.setPremium(new BigDecimal("600.00"));
        em1.getTransaction().commit();

        // Database version has now increased

        // 4. Request B tries to update its stale copy
        policyFromRequestB.setPremium(new BigDecimal("700.00"));

        assertThrows(
                OptimisticLockException.class,
                em2::flush
        );

        em2.getTransaction().rollback();

        em1.close();
        em2.close();
    }
}