package Sprint1.demo.repository;

import Sprint1.demo.model.CompanyJoinRequest;
import Sprint1.demo.model.JoinRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
public interface CompanyJoinRequestRepository
        extends JpaRepository<CompanyJoinRequest, Long> {

    Optional<CompanyJoinRequest>
        findByUser_IdAndCompany_Id(
                Long userId,
                Long companyId);

    @EntityGraph(attributePaths = {"user", "company"})
    List<CompanyJoinRequest>
        findByCompany_IdAndStatusOrderByRequestedAtDesc(
                Long companyId,
                JoinRequestStatus status);
    @EntityGraph(attributePaths = {"company"})
    List<CompanyJoinRequest>
        findByUser_IdOrderByRequestedAtDesc(
                Long userId);

    boolean existsByUser_IdAndCompany_IdAndStatus(
            Long userId,
            Long companyId,
            JoinRequestStatus status);
    @Query("SELECT r.user.id FROM CompanyJoinRequest r WHERE r.id = :id")
    Optional<Long> findApplicantId(
            @Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM CompanyJoinRequest r WHERE r.id = :id")
    Optional<CompanyJoinRequest> findRequestForUpdate(
            @Param("id") Long id);
}