package Sprint1.demo.service;

import Sprint1.demo.model.*;
import Sprint1.demo.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CompanyServiceTest {

    private CompanyRepository companyRepository;
    private UserRepository userRepository;

    private CompanyService companyService;

    private User recruiter;
    private Company company;

    @BeforeEach
    void setUp() {

        companyRepository = mock(CompanyRepository.class);
        userRepository = mock(UserRepository.class);

        companyService = new CompanyService(
                companyRepository,
                userRepository);

        recruiter = new User();

        recruiter.setId(8L);
        recruiter.setEmail("owner@gmail.com");
        recruiter.setRole("RECRUITER");

        company = new Company();

        company.setName("testCompany");
        company.setContactEmail("company@gmail.com");
        company.setWebsite("https://example.com");
        company.setDescription("Software company");
        company.setRepresentativeUserId(8L);

        company.setVerificationStatus(
                VerificationStatus.UNVERIFIED);

        when(userRepository.findByEmail(
                recruiter.getEmail()))
                .thenReturn(Optional.of(recruiter));
    }

    // TEST 1: Register company successfully
    @Test
    void testCreateCompanySuccessfully() {

        companyService.saveCompany(
                recruiter.getEmail(), company);

        assertNotNull(recruiter.getCompany());

        assertEquals(
                "testCompany",
                recruiter.getCompany().getName());

        assertEquals(
                "company@gmail.com",
                recruiter.getCompany().getContactEmail());

        verify(companyRepository)
                .save(any(Company.class));

        verify(userRepository).save(recruiter);
    }

    // TEST 2: Automatically assign representative
    @Test
    void testAssignCompanyRepresentative() {

        companyService.saveCompany(
                recruiter.getEmail(), company);

        assertEquals(
                recruiter.getId(),
                recruiter.getCompany()
                        .getRepresentativeUserId());
    }

    // TEST 3: Request verification successfully
    @Test
    void testRequestVerificationSuccessfully() {

        recruiter.setCompany(company);

        companyService.requestVerification(
                recruiter.getEmail(),
                "TEST-123456");

        assertEquals(
                VerificationStatus.PENDING,
                company.getVerificationStatus());

        assertEquals(
                "TEST-123456",
                company.getRegistrationNumber());

        assertNull(company.getVerifiedAt());

        verify(companyRepository).save(company);
    }

    // TEST 4: Non-representative cannot request
    @Test
    void testNonRepresentativeCannotRequestVerification() {

        recruiter.setCompany(company);

        company.setRepresentativeUserId(20L);

        assertThrows(
                IllegalArgumentException.class,
                () -> companyService.requestVerification(
                        recruiter.getEmail(),
                        "TEST-123456"));

        assertEquals(
                VerificationStatus.UNVERIFIED,
                company.getVerificationStatus());

        verify(companyRepository, never())
                .save(any(Company.class));
    }

    // TEST 5: Empty registration number
    @Test
    void testEmptyRegistrationNumberRejected() {

        recruiter.setCompany(company);

        assertThrows(
                IllegalArgumentException.class,
                () -> companyService.requestVerification(
                        recruiter.getEmail(), ""));

        assertEquals(
                VerificationStatus.UNVERIFIED,
                company.getVerificationStatus());

        verify(companyRepository, never())
                .save(any(Company.class));
    }

    // TEST 6: Verified company cannot apply again
    @Test
    void testAlreadyVerifiedCompanyCannotReapply() {

        recruiter.setCompany(company);

        company.setVerificationStatus(
                VerificationStatus.VERIFIED);

        assertThrows(
                IllegalArgumentException.class,
                () -> companyService.requestVerification(
                        recruiter.getEmail(),
                        "TEST-123456"));

        assertEquals(
                VerificationStatus.VERIFIED,
                company.getVerificationStatus());

        verify(companyRepository, never())
                .save(any(Company.class));
    }

    // TEST 7: Job seeker cannot register company
    @Test
    void testJobSeekerCannotCreateCompany() {

        recruiter.setRole("JOB_SEEKER");

        assertThrows(
                IllegalArgumentException.class,
                () -> companyService.saveCompany(
                        recruiter.getEmail(), company));

        assertNull(recruiter.getCompany());

        verify(companyRepository, never())
                .save(any(Company.class));
    }

    // TEST 8: Unauthorized recruiter cannot modify company
    @Test
    void testUnauthorizedRecruiterCannotModifyCompany() {

        recruiter.setCompany(company);

        company.setRepresentativeUserId(20L);

        company.setVerificationStatus(
                VerificationStatus.VERIFIED);

        Company modifiedCompany = new Company();

        modifiedCompany.setName("Fake Company");
        modifiedCompany.setContactEmail("fake@gmail.com");

        assertThrows(
                IllegalArgumentException.class,
                () -> companyService.saveCompany(
                        recruiter.getEmail(),
                        modifiedCompany));

        assertEquals(
                "testCompany",
                company.getName());

        verify(companyRepository, never())
                .save(any(Company.class));
    }
}