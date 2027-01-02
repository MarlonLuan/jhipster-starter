package com.mycompany.myapp.service.mapper;

import static com.mycompany.myapp.domain.JobHistoryAsserts.*;
import static com.mycompany.myapp.domain.JobHistoryTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JobHistoryMapperTest {

    private JobHistoryMapper jobHistoryMapper;

    @BeforeEach
    void setUp() {
        jobHistoryMapper = new JobHistoryMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getJobHistorySample1();
        var actual = jobHistoryMapper.toEntity(jobHistoryMapper.toDto(expected));
        assertJobHistoryAllPropertiesEquals(expected, actual);
    }

    @Test
    void shouldConvertAnUuidToText() {
        var uuid = UUID.randomUUID();

        assertThat(jobHistoryMapper.map(uuid)).isEqualTo(uuid.toString());
        assertThat(jobHistoryMapper.map((UUID) null)).isNull();
    }
}
