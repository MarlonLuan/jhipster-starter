package com.mycompany.myapp.service.mapper;

import static com.mycompany.myapp.domain.DepartmentAsserts.*;
import static com.mycompany.myapp.domain.DepartmentTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DepartmentMapperTest {

    private DepartmentMapper departmentMapper;

    @BeforeEach
    void setUp() {
        departmentMapper = new DepartmentMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getDepartmentSample1();
        var actual = departmentMapper.toEntity(departmentMapper.toDto(expected));
        assertDepartmentAllPropertiesEquals(expected, actual);
    }

    @Test
    void shouldConvertAnUuidToText() {
        var uuid = UUID.randomUUID();

        assertThat(departmentMapper.map(uuid)).isEqualTo(uuid.toString());
        assertThat(departmentMapper.map((UUID) null)).isNull();
    }
}
