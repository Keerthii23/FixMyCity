package com.fixmycity.department;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    boolean existsByNameIgnoreCaseOrCodeIgnoreCase(String name, String code);
    List<Department> findAllByOrderByNameAsc();
}
