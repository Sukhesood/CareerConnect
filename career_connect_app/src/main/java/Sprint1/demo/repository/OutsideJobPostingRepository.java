package Sprint1.demo.repository;


import Sprint1.demo.model.ApplicationSummary;
import Sprint1.demo.model.JobApplication;
import Sprint1.demo.model.JobListing;
import Sprint1.demo.model.OutsideJobPosting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface OutsideJobPostingRepository extends JpaRepository<OutsideJobPosting, Long> {

    @Query("""
            SELECT a FROM OutsideJobPosting a
            WHERE a.email = :email
              AND (:state is null OR a.state = :state)
              AND (:url is null OR a.url = :url)
              AND (:keyword = ''
                   OR LOWER(a.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(a.company) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:from is null OR a.appliedDate >= :from)
              AND (:to   is null OR a.appliedDate <= :to)
            ORDER BY a.state DESC
            """)
    List<OutsideJobPosting> search(@Param("email") String email,
                                    @Param("keyword") String keyword,
                                    @Param("url") String url,
                                    @Param("from") LocalDate from,
                                    @Param("to") LocalDate to,
                                    @Param("state") String state);


}
