package com.mycompany.myapp.web.rest.errors;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class BadRequestAlertExceptionTest {

    @Test
    void tellsTheEntityAndTheErrorInItsProblem() {
        var exception = new BadRequestAlertException("test title", "testEntity", "testkey");

        assertThat(exception.getEntityName()).isEqualTo("testEntity");
        assertThat(exception.getErrorKey()).isEqualTo("testkey");
        assertThat(exception.getProblemDetailWithCause().getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(exception.getProblemDetailWithCause().getTitle()).isEqualTo("test title");
        assertThat(exception.getProblemDetailWithCause().getProperties())
            .containsEntry("message", "error.testkey")
            .containsEntry("params", "testEntity");
    }
}
