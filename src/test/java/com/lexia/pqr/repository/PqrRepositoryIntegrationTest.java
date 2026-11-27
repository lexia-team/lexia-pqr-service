package com.lexia.pqr.repository;

import com.lexia.pqr.model.Pqr;
import com.lexia.pqr.model.PqrStatus;
import com.lexia.pqr.model.PqrType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test against a REAL MySQL database (separate test schema).
 * Runs the Flyway migrations V1 and V2 plus Hibernate validation (ddl-auto=validate),
 * then exercises the repository. Override the connection with TEST_DB_URL,
 * TEST_DB_USERNAME and TEST_DB_PASSWORD.
 */
@SpringBootTest
class PqrRepositoryIntegrationTest {

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> env("TEST_DB_URL",
                "jdbc:mysql://localhost:3306/lexia_pqr_test_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true"));
        registry.add("spring.datasource.username", () -> env("TEST_DB_USERNAME", "root"));
        registry.add("spring.datasource.password", () -> env("TEST_DB_PASSWORD", "CrIstian3434."));
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    @Autowired
    private PqrRepository pqrRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Pqr newPqr(String citizenId) {
        return Pqr.builder()
                .radicado("PQR-IT-" + UUID.randomUUID().toString().substring(0, 8))
                .citizenId(citizenId)
                .type(PqrType.PETITION)
                .title("Integration test PQR")
                .description("Integration test description")
                .status(PqrStatus.SUBMITTED)
                .build();
    }

    @Test
    @DisplayName("Flyway applied V1 and V2 successfully")
    void flywayAppliedBothMigrations() {
        Integer applied = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version IN ('1','2') AND success = 1", Integer.class);
        assertThat(applied).isEqualTo(2);
    }

    @Test
    @DisplayName("Should persist a PQR with audit timestamps")
    void shouldSave() {
        Pqr saved = pqrRepository.save(newPqr(UUID.randomUUID().toString()));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should persist the response columns added by V2")
    void shouldPersistResponse() {
        Pqr pqr = newPqr(UUID.randomUUID().toString());
        pqr.setResponse("Official response");
        pqr.setRespondedAt(LocalDateTime.now());
        Pqr saved = pqrRepository.save(pqr);

        Pqr reloaded = pqrRepository.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getResponse()).isEqualTo("Official response");
        assertThat(reloaded.getRespondedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should find by filing number and check existence")
    void shouldFindByRadicado() {
        Pqr saved = pqrRepository.save(newPqr(UUID.randomUUID().toString()));

        assertThat(pqrRepository.findByRadicado(saved.getRadicado())).isPresent();
        assertThat(pqrRepository.existsByRadicado(saved.getRadicado())).isTrue();
        assertThat(pqrRepository.existsByRadicado("PQR-DOES-NOT-EXIST")).isFalse();
    }

    @Test
    @DisplayName("Should list only the PQRs of the given citizen")
    void shouldFindByCitizen() {
        String citizenId = UUID.randomUUID().toString();
        pqrRepository.save(newPqr(citizenId));
        pqrRepository.save(newPqr(citizenId));
        pqrRepository.save(newPqr(UUID.randomUUID().toString()));

        List<Pqr> result = pqrRepository.findByCitizenId(citizenId);

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(p -> p.getCitizenId().equals(citizenId));
    }
}
