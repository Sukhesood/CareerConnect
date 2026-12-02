
package Sprint1.demo.repository;

import Sprint1.demo.model.Company;
import Sprint1.demo.model.VerificationStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CompanyRepository
        extends JpaRepository<Company, Long> {



    List<Company> findByVerificationStatusOrderByIdAsc(
            VerificationStatus status);

    long countByVerificationStatus(
            VerificationStatus status);

    @Modifying(clearAutomatically = true)
    @Query("""
        UPDATE Company c
        SET c.verificationStatus = :newStatus,
            c.verifiedAt = :verifiedAt
        WHERE c.id = :id
        AND c.verificationStatus = :expectedStatus
        """)
    int updateVerificationStatus(
            @Param("id") Long id,
            @Param("expectedStatus")
            VerificationStatus expectedStatus,
            @Param("newStatus")
            VerificationStatus newStatus,
            @Param("verifiedAt")
            LocalDateTime verifiedAt);
}
