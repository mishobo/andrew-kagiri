package com.school;

import com.school.config.TenantContext;
import com.school.domain.core.SchoolClass;
import com.school.repository.core.SchoolClassRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Proves the Hibernate tenant filter scopes every repository query to the
 * school bound in TenantContext. Each assertion runs in its own transaction
 * (and therefore its own Hibernate session) because the filter parameter is
 * resolved at session start.
 */
@SpringBootTest
@ActiveProfiles("test")
class TenantIsolationTest extends TestDataSupport {

    @Autowired
    private SchoolClassRepository schoolClassRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private Long schoolAId;
    private Long schoolBId;

    @BeforeEach
    void setUp() {
        wipeTenantData();
        schoolAId = school("200", "School A").getId();
        schoolBId = school("300", "School B").getId();

        inTenant(schoolAId, () -> saveClass("GRADE 1"));
        inTenant(schoolAId, () -> saveClass("GRADE 2"));
        inTenant(schoolBId, () -> saveClass("GRADE 1"));
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void queriesOnlyReturnCurrentTenantsRows() {
        List<SchoolClass> schoolAClasses = inTenant(schoolAId, () -> schoolClassRepository.findAll());
        assertThat(schoolAClasses).hasSize(2)
                .allMatch(c -> c.getSchoolId().equals(schoolAId));

        List<SchoolClass> schoolBClasses = inTenant(schoolBId, () -> schoolClassRepository.findAll());
        assertThat(schoolBClasses).hasSize(1)
                .allMatch(c -> c.getSchoolId().equals(schoolBId));
    }

    @Test
    void findByIdCannotCrossTenants() {
        Long schoolAClassId = inTenant(schoolAId, () -> schoolClassRepository.findAll()).get(0).getId();
        assertThat(inTenant(schoolBId, () -> schoolClassRepository.findById(schoolAClassId))).isEmpty();
        assertThat(inTenant(schoolAId, () -> schoolClassRepository.findById(schoolAClassId))).isPresent();
    }

    @Test
    void touchingTenantDataWithoutTenantFailsClosed() {
        assertThatThrownBy(() -> transactionTemplate.execute(status -> schoolClassRepository.findAll()))
                .hasRootCauseInstanceOf(IllegalStateException.class);
    }

    private SchoolClass saveClass(String name) {
        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setName(name);
        return schoolClassRepository.save(schoolClass);
    }

    private <T> T inTenant(Long schoolId, java.util.function.Supplier<T> action) {
        TenantContext.set(schoolId);
        try {
            return transactionTemplate.execute(status -> action.get());
        } finally {
            TenantContext.clear();
        }
    }
}
