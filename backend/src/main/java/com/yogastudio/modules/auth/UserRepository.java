package com.yogastudio.modules.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findFirstByPhone(String phone);
    boolean existsByEmailIgnoreCase(String email);
    Optional<User> findByResetToken(String resetToken);

    @Query("SELECT u FROM User u JOIN FETCH u.role r LEFT JOIN FETCH r.permissions WHERE LOWER(u.email) = LOWER(:email)")
    Optional<User> findByEmailWithRole(@Param("email") String email);

    @Query("SELECT u FROM User u JOIN FETCH u.role r WHERE r.code = :roleCode ORDER BY u.createdAt DESC")
    List<User> findByRoleCode(@Param("roleCode") String roleCode);

    @Query("SELECT COUNT(u) FROM User u WHERE u.role.code = :roleCode")
    long countByRoleCode(@Param("roleCode") String roleCode);
}
