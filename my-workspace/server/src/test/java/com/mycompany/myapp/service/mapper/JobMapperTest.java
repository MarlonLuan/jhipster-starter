package com.mycompany.myapp.service.mapper;

import static com.mycompany.myapp.domain.JobAsserts.*;
import static com.mycompany.myapp.domain.JobTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JobMapperTest {

    private JobMapper jobMapper;

    @BeforeEach
    void setUp() {
        jobMapper = new JobMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getJobSample1();
        var actual = jobMapper.toEntity(jobMapper.toDto(expected));
        assertJobAllPropertiesEquals(expected, actual);
    }

    @Test
    void shouldConvertAnUuidToText() {
        var uuid = UUID.randomUUID();

        assertThat(jobMapper.map(uuid)).isEqualTo(uuid.toString());
        assertThat(jobMapper.map((UUID) null)).isNull();
    }
}
