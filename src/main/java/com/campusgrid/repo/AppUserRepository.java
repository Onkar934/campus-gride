package com.campusgrid.repo;

import com.campusgrid.model.AppUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsername(String username);

    long countByRole_NameAndEnabledTrue(String roleName);
}
