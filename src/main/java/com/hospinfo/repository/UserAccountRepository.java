package com.hospinfo.repository;

import com.hospinfo.model.Role;
import com.hospinfo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByContactIgnoreCase(String contact);
    boolean existsByContactIgnoreCase(String contact);
    List<UserAccount> findByRole(Role role);
    List<UserAccount> findByRoleAndEnabledTrue(Role role);
    List<UserAccount> findByRoleAndFullNameContainingIgnoreCase(Role role, String fullName);
}