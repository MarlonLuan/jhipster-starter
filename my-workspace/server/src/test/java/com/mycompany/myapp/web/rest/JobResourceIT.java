package com.mycompany.myapp.web.rest;

import static com.mycompany.myapp.domain.EmployeeTestSamples.*;
import static com.mycompany.myapp.domain.JobAsserts.*;
import static com.mycompany.myapp.domain.TaskTestSamples.*;
import static com.mycompany.myapp.test.util.TestUtil.convertObjectToPartialUpdateBody;
import static com.mycompany.myapp.test.util.TestUtil.createUpdateProxyForBean;
import static com.mycompany.myapp.test.util.TestUtil.sameNumber;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.mycompany.myapp.IntegrationTest;
import com.mycompany.myapp.domain.Job;
import com.mycompany.myapp.repository.EmployeeRepository;
import com.mycompany.myapp.repository.JobRepository;
import com.mycompany.myapp.repository.TaskRepository;
import com.mycompany.myapp.service.dto.JobDTO;
import com.mycompany.myapp.service.mapper.JobMapper;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Integration tests for the {@link JobResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser(authorities = { "ROLE_USER" })
class JobResourceIT {

    private static final String DEFAULT_JOB_TITLE = "Principal Division Strategist";
    private static final String UPDATED_JOB_TITLE = "Senior Optimization Assistant";

    private static final Long DEFAULT_MIN_SALARY = 14685L;
    private static final Long UPDATED_MIN_SALARY = 30543L;

    private static final Long DEFAULT_MAX_SALARY = 22638L;
    private static final Long UPDATED_MAX_SALARY = 29420L;

    private static final String ENTITY_API_URL = "/api/jobs";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    @Autowired
    private ObjectMapper om;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private JobMapper jobMapper;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restJobMockMvc;

    private Job job;

    private Job insertedJob;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    /**
     * Create an entity for this test.
     * <p>
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Job createEntity() {
        return new Job().jobTitle(DEFAULT_JOB_TITLE).minSalary(DEFAULT_MIN_SALARY).maxSalary(DEFAULT_MAX_SALARY);
    }

    /**
     * Create an updated entity for this test.
     * <p>
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Job createUpdatedEntity() {
        return new Job().jobTitle(UPDATED_JOB_TITLE).minSalary(UPDATED_MIN_SALARY).maxSalary(UPDATED_MAX_SALARY);
    }

    @BeforeEach
    void initTest() {
        job = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedJob != null) {
            jobRepository.delete(insertedJob);
            insertedJob = null;
        }
    }

    @Test
    @Transactional
    void createJob() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Job
        JobDTO jobDTO = jobMapper.toDto(job);
        var returnedJobDTO = om.readValue(
            restJobMockMvc
                .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(jobDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            JobDTO.class
        );

        // Validate the Job in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedJob = jobMapper.toEntity(returnedJobDTO);
        assertJobUpdatableFieldsEquals(returnedJob, getPersistedJob(returnedJob));

        insertedJob = returnedJob;
    }

    @Test
    @Transactional
    void createJobWithExistingId() throws Exception {
        // Create the Job with an existing ID
        insertedJob = jobRepository.saveAndFlush(job);
        JobDTO jobDTO = jobMapper.toDto(job);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restJobMockMvc
            .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(jobDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Job in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void patchJobWithUpperCaseId() throws Exception {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);

        // A UUID is the same whatever the case of its letters
        var patchJson = om.createObjectNode();
        patchJson.put("id", insertedJob.getId().toString().toUpperCase());

        restJobMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, insertedJob.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(patchJson))
            )
            .andExpect(status().isOk());
    }

    @Test
    @Transactional
    void checkJobTitleMaxLength() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field one character over its max length
        job.setJobTitle("a".repeat(256));

        // Create the Job, which the validation of the field refuses.
        JobDTO jobDTO = jobMapper.toDto(job);

        restJobMockMvc
            .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(jobDTO)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("error.validation"));

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllJobs() throws Exception {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);

        // Get all the jobList
        restJobMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(job.getId().toString())))
            .andExpect(jsonPath("$.[*].jobTitle").value(hasItem(DEFAULT_JOB_TITLE)))
            .andExpect(jsonPath("$.[*].minSalary").value(hasItem(sameNumber(BigDecimal.valueOf(DEFAULT_MIN_SALARY)))))
            .andExpect(jsonPath("$.[*].maxSalary").value(hasItem(sameNumber(BigDecimal.valueOf(DEFAULT_MAX_SALARY)))));
    }

    @Test
    @Transactional
    void getAllJobsWhereJobHistoryAsJobIsNull() throws Exception {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);
        // Another one, taken by an entity of the owner side
        var takenJob = jobRepository.saveAndFlush(createUpdatedEntity());
        var owner = JobHistoryResourceIT.createEntity();
        owner.setJob(takenJob);
        em.persist(owner);
        em.flush();
        em.clear();

        // Get all the jobList free for the relationship
        restJobMockMvc
            .perform(get(ENTITY_API_URL + "?filter=jobhistoryasjob-is-null"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.[*].id").value(hasItem(job.getId().toString())))
            .andExpect(jsonPath("$.[*].id").value(not(hasItem(takenJob.getId().toString()))));
    }

    @Test
    @Transactional
    void getAllJobsSortedByWhatIsNotAProperty() throws Exception {
        restJobMockMvc
            .perform(get(ENTITY_API_URL + "?sort=doesNotExist,asc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("error.notsortable"));
    }

    @Test
    @Transactional
    void getAllJobsSortedByWhatIsNotAPropertyOfARelationship() throws Exception {
        restJobMockMvc
            .perform(get(ENTITY_API_URL + "?sort=employee.doesNotExist,asc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("error.notsortable"));
    }

    @Test
    @Transactional
    void findAllJobsWithTheirRelationships() {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);
        em.clear();

        assertThat(jobRepository.findAllWithEagerRelationships()).contains(insertedJob);
        assertThat(jobRepository.findAllWithEagerRelationships(PageRequest.of(0, Integer.MAX_VALUE))).contains(insertedJob);
    }

    @Test
    @Transactional
    void fetchBagRelationshipsKeepsTheOrder() {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);
        var otherJob = createUpdatedEntity();
        jobRepository.saveAndFlush(otherJob);
        em.clear();

        assertThat(jobRepository.fetchBagRelationships(List.of(insertedJob, otherJob))).containsExactly(insertedJob, otherJob);
        assertThat(jobRepository.fetchBagRelationships(List.of(otherJob, insertedJob))).containsExactly(otherJob, insertedJob);
    }

    @Test
    @Transactional
    void getAllJobsWithoutEagerRelationships() throws Exception {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);

        // Get all the jobList without loading the relationships
        restJobMockMvc
            .perform(get(ENTITY_API_URL + "?eagerload=false&sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.[*].id").value(hasItem(job.getId().toString())));
    }

    @Test
    @Transactional
    void getJob() throws Exception {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);

        // Get the job
        restJobMockMvc
            .perform(get(ENTITY_API_URL_ID, job.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(job.getId().toString()))
            .andExpect(jsonPath("$.jobTitle").value(DEFAULT_JOB_TITLE))
            .andExpect(jsonPath("$.minSalary").value(sameNumber(BigDecimal.valueOf(DEFAULT_MIN_SALARY))))
            .andExpect(jsonPath("$.maxSalary").value(sameNumber(BigDecimal.valueOf(DEFAULT_MAX_SALARY))));
    }

    @Test
    @Transactional
    void getNonExistingJob() throws Exception {
        // Get the job
        restJobMockMvc.perform(get(ENTITY_API_URL_ID, UUID.randomUUID().toString())).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingJob() throws Exception {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the job
        Job updatedJob = jobRepository.findById(job.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedJob are not directly saved in db
        em.detach(updatedJob);
        updatedJob.jobTitle(UPDATED_JOB_TITLE).minSalary(UPDATED_MIN_SALARY).maxSalary(UPDATED_MAX_SALARY);
        JobDTO jobDTO = jobMapper.toDto(updatedJob);

        restJobMockMvc
            .perform(
                put(ENTITY_API_URL_ID, jobDTO.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(jobDTO))
            )
            .andExpect(status().isOk());

        // Validate the Job in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedJobToMatchAllProperties(updatedJob);
    }

    @Test
    @Transactional
    void putNonExistingJob() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        job.setId(UUID.randomUUID());

        // Create the Job
        JobDTO jobDTO = jobMapper.toDto(job);

        // An entity that does not exist is not found
        restJobMockMvc
            .perform(
                put(ENTITY_API_URL_ID, jobDTO.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(jobDTO))
            )
            .andExpect(status().isNotFound());

        // Validate the Job in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchJob() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        job.setId(UUID.randomUUID());

        // Create the Job
        JobDTO jobDTO = jobMapper.toDto(job);

        // If URL ID doesn't match entity ID, it will throw BadRequestAlertException
        restJobMockMvc
            .perform(
                put(ENTITY_API_URL_ID, UUID.randomUUID())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(jobDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Job in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamJob() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        job.setId(UUID.randomUUID());

        // Create the Job
        JobDTO jobDTO = jobMapper.toDto(job);

        // If URL ID doesn't match entity ID, it will throw BadRequestAlertException
        restJobMockMvc
            .perform(put(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(jobDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Job in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void shouldNotUpdateRelatedEntitiesThroughJob() throws Exception {
        // Persist the related entities and a job related to them
        var relatedTask = TaskResourceIT.createUpdatedEntity();
        em.persist(relatedTask);
        var relatedTaskValue = relatedTask.getTitle();
        job.setTasks(new HashSet<>(Set.of(relatedTask)));
        var relatedEmployee = EmployeeResourceIT.createUpdatedEntity();
        em.persist(relatedEmployee);
        var relatedEmployeeValue = relatedEmployee.getFirstName();
        job.setEmployee(relatedEmployee);
        em.flush();
        insertedJob = jobRepository.saveAndFlush(job);

        // Each nested related object carries another value, which must stay in the request
        var relatedTaskJson = om.createObjectNode();
        relatedTaskJson.set("id", om.valueToTree(relatedTask.getId()));
        relatedTaskJson.set("title", om.valueToTree(getTaskSample2().getTitle()));
        var relatedEmployeeJson = om.createObjectNode();
        relatedEmployeeJson.set("id", om.valueToTree(relatedEmployee.getId()));
        relatedEmployeeJson.set("firstName", om.valueToTree(getEmployeeSample2().getFirstName()));

        ObjectNode updateJson = om.valueToTree(jobMapper.toDto(insertedJob));
        updateJson.set("tasks", om.createArrayNode().add(relatedTaskJson));
        updateJson.set("employee", relatedEmployeeJson);
        restJobMockMvc
            .perform(
                put(ENTITY_API_URL_ID, insertedJob.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(updateJson))
            )
            .andExpect(status().isOk());

        var patchJson = om.createObjectNode();
        patchJson.set("id", om.valueToTree(insertedJob.getId()));
        patchJson.set("tasks", om.createArrayNode().add(relatedTaskJson));
        patchJson.set("employee", relatedEmployeeJson);
        restJobMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, insertedJob.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(patchJson))
            )
            .andExpect(status().isOk());

        em.flush();
        em.clear();
        assertThat(taskRepository.findById(relatedTask.getId()).orElseThrow().getTitle()).isEqualTo(relatedTaskValue);
        assertThat(employeeRepository.findById(relatedEmployee.getId()).orElseThrow().getFirstName()).isEqualTo(relatedEmployeeValue);
    }

    @Test
    @Transactional
    void partialUpdateJobWithPatch() throws Exception {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the job using partial update
        Job partialUpdatedJob = new Job();
        partialUpdatedJob.setId(job.getId());

        partialUpdatedJob.maxSalary(UPDATED_MAX_SALARY);

        restJobMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedJob.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(convertObjectToPartialUpdateBody(om, partialUpdatedJob))
            )
            .andExpect(status().isOk());

        // Validate the Job in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertJobUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedJob, job), getPersistedJob(job));
    }

    @Test
    @Transactional
    void fullUpdateJobWithPatch() throws Exception {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the job using partial update
        Job partialUpdatedJob = new Job();
        partialUpdatedJob.setId(job.getId());

        partialUpdatedJob.jobTitle(UPDATED_JOB_TITLE).minSalary(UPDATED_MIN_SALARY).maxSalary(UPDATED_MAX_SALARY);

        restJobMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedJob.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(convertObjectToPartialUpdateBody(om, partialUpdatedJob))
            )
            .andExpect(status().isOk());

        // Validate the Job in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertJobUpdatableFieldsEquals(partialUpdatedJob, getPersistedJob(partialUpdatedJob));
    }

    @Test
    @Transactional
    void patchNonExistingJob() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        job.setId(UUID.randomUUID());

        // Create the Job
        JobDTO jobDTO = jobMapper.toDto(job);

        // An entity that does not exist is not found
        restJobMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, jobDTO.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(jobDTO))
            )
            .andExpect(status().isNotFound());

        // Validate the Job in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchJob() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        job.setId(UUID.randomUUID());

        // Create the Job
        JobDTO jobDTO = jobMapper.toDto(job);

        // If URL ID doesn't match entity ID, it will throw BadRequestAlertException
        restJobMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, UUID.randomUUID())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(jobDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Job in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamJob() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        job.setId(UUID.randomUUID());

        // Create the Job
        JobDTO jobDTO = jobMapper.toDto(job);

        // If URL ID doesn't match entity ID, it will throw BadRequestAlertException
        restJobMockMvc
            .perform(patch(ENTITY_API_URL).with(csrf()).contentType("application/merge-patch+json").content(om.writeValueAsBytes(jobDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Job in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithoutIdInTheBodyJob() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ObjectNode jobDTOJson = om.valueToTree(jobMapper.toDto(job));
        jobDTOJson.remove("id");

        // The id of the body is required, although the url has it
        restJobMockMvc
            .perform(
                put(ENTITY_API_URL_ID, UUID.randomUUID())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(jobDTOJson))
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
    void patchWithoutAValidIdInTheBodyJob(String content, String message) throws Exception {
        restJobMockMvc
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
    void patchWithAValueOfAnotherTypeJob() throws Exception {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);

        // A field does not read its value from a JSON object
        ObjectNode jobDTOPatch = om.valueToTree(jobMapper.toDto(job));
        jobDTOPatch.putObject("jobTitle");

        restJobMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, job.getId())
                    .with(csrf())
                    .contentType(MediaType.valueOf("application/merge-patch+json"))
                    .content(om.writeValueAsBytes(jobDTOPatch))
            )
            .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void patchWithATooLongValueJob() throws Exception {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);

        ObjectNode jobDTOPatch = om.valueToTree(jobMapper.toDto(job));
        jobDTOPatch.put("jobTitle", "a".repeat(255 + 1));

        restJobMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, job.getId())
                    .with(csrf())
                    .contentType(MediaType.valueOf("application/merge-patch+json"))
                    .content(om.writeValueAsBytes(jobDTOPatch))
            )
            .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void deleteJob() throws Exception {
        // Initialize the database
        insertedJob = jobRepository.saveAndFlush(job);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the job
        restJobMockMvc
            .perform(delete(ENTITY_API_URL_ID, job.getId().toString()).with(csrf()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return jobRepository.count();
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

    protected Job getPersistedJob(Job job) {
        return jobRepository.findById(job.getId()).orElseThrow();
    }

    protected void assertPersistedJobToMatchAllProperties(Job expectedJob) {
        assertJobAllPropertiesEquals(expectedJob, getPersistedJob(expectedJob));
    }
}
