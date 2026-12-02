
package Sprint1.demo.service;

import Sprint1.demo.model.*;
import Sprint1.demo.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Service
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;

   

    public CompanyService(
            CompanyRepository companyRepository,
            UserRepository userRepository) {

        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
    }

    // Save company profile
    @Transactional
    public void saveCompany(
            String recruiterEmail,
            Company submittedCompany) {

        User recruiter = getRecruiter(recruiterEmail);

        Company company = recruiter.getCompany();
        if (company != null
                && (company.isVerified()
                    || company.getRepresentativeUserId() != null)
                && !Objects.equals(
                        company.getRepresentativeUserId(),
                        recruiter.getId())) {

            throw new IllegalArgumentException(
                    "Only the authorized company representative "
                    + "can update this company.");
        }
        if (company == null) {
            company = new Company();

            company.setRepresentativeUserId(
                    recruiter.getId());
        }

        String name = submittedCompany.getName().trim();
        String contactEmail =
                submittedCompany.getContactEmail().trim();

        String website = normalize(
                submittedCompany.getWebsite());

        VerificationStatus status =
                company.getVerificationStatus();

        // Protect identity information during verification
        if (status == VerificationStatus.VERIFIED
                || status == VerificationStatus.PENDING
                || status == VerificationStatus.SUSPENDED) {

            boolean identityChanged =
                    !Objects.equals(company.getName(), name)
                    || !Objects.equals(
                            company.getContactEmail(),
                            contactEmail)
                    || !Objects.equals(
                            normalize(company.getWebsite()),
                            website);

            if (identityChanged) {
                throw new IllegalArgumentException(
                    "Contact an administrator to change "
                    + "company identity information.");
            }
        }

        company.setName(name);
        company.setContactEmail(contactEmail);
        company.setWebsite(website);
        company.setDescription(
                submittedCompany.getDescription());

        companyRepository.save(company);

        recruiter.setCompany(company);
        userRepository.save(recruiter);
    }

    @Transactional
    public void requestVerification(
            String recruiterEmail,
            String registrationNumber) {

        User recruiter = getRecruiter(recruiterEmail);

        Company company = recruiter.getCompany();

        if (company == null) {
            throw new IllegalArgumentException(
                    "Please register your company first.");
        }

        // Only the company representative can apply
        if (!Objects.equals(
                company.getRepresentativeUserId(),
                recruiter.getId())) {

            throw new IllegalArgumentException(
                    "Only the company representative "
                    + "can request verification.");
        }

        VerificationStatus status =
                company.getVerificationStatus();

        if (status != VerificationStatus.UNVERIFIED
                && status != VerificationStatus.REJECTED) {

            throw new IllegalArgumentException(
                    "Company cannot request verification "
                    + "in its current status.");
        }

        // Validate business registration number
        if (registrationNumber == null
                || registrationNumber.isBlank()
                || registrationNumber.trim().length() > 100) {

            throw new IllegalArgumentException(
                    "A valid company registration number is required.");
        }

        company.setRegistrationNumber(
                registrationNumber.trim());

        company.setVerificationStatus(
                VerificationStatus.PENDING);

        company.setVerifiedAt(null);

        companyRepository.save(company);
    }

    // Extract domain from an email address
  

    // Check recruiter authorization
    private User getRecruiter(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                            "User not found."));

        if (!"RECRUITER".equals(user.getRole())) {
            throw new IllegalArgumentException(
                    "Only recruiters can manage companies.");
        }

        return user;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
