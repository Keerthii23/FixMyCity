package com.fixmycity.user;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByIdAndDepartment_Id(Long id, Long departmentId);
    long countByDepartment_Id(Long departmentId);
    long countByRole(UserRole role);
    long countByDepartment_IdAndRole(Long departmentId, UserRole role);
}
