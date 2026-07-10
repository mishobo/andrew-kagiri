package com.school.repository.core;

import com.school.domain.core.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * User is not tenant-filtered (authentication happens before a tenant is
 * bound), so every non-auth query here must scope by school id explicitly.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    @Query("select u from User u join fetch u.school join fetch u.role " +
            "where lower(u.email) = lower(:email) and u.active = true")
    Optional<User> findActiveByEmail(@Param("email") String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findBySchoolIdOrderByName(Long schoolId);

    long countBySchoolId(Long schoolId);
}
