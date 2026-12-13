package vn.edu.hcmus.helpdesk.identity.infrastructure;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.identity.domain.User;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email)")
    Optional<User> findByEmailIgnoreCaseForUpdate(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRole(UserRole role);

    Page<User> findByRole(UserRole role, Pageable pageable);

    Page<User> findByRoleAndEnabled(UserRole role, boolean enabled, Pageable pageable);

    @Query("""
            SELECT u FROM User u
            WHERE u.role = :role
              AND (:enabled IS NULL OR u.enabled = :enabled)
              AND (LOWER(u.fullName) LIKE :pattern ESCAPE '!' OR LOWER(u.email) LIKE :pattern ESCAPE '!')
            """)
    Page<User> searchAgents(@Param("role") UserRole role,
                            @Param("enabled") Boolean enabled,
                            @Param("pattern") String pattern,
                            Pageable pageable);

    @Query(value = """
            SELECT assigned_agent_id, COUNT(*)
            FROM tickets
            WHERE assigned_agent_id IN (:agentIds)
              AND status IN ('OPEN', 'IN_PROGRESS', 'WAITING_CUSTOMER')
            GROUP BY assigned_agent_id
            """, nativeQuery = true)
    List<Object[]> countOpenTicketsByAgentIds(@Param("agentIds") Collection<UUID> agentIds);

    @Query(value = """
            SELECT u.id, u.full_name, COUNT(t.id) AS open_count
            FROM users u
            LEFT JOIN tickets t
              ON t.assigned_agent_id = u.id
              AND t.status IN ('OPEN', 'IN_PROGRESS', 'WAITING_CUSTOMER')
            WHERE u.role = 'AGENT' AND u.enabled = true
            GROUP BY u.id, u.full_name, u.created_at
            ORDER BY open_count ASC, u.created_at ASC
            LIMIT 1
            """, nativeQuery = true)
    List<Object[]> findLeastLoadedEnabledAgent();
}
