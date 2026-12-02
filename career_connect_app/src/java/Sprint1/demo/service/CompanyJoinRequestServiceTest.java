package Sprint1.demo.service;

import Sprint1.demo.model.*;
import Sprint1.demo.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CompanyJoinRequestServiceTest {

    private CompanyJoinRequestRepository requestRepository;
    private CompanyRepository companyRepository;
    private UserRepository userRepository;

    private CompanyJoinRequestService service;

    private User recruiter;
    private User representative;
    private Company company;
    private CompanyJoinRequest request;

    @BeforeEach
    void setUp() {

        requestRepository =
                mock(CompanyJoinRequestRepository.class);

        companyRepository =
                mock(CompanyRepository.class);

        userRepository =
                mock(UserRepository.class);

        service = new CompanyJoinRequestService(
                requestRepository,
                companyRepository,
                userRepository);

        // Verified company
        company = mock(Company.class);

        when(company.getId()).thenReturn(2L);

        when(company.isVerified()).thenReturn(true);

        when(company.getRepresentativeUserId())
                .thenReturn(8L);

        // Recruiter requesting membership
        recruiter = new User();

        recruiter.setId(2L);
        recruiter.setEmail("recruiter@gmail.com");
        recruiter.setRole("RECRUITER");

        // Company representative
        representative = new User();

        representative.setId(8L);
        representative.setEmail("owner@gmail.com");
        representative.setRole("RECRUITER");
        representative.setCompany(company);

        // Pending request
        request = new CompanyJoinRequest(
                recruiter, company);

        request.setStatus(JoinRequestStatus.PENDING);
    }

    // TEST 1: Submit valid join request
    @Test
    void testSubmitJoinRequestSuccessfully() {

        when(userRepository.findByEmailForUpdate(
                recruiter.getEmail()))
                .thenReturn(Optional.of(recruiter));

        when(companyRepository.findById(2L))
                .thenReturn(Optional.of(company));

        when(requestRepository
                .findByUser_IdAndCompany_Id(2L, 2L))
                .thenReturn(Optional.empty());

        service.requestToJoin(
                recruiter.getEmail(), 2L);

        verify(requestRepository)
                .save(argThat(savedRequest ->

                    savedRequest.getStatus()
                        == JoinRequestStatus.PENDING

                    && savedRequest.getUser().getId()
                        .equals(2L)

                    && savedRequest.getCompany().getId()
                        .equals(2L)
                ));

        assertNull(recruiter.getCompany());
    }

    // TEST 2: Job seeker cannot join company
    @Test
    void testJobSeekerCannotJoinCompany() {

        recruiter.setRole("JOB_SEEKER");

        when(userRepository.findByEmailForUpdate(
                recruiter.getEmail()))
                .thenReturn(Optional.of(recruiter));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.requestToJoin(
                        recruiter.getEmail(), 2L));

        verify(requestRepository, never())
                .save(any(CompanyJoinRequest.class));
    }

    // TEST 3: Cannot join unverified company
    @Test
    void testCannotJoinUnverifiedCompany() {

        when(company.isVerified()).thenReturn(false);

        when(userRepository.findByEmailForUpdate(
                recruiter.getEmail()))
                .thenReturn(Optional.of(recruiter));

        when(companyRepository.findById(2L))
                .thenReturn(Optional.of(company));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.requestToJoin(
                        recruiter.getEmail(), 2L));

        verify(requestRepository, never())
                .save(any(CompanyJoinRequest.class));
    }

    // TEST 4: Duplicate request is rejected
    @Test
    void testDuplicatePendingRequest() {

        when(userRepository.findByEmailForUpdate(
                recruiter.getEmail()))
                .thenReturn(Optional.of(recruiter));

        when(companyRepository.findById(2L))
                .thenReturn(Optional.of(company));

        when(requestRepository
                .findByUser_IdAndCompany_Id(2L, 2L))
                .thenReturn(Optional.of(request));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.requestToJoin(
                        recruiter.getEmail(), 2L));

        verify(requestRepository, never())
                .save(any(CompanyJoinRequest.class));
    }

    // Helper method for reviewing requests
    private void prepareReview() {

        when(userRepository.findByEmail(
                representative.getEmail()))
                .thenReturn(Optional.of(representative));

        when(requestRepository.findApplicantId(1L))
                .thenReturn(Optional.of(2L));

        when(userRepository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(recruiter));

        when(requestRepository.findRequestForUpdate(1L))
                .thenReturn(Optional.of(request));
    }

    // TEST 5: Representative approves recruiter
    @Test
    void testApproveRecruiterSuccessfully() {

        prepareReview();

        service.reviewRequest(
                representative.getEmail(), 1L, true);

        assertEquals(
                JoinRequestStatus.APPROVED,
                request.getStatus());

        assertEquals(company, recruiter.getCompany());

        assertTrue(
                recruiter.isCompanyMembershipApproved());

        assertTrue(recruiter.isRecruiterVerified());

        assertEquals(
                8L, request.getReviewedByUserId());

        assertNotNull(request.getReviewedAt());

        verify(userRepository).save(recruiter);

        verify(requestRepository).save(request);
    }

    // TEST 6: Representative rejects recruiter
    @Test
    void testRejectRecruiterSuccessfully() {

        prepareReview();

        service.reviewRequest(
                representative.getEmail(), 1L, false);

        assertEquals(
                JoinRequestStatus.REJECTED,
                request.getStatus());

        assertNull(recruiter.getCompany());

        assertFalse(recruiter.isRecruiterVerified());

        verify(userRepository, never()).save(recruiter);

        verify(requestRepository).save(request);
    }

    // TEST 7: Ordinary recruiter cannot approve
    @Test
    void testUnauthorizedRecruiterCannotApprove() {

        recruiter.setCompany(company);

        when(userRepository.findByEmail(
                recruiter.getEmail()))
                .thenReturn(Optional.of(recruiter));

        ResponseStatusException exception =
                assertThrows(
                    ResponseStatusException.class,
                    () -> service.reviewRequest(
                            recruiter.getEmail(),
                            1L,
                            true));

        assertEquals(
                403, exception.getStatusCode().value());

        assertEquals(
                JoinRequestStatus.PENDING,
                request.getStatus());

        verify(requestRepository, never())
                .save(any(CompanyJoinRequest.class));
    }

    // TEST 8: Verification badge requires verified company
    @Test
    void testBadgeRemovedWhenCompanyUnverified() {

        recruiter.setCompany(company);

        recruiter.setCompanyMembershipApproved(true);

        assertTrue(recruiter.isRecruiterVerified());

        when(company.isVerified()).thenReturn(false);

        assertFalse(recruiter.isRecruiterVerified());
    }
}