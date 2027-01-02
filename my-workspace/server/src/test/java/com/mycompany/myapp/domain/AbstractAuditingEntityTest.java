package com.mycompany.myapp.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.Serial;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the {@link AbstractAuditingEntity} class.
 */
class AbstractAuditingEntityTest {

    private final AbstractAuditingEntity<Long> entity = new AuditedEntity();

    @Test
    void isDatedWhenItIsCreated() {
        assertThat(entity.getCreatedDate()).isBeforeOrEqualTo(Instant.now());
        assertThat(entity.getLastModifiedDate()).isBeforeOrEqualTo(Instant.now());
    }

    @Test
    void holdsWhoChangedItAndWhen() {
        entity.setCreatedBy("creator");
        entity.setCreatedDate(Instant.EPOCH);
        entity.setLastModifiedBy("editor");
        entity.setLastModifiedDate(Instant.EPOCH.plusSeconds(1));

        assertThat(entity.getCreatedBy()).isEqualTo("creator");
        assertThat(entity.getCreatedDate()).isEqualTo(Instant.EPOCH);
        assertThat(entity.getLastModifiedBy()).isEqualTo("editor");
        assertThat(entity.getLastModifiedDate()).isEqualTo(Instant.EPOCH.plusSeconds(1));
    }

    private static class AuditedEntity extends AbstractAuditingEntity<Long> {

        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        public Long getId() {
            return 1L;
        }
    }
}
