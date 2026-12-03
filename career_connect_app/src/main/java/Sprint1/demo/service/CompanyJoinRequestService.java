package Sprint1.demo.service;

import Sprint1.demo.model.*;
import Sprint1.demo.repository.*;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CompanyJoinRequestService {

    private final CompanyJoinRequestRepository joinRequestRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;

    public CompanyJoinRequestService(
            CompanyJoinRequestRepository joinRequestRepository,
            CompanyRepository companyRepository,
            UserRepository userRepository) {

        this.joinRequestRepository = joinRequestRepository;
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
    }

    // Get all verified companies
    @Transactional(readOnly = true)
    public List<Company> getVerifiedCompanies() {

        return companyRepository
                .findByVerificationStatusOrderByIdAsc(
                        VerificationStatus.VERIFIED);
    }

    // Submit a company join request
    @Transactional
    public void requestToJoin(
            String email,
            Long companyId) {

        User recruiter = userRepository
                .findByEmailForUpdate(email)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                            "User not found."));

        // Check user role
        if (!"RECRUITER".equals(recruiter.getRole())) {

            throw new IllegalArgumentException(
                    "Only recruiters can join companies.");
        }

        // Check existing company membership
        if (recruiter.getCompany() != null) {

            throw new IllegalArgumentException(
                    "You are already associated with a company.");
        }

        // Find requested company
        Company company = companyRepository
                .findById(companyId)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                            "Company not found."));

        // Only verified companies can accept requests
        if (!company.isVerified()) {

            throw new IllegalArgumentException(
                    "You can only join verified companies.");
        }

        // Check existing request
        CompanyJoinRequest existingRequest =
                joinRequestRepository
                    .findByUser_IdAndCompany_Id(
                            recruiter.getId(),
                            companyId)
                    .orElse(null);

        if (existingRequest != null) {

            if (existingRequest.getStatus()
                    == JoinRequestStatus.PENDING) {

                throw new IllegalArgumentException(
                        "You already have a pending request.");
            }

            if (existingRequest.getStatus()
                    == JoinRequestStatus.APPROVED) {

                throw new IllegalArgumentException(
                        "Your request has already been approved.");
            }

            // Allow a rejected recruiter to reapply
            existingRequest.setStatus(
                    JoinRequestStatus.PENDING);

            existingRequest.setRequestedAt(
                    LocalDateTime.now());

            existingRequest.setReviewedAt(null);
            existingRequest.setReviewedByUserId(null);

            joinRequestRepository.save(existingRequest);

            return;
        }

        // Create new request
        CompanyJoinRequest request =
                new CompanyJoinRequest(recruiter, company);

        request.setStatus(JoinRequestStatus.PENDING);

        joinRequestRepository.save(request);
    }

    // Get recruiter's request history
    @Transactional(readOnly = true)
    public List<CompanyJoinRequest> getMyRequests(
            String email) {

        User recruiter = userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                            "User not found."));

        if (!"RECRUITER".equals(recruiter.getRole())) {
            throw new IllegalArgumentException(
                    "Only recruiters can view join requests.");
        }

        return joinRequestRepository
                .findByUser_IdOrderByRequestedAtDesc(
                        recruiter.getId());
    }
    private User requireRepresentative(String email) {

        User representative = userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                    new ResponseStatusException(
                            HttpStatus.FORBIDDEN));

        Company company = representative.getCompany();

        if (!"RECRUITER".equals(representative.getRole())
                || company == null
                || !company.isVerified()
                || !Objects.equals(
                        company.getRepresentativeUserId(),
                        representative.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only authorized company representatives "
                    + "can manage recruiters.");
        }

        return representative;
    }
    @Transactional(readOnly = true)
    public List<CompanyJoinRequest> getPendingRequests(
            String email) {

        User representative = requireRepresentative(email);

        return joinRequestRepository
                .findByCompany_IdAndStatusOrderByRequestedAtDesc(
                        representative.getCompany().getId(),
                        JoinRequestStatus.PENDING);
    }
    @Transactional
    public void reviewRequest(
            String email,
            Long requestId,
            boolean approved) {

        User representative = requireRepresentative(email);

        Company company = representative.getCompany();

        Long applicantId = joinRequestRepository
                .findApplicantId(requestId)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                            "Join request not found."));

        User recruiter = userRepository
                .findByIdForUpdate(applicantId)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                            "Recruiter not found."));

        CompanyJoinRequest request = joinRequestRepository
                .findRequestForUpdate(requestId)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                            "Join request not found."));

        // Ensure request belongs to this company
        if (!Objects.equals(
                request.getCompany().getId(),
                company.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot manage another company's requests.");
        }

        // Only pending requests can be reviewed
        if (request.getStatus()
                != JoinRequestStatus.PENDING) {

            throw new IllegalArgumentException(
                    "This request has already been reviewed.");
        }

        if (approved) {

            if (Objects.equals(
                    recruiter.getId(),
                    representative.getId())) {

                throw new IllegalArgumentException(
                        "You cannot approve yourself.");
            }

            if (!"RECRUITER".equals(recruiter.getRole())) {

                throw new IllegalArgumentException(
                        "The user is no longer a recruiter.");
            }

            if (recruiter.getCompany() != null) {

                throw new IllegalArgumentException(
                        "Recruiter already belongs to a company.");
            }

            // Associate recruiter with company
            recruiter.setCompany(company);

            recruiter.setCompanyMembershipApproved(true);

            userRepository.save(recruiter);

            request.setStatus(
                    JoinRequestStatus.APPROVED);

        } else {

            request.setStatus(
                    JoinRequestStatus.REJECTED);
        }

        request.setReviewedAt(
                LocalDateTime.now());

        request.setReviewedByUserId(
                representative.getId());

        joinRequestRepository.save(request);
    }
}