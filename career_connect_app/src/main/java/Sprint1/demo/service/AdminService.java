
package Sprint1.demo.service;

import Sprint1.demo.model.Company;
import Sprint1.demo.model.User;
import Sprint1.demo.model.VerificationStatus;
import Sprint1.demo.repository.CompanyRepository;
import Sprint1.demo.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdminService {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final long adminUserId;

    public AdminService(
            CompanyRepository companyRepository,
            UserRepository userRepository,
            @Value("${careerconnect.admin.user-id:0}")
            long adminUserId) {

        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.adminUserId = adminUserId;
    }

    // Check administrator permission
    public boolean isAdmin(String email) {

        if (email == null || adminUserId <= 0) {
            return false;
        }

        User user = userRepository.findByEmail(email)
                .orElse(null);

        return user != null
                && Long.valueOf(adminUserId)
                       .equals(user.getId());
    }

    private void requireAdmin(String email) {

        if (!isAdmin(email)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Administrator access required.");
        }
    }

    // Administrator dashboard data
    public record Dashboard(
            List<Company> pending,
            long verified,
            long rejected) {
    }

    @Transactional(readOnly = true)
    public Dashboard getDashboard(String adminEmail) {

        requireAdmin(adminEmail);

        return new Dashboard(
                companyRepository
                    .findByVerificationStatusOrderByIdAsc(
                        VerificationStatus.PENDING),

                companyRepository.countByVerificationStatus(
                        VerificationStatus.VERIFIED),

                companyRepository.countByVerificationStatus(
                        VerificationStatus.REJECTED)
        );
    }

    // Approve a company
    @Transactional
    public void approveCompany(
            String adminEmail,
            Long companyId) {

        requireAdmin(adminEmail);

        int updated = companyRepository
                .updateVerificationStatus(
                    companyId,
                    VerificationStatus.PENDING,
                    VerificationStatus.VERIFIED,
                    LocalDateTime.now());

        if (updated == 0) {

            throw new IllegalArgumentException(
                    "Company not found or verification "
                    + "request is no longer pending.");
        }
    }

    // Reject a company
    @Transactional
    public void rejectCompany(
            String adminEmail,
            Long companyId) {

        requireAdmin(adminEmail);

        int updated = companyRepository
                .updateVerificationStatus(
                    companyId,
                    VerificationStatus.PENDING,
                    VerificationStatus.REJECTED,
                    null);

        if (updated == 0) {

            throw new IllegalArgumentException(
                    "Company not found or verification "
                    + "request is no longer pending.");
        }
    }
}
