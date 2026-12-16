package hr.algebra.librarylendingsystem.repository;

import hr.algebra.librarylendingsystem.domain.AppUser;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndEnabledTrue(String email);

    @EntityGraph(attributePaths = "roles")
    Optional<AppUser> findWithRolesByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "roles")
    @Query("""
            SELECT DISTINCT u
            FROM AppUser u
            ORDER BY u.email ASC
            """)
    List<AppUser> findAllWithRolesOrderByEmailAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT u
            FROM AppUser u
            WHERE u.id = :userId
            """)
    Optional<AppUser> findByIdForUpdate(
            @Param("userId") Long userId
    );
}
