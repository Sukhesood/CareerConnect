package Sprint1.demo.service;

import Sprint1.demo.model.*;
import Sprint1.demo.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminServiceTest {

    private CompanyRepository companyRepository;
    private UserRepository userRepository;

    private AdminService adminService;

    private User admin;
    private User recruiter;
    private Company company;

    @BeforeEach
    void setUp() {

        companyRepository =
                mock(CompanyRepository.class);

        userRepository =
                mock(UserRepository.class);

        // Configure User ID 1 as administrator
        adminService = new AdminService(
                companyRepository,
                userRepository,
                1L);

        admin = new User();

        admin.setId(1L);
        admin.setEmail("admin@gmail.com");
        admin.setRole("RECRUITER");

        recruiter = new User();

        recruiter.setId(8L);
        recruiter.setEmail("recruiter@gmail.com");
        recruiter.setRole("RECRUITER");

        company = new Company();

        company.setName("testCompany");

        company.setVerificationStatus(
                VerificationStatus.PENDING);

        when(userRepository.findByEmail(
                admin.getEmail()))
                .thenReturn(Optional.of(admin));

        when(userRepository.findByEmail(
                recruiter.getEmail()))
                .thenReturn(Optional.of(recruiter));
    }

    // TEST 1: Recognize administrator
    @Test
    void testRecognizeAdministrator() {

        assertTrue(
                adminService.isAdmin(
                        admin.getEmail()));
    }

    // TEST 2: Ordinary recruiter is not admin
    @Test
    void testOrdinaryRecruiterIsNotAdmin() {

        assertFalse(
                adminService.isAdmin(
                        recruiter.getEmail()));
    }

    // TEST 3: Unauthenticated user is not admin
    @Test
    void testUnauthenticatedUserIsNotAdmin() {

        assertFalse(adminService.isAdmin(null));
    }

    // TEST 4: Administrator dashboard
    @Test
    void testAdminDashboard() {

        when(companyRepository
                .findByVerificationStatusOrderByIdAsc(
                        VerificationStatus.PENDING))
                .thenReturn(List.of(company));

        when(companyRepository
                .countByVerificationStatus(
                        VerificationStatus.VERIFIED))
                .thenReturn(2L);

        when(companyRepository
                .countByVerificationStatus(
                        VerificationStatus.REJECTED))
                .thenReturn(1L);

        AdminService.Dashboard dashboard =
                adminService.getDashboard(
                        admin.getEmail());

        assertEquals(1, dashboard.pending().size());

        assertEquals(2L, dashboard.verified());

        assertEquals(1L, dashboard.rejected());
    }

    // TEST 5: Unauthorized dashboard access
    @Test
    void testUnauthorizedDashboardAccess() {

        ResponseStatusException exception =
                assertThrows(
                    ResponseStatusException.class,
                    () -> adminService.getDashboard(
                            recruiter.getEmail()));

        assertEquals(
                403, exception.getStatusCode().value());

        verifyNoInteractions(companyRepository);
    }

    // TEST 6: Approve company successfully
    @Test
    void testApproveCompanySuccessfully() {

        when(companyRepository.updateVerificationStatus(
                eq(2L),
                eq(VerificationStatus.PENDING),
                eq(VerificationStatus.VERIFIED),
                any(LocalDateTime.class)))
                .thenReturn(1);

        assertDoesNotThrow(
                () -> adminService.approveCompany(
                        admin.getEmail(), 2L));

        verify(companyRepository)
                .updateVerificationStatus(
                    eq(2L),
                    eq(VerificationStatus.PENDING),
                    eq(VerificationStatus.VERIFIED),
                    any(LocalDateTime.class));
    }

    // TEST 7: Reject company successfully
    @Test
    void testRejectCompanySuccessfully() {

        when(companyRepository.updateVerificationStatus(
                2L,
                VerificationStatus.PENDING,
                VerificationStatus.REJECTED,
                null))
                .thenReturn(1);

        assertDoesNotThrow(
                () -> adminService.rejectCompany(
                        admin.getEmail(), 2L));

        verify(companyRepository)
                .updateVerificationStatus(
                    2L,
                    VerificationStatus.PENDING,
                    VerificationStatus.REJECTED,
                    null);
    }

    // TEST 8: Unauthorized company approval
    @Test
    void testUnauthorizedCompanyApproval() {

        ResponseStatusException exception =
                assertThrows(
                    ResponseStatusException.class,
                    () -> adminService.approveCompany(
                            recruiter.getEmail(), 2L));

        assertEquals(
                403, exception.getStatusCode().value());

        verifyNoInteractions(companyRepository);
    }

    // TEST 9: Unauthorized company rejection
    @Test
    void testUnauthorizedCompanyRejection() {

        ResponseStatusException exception =
                assertThrows(
                    ResponseStatusException.class,
                    () -> adminService.rejectCompany(
                            recruiter.getEmail(), 2L));

        assertEquals(
                403, exception.getStatusCode().value());

        verifyNoInteractions(companyRepository);
    }

    // TEST 10: Cannot approve non-pending company
    @Test
    void testCannotApproveNonPendingCompany() {

        when(companyRepository.updateVerificationStatus(
                eq(2L),
                eq(VerificationStatus.PENDING),
                eq(VerificationStatus.VERIFIED),
                any(LocalDateTime.class)))
                .thenReturn(0);

        assertThrows(
                IllegalArgumentException.class,
                () -> adminService.approveCompany(
                        admin.getEmail(), 2L));
    }
}