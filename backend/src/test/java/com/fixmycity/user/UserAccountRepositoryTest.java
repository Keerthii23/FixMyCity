package com.fixmycity.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class UserAccountRepositoryTest {

    @Autowired
    private UserAccountRepository repository;

    @Test
    void persistsAccountWithRoleAndAuditTimestamps() {
        UserAccount account = repository.saveAndFlush(
                new UserAccount("Asha Rao", "asha@example.com", "{bcrypt}encoded-hash", UserRole.CITIZEN)
        );

        assertThat(account.getId()).isNotNull();
        assertThat(account.getFullName()).isEqualTo("Asha Rao");
        assertThat(account.getEmail()).isEqualTo("asha@example.com");
        assertThat(account.getRole()).isEqualTo(UserRole.CITIZEN);
        assertThat(account.isEnabled()).isTrue();
        assertThat(account.getCreatedAt()).isNotNull();
        assertThat(account.getUpdatedAt()).isNotNull();
    }

    @Test
    void findsAccountByEmailWithoutCaseSensitivity() {
        repository.saveAndFlush(
                new UserAccount("Ravi Kumar", "ravi@example.com", "{bcrypt}encoded-hash", UserRole.EMPLOYEE)
        );

        assertThat(repository.findByEmailIgnoreCase("RAVI@EXAMPLE.COM"))
                .isPresent()
                .get()
                .extracting(UserAccount::getRole)
                .isEqualTo(UserRole.EMPLOYEE);
        assertThat(repository.existsByEmailIgnoreCase("RAVI@EXAMPLE.COM")).isTrue();
    }

    @Test
    void databaseRejectsDuplicateEmailAddresses() {
        repository.saveAndFlush(
                new UserAccount("First User", "duplicate@example.com", "{bcrypt}first-hash", UserRole.CITIZEN)
        );

        assertThatThrownBy(() -> repository.saveAndFlush(
                new UserAccount("Second User", "duplicate@example.com", "{bcrypt}second-hash", UserRole.CITIZEN)
        )).isInstanceOf(DataIntegrityViolationException.class);
    }
}
