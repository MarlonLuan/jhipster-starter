package com.mycompany.myapp.web.rest;

import static com.mycompany.myapp.domain.CountryAsserts.*;
import static com.mycompany.myapp.domain.RegionTestSamples.*;
import static com.mycompany.myapp.test.util.TestUtil.convertObjectToPartialUpdateBody;
import static com.mycompany.myapp.test.util.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.mycompany.myapp.IntegrationTest;
import com.mycompany.myapp.domain.Country;
import com.mycompany.myapp.repository.CountryRepository;
import com.mycompany.myapp.repository.RegionRepository;
import com.mycompany.myapp.service.dto.CountryDTO;
import com.mycompany.myapp.service.mapper.CountryMapper;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Integration tests for the {@link CountryResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser(authorities = { "ROLE_USER" })
class CountryResourceIT {

    private static final String DEFAULT_COUNTRY_NAME = "pish lender whoever";
    private static final String UPDATED_COUNTRY_NAME = "fall";

    private static final String ENTITY_API_URL = "/api/countries";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    @Autowired
    private ObjectMapper om;

    @Autowired
    private CountryRepository countryRepository;

    @Autowired
    private CountryMapper countryMapper;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restCountryMockMvc;

    private Country country;

    private Country insertedCountry;

    @Autowired
    private RegionRepository regionRepository;

    /**
     * Create an entity for this test.
     * <p>
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Country createEntity() {
        return new Country().countryName(DEFAULT_COUNTRY_NAME);
    }

    /**
     * Create an updated entity for this test.
     * <p>
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Country createUpdatedEntity() {
        return new Country().countryName(UPDATED_COUNTRY_NAME);
    }

    @BeforeEach
    void initTest() {
        country = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedCountry != null) {
            countryRepository.delete(insertedCountry);
            insertedCountry = null;
        }
    }

    @Test
    @Transactional
    void createCountry() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Country
        CountryDTO countryDTO = countryMapper.toDto(country);
        var returnedCountryDTO = om.readValue(
            restCountryMockMvc
                .perform(
                    post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(countryDTO))
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            CountryDTO.class
        );

        // Validate the Country in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedCountry = countryMapper.toEntity(returnedCountryDTO);
        assertCountryUpdatableFieldsEquals(returnedCountry, getPersistedCountry(returnedCountry));

        insertedCountry = returnedCountry;
    }

    @Test
    @Transactional
    void createCountryWithExistingId() throws Exception {
        // Create the Country with an existing ID
        insertedCountry = countryRepository.saveAndFlush(country);
        CountryDTO countryDTO = countryMapper.toDto(country);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restCountryMockMvc
            .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(countryDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Country in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void patchCountryWithUpperCaseId() throws Exception {
        // Initialize the database
        insertedCountry = countryRepository.saveAndFlush(country);

        // A UUID is the same whatever the case of its letters
        var patchJson = om.createObjectNode();
        patchJson.put("id", insertedCountry.getId().toString().toUpperCase());

        restCountryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, insertedCountry.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(patchJson))
            )
            .andExpect(status().isOk());
    }

    @Test
    @Transactional
    void checkCountryNameMaxLength() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field one character over its max length
        country.setCountryName("a".repeat(256));

        // Create the Country, which the validation of the field refuses.
        CountryDTO countryDTO = countryMapper.toDto(country);

        restCountryMockMvc
            .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(countryDTO)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("error.validation"));

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllCountries() throws Exception {
        // Initialize the database
        insertedCountry = countryRepository.saveAndFlush(country);

        // Get all the countryList
        restCountryMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(country.getId().toString())))
            .andExpect(jsonPath("$.[*].countryName").value(hasItem(DEFAULT_COUNTRY_NAME)));
    }

    @Test
    @Transactional
    void getAllCountriesWhereLocationAsCountryIsNull() throws Exception {
        // Initialize the database
        insertedCountry = countryRepository.saveAndFlush(country);
        // Another one, taken by an entity of the owner side
        var takenCountry = countryRepository.saveAndFlush(createUpdatedEntity());
        var owner = LocationResourceIT.createEntity();
        owner.setCountry(takenCountry);
        em.persist(owner);
        em.flush();
        em.clear();

        // Get all the countryList free for the relationship
        restCountryMockMvc
            .perform(get(ENTITY_API_URL + "?filter=locationascountry-is-null"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.[*].id").value(hasItem(country.getId().toString())))
            .andExpect(jsonPath("$.[*].id").value(not(hasItem(takenCountry.getId().toString()))));
    }

    @Test
    @Transactional
    void getAllCountriesSortedByWhatIsNotAProperty() throws Exception {
        restCountryMockMvc
            .perform(get(ENTITY_API_URL + "?sort=doesNotExist,asc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("error.notsortable"));
    }

    @Test
    @Transactional
    void getAllCountriesSortedByWhatIsNotAPropertyOfARelationship() throws Exception {
        restCountryMockMvc
            .perform(get(ENTITY_API_URL + "?sort=region.doesNotExist,asc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("error.notsortable"));
    }

    @Test
    @Transactional
    void getCountry() throws Exception {
        // Initialize the database
        insertedCountry = countryRepository.saveAndFlush(country);

        // Get the country
        restCountryMockMvc
            .perform(get(ENTITY_API_URL_ID, country.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(country.getId().toString()))
            .andExpect(jsonPath("$.countryName").value(DEFAULT_COUNTRY_NAME));
    }

    @Test
    @Transactional
    void getNonExistingCountry() throws Exception {
        // Get the country
        restCountryMockMvc.perform(get(ENTITY_API_URL_ID, UUID.randomUUID().toString())).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingCountry() throws Exception {
        // Initialize the database
        insertedCountry = countryRepository.saveAndFlush(country);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the country
        Country updatedCountry = countryRepository.findById(country.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedCountry are not directly saved in db
        em.detach(updatedCountry);
        updatedCountry.countryName(UPDATED_COUNTRY_NAME);
        CountryDTO countryDTO = countryMapper.toDto(updatedCountry);

        restCountryMockMvc
            .perform(
                put(ENTITY_API_URL_ID, countryDTO.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(countryDTO))
            )
            .andExpect(status().isOk());

        // Validate the Country in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedCountryToMatchAllProperties(updatedCountry);
    }

    @Test
    @Transactional
    void putNonExistingCountry() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        country.setId(UUID.randomUUID());

        // Create the Country
        CountryDTO countryDTO = countryMapper.toDto(country);

        // An entity that does not exist is not found
        restCountryMockMvc
            .perform(
                put(ENTITY_API_URL_ID, countryDTO.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(countryDTO))
            )
            .andExpect(status().isNotFound());

        // Validate the Country in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchCountry() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        country.setId(UUID.randomUUID());

        // Create the Country
        CountryDTO countryDTO = countryMapper.toDto(country);

        // If URL ID doesn't match entity ID, it will throw BadRequestAlertException
        restCountryMockMvc
            .perform(
                put(ENTITY_API_URL_ID, UUID.randomUUID())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(countryDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Country in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamCountry() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        country.setId(UUID.randomUUID());

        // Create the Country
        CountryDTO countryDTO = countryMapper.toDto(country);

        // If URL ID doesn't match entity ID, it will throw BadRequestAlertException
        restCountryMockMvc
            .perform(put(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(countryDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Country in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void shouldNotUpdateRelatedEntitiesThroughCountry() throws Exception {
        // Persist the related entities and a country related to them
        var relatedRegion = RegionResourceIT.createUpdatedEntity();
        em.persist(relatedRegion);
        var relatedRegionValue = relatedRegion.getRegionName();
        country.setRegion(relatedRegion);
        em.flush();
        insertedCountry = countryRepository.saveAndFlush(country);

        // Each nested related object carries another value, which must stay in the request
        var relatedRegionJson = om.createObjectNode();
        relatedRegionJson.set("id", om.valueToTree(relatedRegion.getId()));
        relatedRegionJson.set("regionName", om.valueToTree(getRegionSample2().getRegionName()));

        ObjectNode updateJson = om.valueToTree(countryMapper.toDto(insertedCountry));
        updateJson.set("region", relatedRegionJson);
        restCountryMockMvc
            .perform(
                put(ENTITY_API_URL_ID, insertedCountry.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(updateJson))
            )
            .andExpect(status().isOk());

        var patchJson = om.createObjectNode();
        patchJson.set("id", om.valueToTree(insertedCountry.getId()));
        patchJson.set("region", relatedRegionJson);
        restCountryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, insertedCountry.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(patchJson))
            )
            .andExpect(status().isOk());

        em.flush();
        em.clear();
        assertThat(regionRepository.findById(relatedRegion.getId()).orElseThrow().getRegionName()).isEqualTo(relatedRegionValue);
    }

    @Test
    @Transactional
    void partialUpdateCountryWithPatch() throws Exception {
        // Initialize the database
        insertedCountry = countryRepository.saveAndFlush(country);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the country using partial update
        Country partialUpdatedCountry = new Country();
        partialUpdatedCountry.setId(country.getId());

        restCountryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedCountry.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(convertObjectToPartialUpdateBody(om, partialUpdatedCountry))
            )
            .andExpect(status().isOk());

        // Validate the Country in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertCountryUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedCountry, country), getPersistedCountry(country));
    }

    @Test
    @Transactional
    void fullUpdateCountryWithPatch() throws Exception {
        // Initialize the database
        insertedCountry = countryRepository.saveAndFlush(country);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the country using partial update
        Country partialUpdatedCountry = new Country();
        partialUpdatedCountry.setId(country.getId());

        partialUpdatedCountry.countryName(UPDATED_COUNTRY_NAME);

        restCountryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedCountry.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(convertObjectToPartialUpdateBody(om, partialUpdatedCountry))
            )
            .andExpect(status().isOk());

        // Validate the Country in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertCountryUpdatableFieldsEquals(partialUpdatedCountry, getPersistedCountry(partialUpdatedCountry));
    }

    @Test
    @Transactional
    void patchNonExistingCountry() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        country.setId(UUID.randomUUID());

        // Create the Country
        CountryDTO countryDTO = countryMapper.toDto(country);

        // An entity that does not exist is not found
        restCountryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, countryDTO.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(countryDTO))
            )
            .andExpect(status().isNotFound());

        // Validate the Country in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchCountry() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        country.setId(UUID.randomUUID());

        // Create the Country
        CountryDTO countryDTO = countryMapper.toDto(country);

        // If URL ID doesn't match entity ID, it will throw BadRequestAlertException
        restCountryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, UUID.randomUUID())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(countryDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Country in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamCountry() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        country.setId(UUID.randomUUID());

        // Create the Country
        CountryDTO countryDTO = countryMapper.toDto(country);

        // If URL ID doesn't match entity ID, it will throw BadRequestAlertException
        restCountryMockMvc
            .perform(
                patch(ENTITY_API_URL).with(csrf()).contentType("application/merge-patch+json").content(om.writeValueAsBytes(countryDTO))
            )
            .andExpect(status().isMethodNotAllowed());

        // Validate the Country in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithoutIdInTheBodyCountry() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ObjectNode countryDTOJson = om.valueToTree(countryMapper.toDto(country));
        countryDTOJson.remove("id");

        // The id of the body is required, although the url has it
        restCountryMockMvc
            .perform(
                put(ENTITY_API_URL_ID, UUID.randomUUID())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(countryDTOJson))
            )
            .andExpect(jsonPath("$.message").value("error.idnull"))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        quoteCharacter = '`',
        value = { "{}|error.idnull", "{ \"id\": null }|error.idnull", "{ \"id\": 1 }|error.idinvalid" }
    )
    @Transactional
    void patchWithoutAValidIdInTheBodyCountry(String content, String message) throws Exception {
        restCountryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, UUID.randomUUID())
                    .with(csrf())
                    .contentType(MediaType.valueOf("application/merge-patch+json"))
                    .content(content)
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    @Transactional
    void patchWithAValueOfAnotherTypeCountry() throws Exception {
        // Initialize the database
        insertedCountry = countryRepository.saveAndFlush(country);

        // A field does not read its value from a JSON object
        ObjectNode countryDTOPatch = om.valueToTree(countryMapper.toDto(country));
        countryDTOPatch.putObject("countryName");

        restCountryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, country.getId())
                    .with(csrf())
                    .contentType(MediaType.valueOf("application/merge-patch+json"))
                    .content(om.writeValueAsBytes(countryDTOPatch))
            )
            .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void patchWithATooLongValueCountry() throws Exception {
        // Initialize the database
        insertedCountry = countryRepository.saveAndFlush(country);

        ObjectNode countryDTOPatch = om.valueToTree(countryMapper.toDto(country));
        countryDTOPatch.put("countryName", "a".repeat(255 + 1));

        restCountryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, country.getId())
                    .with(csrf())
                    .contentType(MediaType.valueOf("application/merge-patch+json"))
                    .content(om.writeValueAsBytes(countryDTOPatch))
            )
            .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void deleteCountry() throws Exception {
        // Initialize the database
        insertedCountry = countryRepository.saveAndFlush(country);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the country
        restCountryMockMvc
            .perform(delete(ENTITY_API_URL_ID, country.getId().toString()).with(csrf()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return countryRepository.count();
    }

    protected void assertIncrementedRepositoryCount(long countBefore) {
        assertThat(countBefore + 1).isEqualTo(getRepositoryCount());
    }

    protected void assertDecrementedRepositoryCount(long countBefore) {
        assertThat(countBefore - 1).isEqualTo(getRepositoryCount());
    }

    protected void assertSameRepositoryCount(long countBefore) {
        assertThat(countBefore).isEqualTo(getRepositoryCount());
    }

    protected Country getPersistedCountry(Country country) {
        return countryRepository.findById(country.getId()).orElseThrow();
    }

    protected void assertPersistedCountryToMatchAllProperties(Country expectedCountry) {
        assertCountryAllPropertiesEquals(expectedCountry, getPersistedCountry(expectedCountry));
    }
}
