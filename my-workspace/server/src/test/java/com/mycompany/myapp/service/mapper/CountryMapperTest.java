package com.mycompany.myapp.service.mapper;

import static com.mycompany.myapp.domain.CountryAsserts.*;
import static com.mycompany.myapp.domain.CountryTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CountryMapperTest {

    private CountryMapper countryMapper;

    @BeforeEach
    void setUp() {
        countryMapper = new CountryMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getCountrySample1();
        var actual = countryMapper.toEntity(countryMapper.toDto(expected));
        assertCountryAllPropertiesEquals(expected, actual);
    }

    @Test
    void shouldConvertAnUuidToText() {
        var uuid = UUID.randomUUID();

        assertThat(countryMapper.map(uuid)).isEqualTo(uuid.toString());
        assertThat(countryMapper.map((UUID) null)).isNull();
    }
}
