package com.mycompany.myapp.service.mapper;

import static com.mycompany.myapp.domain.EmployeeAsserts.*;
import static com.mycompany.myapp.domain.EmployeeTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EmployeeMapperTest {

    private EmployeeMapper employeeMapper;

    @BeforeEach
    void setUp() {
        employeeMapper = new EmployeeMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getEmployeeSample1();
        var actual = employeeMapper.toEntity(employeeMapper.toDto(expected));
        assertEmployeeAllPropertiesEquals(expected, actual);
    }

    @Test
    void shouldConvertAnUuidToText() {
        var uuid = UUID.randomUUID();

        assertThat(employeeMapper.map(uuid)).isEqualTo(uuid.toString());
        assertThat(employeeMapper.map((UUID) null)).isNull();
    }
}
