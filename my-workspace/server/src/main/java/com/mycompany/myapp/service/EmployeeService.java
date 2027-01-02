package com.mycompany.myapp.service;

import com.mycompany.myapp.service.dto.EmployeeDTO;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Service Interface for managing {@link com.mycompany.myapp.domain.Employee}.
 */
public interface EmployeeService {
    /**
     * Save a employee.
     *
     * @param employeeDTO the entity to save.
     * @return the persisted entity.
     */
    EmployeeDTO save(EmployeeDTO employeeDTO);

    /**
     * Updates a employee.
     *
     * @param employeeDTO the entity to update.
     * @return the persisted entity.
     */
    EmployeeDTO update(EmployeeDTO employeeDTO);

    /**
     * Get all the employees.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    Page<EmployeeDTO> findAll(Pageable pageable);

    /**
     * Get all the EmployeeDTO where JobHistoryAsEmployee is {@code null}.
     *
     * @return the {@link List} of entities.
     */
    List<EmployeeDTO> findAllWhereJobHistoryAsEmployeeIsNull();

    /**
     * Get the "id" employee.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<EmployeeDTO> findOne(UUID id);

    /**
     * Delete the "id" employee.
     *
     * @param id the id of the entity.
     */
    void delete(UUID id);
}
