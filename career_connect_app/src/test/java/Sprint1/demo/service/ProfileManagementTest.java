package Sprint1.demo.service;

import Sprint1.demo.controller.MainController;
import Sprint1.demo.controller.RoleController;
import Sprint1.demo.model.User;
import Sprint1.demo.model.Company;
import Sprint1.demo.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.ui.ExtendedModelMap;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProfileManagementTest {

    private static final String EMAIL =
            "seeker@example.com";

    private UserRepository users;
    private UserService service;
    private User user;

    @BeforeEach
    void setUp() {

        users = mock(UserRepository.class);

        service = new UserService(
                users,
                mock(PasswordEncoder.class));

        user = new User();

        user.setId(2L);
        user.setEmail(EMAIL);
        user.setPassword("stored-password");
        user.setRole("JOB_SEEKER");

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));
    }

    // Helper method: Updated profile information

    private User updatedDetails() {

        User details = new User();

        details.setFirstName("Alex");
        details.setLastName("Test");
        details.setPhoneNumber("5145550100");
        details.setAddress("Montreal, Quebec");

        return details;
    }

    // TEST 1: Update personal information

    @Test
    void updatesPersonalInformation() {

        service.updateProfile(
                EMAIL, updatedDetails());

        assertEquals(
                "Alex", user.getFirstName());

        assertEquals(
                "Test", user.getLastName());

        assertEquals(
                "5145550100", user.getPhoneNumber());

        assertEquals(
                "Montreal, Quebec", user.getAddress());

        verify(users).save(user);
    }

    // TEST 2: Protect sensitive account information

    @Test
    void profileUpdateCannotChangeProtectedAccountFields() {

        User details = updatedDetails();

        details.setId(999L);
        details.setEmail("other@example.com");
        details.setPassword("new-password");
        details.setRole("ADMIN");
        details.setCompany(new Company());
        details.setCompanyMembershipApproved(true);

        service.updateProfile(EMAIL, details);

        assertEquals(
                Long.valueOf(2L), user.getId());

        assertEquals(
                EMAIL, user.getEmail());

        assertEquals(
                "stored-password", user.getPassword());

        assertEquals(
                "JOB_SEEKER", user.getRole());

        assertNull(user.getCompany());

        assertFalse(
                user.isCompanyMembershipApproved());

        verify(users).save(user);
    }

    // TEST 3: Handle nonexistent user profile

    @Test
    void missingUserProfileIsNotSaved() {

        when(users.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        service.updateProfile(
                "missing@example.com",
                updatedDetails());

        verify(users, never())
                .save(any(User.class));
    }

    // TEST 4: Switch from job seeker to recruiter

    @Test
    void switchesToRecruiterRole() {

        service.switchRole(
                EMAIL, "RECRUITER");

        assertEquals(
                "RECRUITER", user.getRole());

        verify(users).save(user);
    }

    // TEST 5: Switch from recruiter to job seeker

    @Test
    void switchesBackToJobSeekerRole() {

        user.setRole("RECRUITER");

        service.switchRole(
                EMAIL, "JOB_SEEKER");

        assertEquals(
                "JOB_SEEKER", user.getRole());

        verify(users).save(user);
    }

    // TEST 6: Reject invalid account role

    @Test
    void rejectsInvalidRole() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.switchRole(
                        EMAIL, "ADMIN"));

        assertEquals(
                "JOB_SEEKER", user.getRole());

        verify(users, never())
                .save(any(User.class));
    }

    // TEST 7: Reject role switch for nonexistent user

    @Test
    void rejectsRoleSwitchForMissingUser() {

        when(users.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> service.switchRole(
                        "missing@example.com",
                        "RECRUITER"));

        verify(users, never())
                .save(any(User.class));
    }

    // Helper method: Create MainController

    private MainController controller(
            UserService userService,
            ResumeService resumeService) {

        return new MainController(
                userService,
                mock(JobPostingService.class),
                mock(JobApplicationRepository.class),
                mock(JobRepository.class),
                resumeService,
                mock(ApplicationSummaryRepository.class),
                mock(NotificationService.class),
                mock(OutsideJobPostingRepository.class),
                mock(OutsideJobPostingService.class));
    }

    // TEST 8: Load current user's profile and resumes

    @Test
    void profilePageLoadsCurrentUserAndResumes() {

        ResumeService resumeService =
                mock(ResumeService.class);

        when(resumeService.list(EMAIL))
                .thenReturn(List.of());

        MockHttpSession session =
                new MockHttpSession();

        session.setAttribute(
                "loggedInUserEmail", EMAIL);

        ExtendedModelMap model =
                new ExtendedModelMap();

        String result = controller(
                service, resumeService)
                .showProfile(session, model);

        assertEquals("profile", result);

        assertSame(
                user, model.get("user"));

        assertEquals(
                Boolean.FALSE,
                model.get("isRecruiter"));

        assertEquals(
                List.of(), model.get("resumes"));

        verify(resumeService).list(EMAIL);
    }

    // TEST 9: Prevent unauthenticated profile update

    @Test
    void unauthenticatedProfileUpdateRedirectsToLogin() {

        UserService mockService =
                mock(UserService.class);

        MainController controller = controller(
                mockService,
                mock(ResumeService.class));

        String result = controller.updateProfile(
                updatedDetails(),
                new MockHttpSession());

        assertEquals(
                "redirect:/login", result);

        verifyNoInteractions(mockService);
    }

    // TEST 10: Prevent unauthenticated role switch

    @Test
    void roleControllerRejectsUnauthenticatedUser() {

        UserService mockService =
                mock(UserService.class);

        RoleController controller =
                new RoleController(mockService);

        String result = controller.switchRole(
                "RECRUITER",
                new MockHttpSession());

        assertEquals(
                "redirect:/login", result);

        verifyNoInteractions(mockService);
    }

    // TEST 11: Display invalid role error

    @Test
    void roleControllerReportsInvalidRole() {

        MockHttpSession session =
                new MockHttpSession();

        session.setAttribute(
                "loggedInUserEmail", EMAIL);

        RoleController controller =
                new RoleController(service);

        String result = controller.switchRole(
                "ADMIN", session);

        assertEquals(
                "redirect:/profile?roleError=true",
                result);

        verify(users, never())
                .save(any(User.class));
    }
}