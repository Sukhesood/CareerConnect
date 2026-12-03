package Sprint1.demo.service;

import Sprint1.demo.controller.MainController;
import Sprint1.demo.model.Company;
import Sprint1.demo.model.User;
import Sprint1.demo.repository.*;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.ui.ExtendedModelMap;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserLoginManagementTest {

    private static final String EMAIL =
            "seeker@example.com";

    private static final String PASSWORD =
            "TestPassword123!";

    private UserRepository users;
    private BCryptPasswordEncoder encoder;
    private UserService service;

    @BeforeEach
    void setUp() {

        users = mock(UserRepository.class);

        // Lower BCrypt cost for faster unit testing only
        encoder = new BCryptPasswordEncoder(4);

        service = new UserService(users, encoder);
    }

    // Helper method: Create test account

    private User account(String password) {

        User user = new User();

        user.setEmail(EMAIL);
        user.setPassword(password);

        return user;
    }

    // TEST 1: Registration and password encryption

    @Test
    void registrationHashesPasswordAndResetsPrivilegedFields() {

        User user = account(PASSWORD);

        user.setId(999L);
        user.setRole("ADMIN");
        user.setCompany(new Company());
        user.setCompanyMembershipApproved(true);

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        when(users.save(user))
                .thenReturn(user);

        User result = service.registerUser(user);

        assertSame(user, result);

        assertNull(result.getId());

        assertNull(result.getCompany());

        assertFalse(
                result.isCompanyMembershipApproved());

        assertEquals(
                "JOB_SEEKER", result.getRole());

        assertNotEquals(
                PASSWORD, result.getPassword());

        assertTrue(
                encoder.matches(
                        PASSWORD,
                        result.getPassword()));

        verify(users).save(user);
    }

    // TEST 2: Reject duplicate email registration

    @Test
    void registrationRejectsDuplicateEmail() {

        when(users.findByEmail(EMAIL))
                .thenReturn(
                    Optional.of(account("existing")));

        RuntimeException error =
                assertThrows(
                    RuntimeException.class,
                    () -> service.registerUser(
                            account(PASSWORD)));

        assertTrue(
                error.getMessage()
                     .contains("Email is already in use"));

        verify(users, never())
                .save(any(User.class));
    }

    // TEST 3: Authenticate correct password

    @Test
    void authenticatesCorrectBcryptPassword() {

        User user = account(
                encoder.encode(PASSWORD));

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        assertTrue(
                service.authenticate(
                        EMAIL, PASSWORD));

        verify(users, never())
                .save(any(User.class));
    }

    // TEST 4: Reject incorrect password

    @Test
    void rejectsIncorrectBcryptPassword() {

        User user = account(
                encoder.encode(PASSWORD));

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        assertFalse(
                service.authenticate(
                        EMAIL, "wrong-password"));

        verify(users, never())
                .save(any(User.class));
    }

    // TEST 5: Reject unknown email

    @Test
    void rejectsUnknownEmail() {

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        assertFalse(
                service.authenticate(
                        EMAIL, PASSWORD));

        verify(users, never())
                .save(any(User.class));
    }

    // TEST 6: Reject null submitted password

    @Test
    void rejectsNullSubmittedPassword() {

        User user = account(
                encoder.encode(PASSWORD));

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        assertFalse(
                service.authenticate(
                        EMAIL, null));

        verify(users, never())
                .save(any(User.class));
    }

    // TEST 7: Reject null stored password

    @Test
    void rejectsNullStoredPassword() {

        when(users.findByEmail(EMAIL))
                .thenReturn(
                        Optional.of(account(null)));

        assertFalse(
                service.authenticate(
                        EMAIL, PASSWORD));

        verify(users, never())
                .save(any(User.class));
    }

    // TEST 8: Migrate legacy plaintext password

    @Test
    void migratesLegacyPlaintextPasswordAfterSuccessfulLogin() {

        User user = account(PASSWORD);

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        assertTrue(
                service.authenticate(
                        EMAIL, PASSWORD));

        assertNotEquals(
                PASSWORD, user.getPassword());

        assertTrue(
                encoder.matches(
                        PASSWORD,
                        user.getPassword()));

        verify(users).save(user);
    }

    // TEST 9: Incorrect legacy password

    @Test
    void incorrectLegacyPasswordDoesNotTriggerMigration() {

        User user = account(PASSWORD);

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        assertFalse(
                service.authenticate(
                        EMAIL, "wrong-password"));

        assertEquals(
                PASSWORD, user.getPassword());

        verify(users, never())
                .save(any(User.class));
    }

    // Helper method: Create MainController

    private MainController controller(
            UserService userService) {

        return new MainController(
                userService,
                mock(JobPostingService.class),
                mock(JobApplicationRepository.class),
                mock(JobRepository.class),
                mock(ResumeService.class),
                mock(ApplicationSummaryRepository.class),
                mock(NotificationService.class),
                mock(OutsideJobPostingRepository.class),
                mock(OutsideJobPostingService.class));
    }

    // TEST 10: Successful login and session security

    @Test
    void successfulLoginSetsSessionAndRotatesSessionId() {

        UserService mockService =
                mock(UserService.class);

        when(mockService.authenticate(
                EMAIL, PASSWORD))
                .thenReturn(true);

        MockHttpSession session =
                new MockHttpSession();

        HttpServletRequest request =
                mock(HttpServletRequest.class);

        session.setAttribute(
                "adminCsrfToken", "old-token");

        session.setAttribute(
                "joinCompanyCsrfToken", "old-token");

        String result = controller(mockService)
                .loginUser(
                        EMAIL,
                        PASSWORD,
                        session,
                        request,
                        new ExtendedModelMap());

        assertEquals(
                "redirect:/dashboard", result);

        assertEquals(
                EMAIL,
                session.getAttribute(
                        "loggedInUserEmail"));

        assertNull(
                session.getAttribute(
                        "adminCsrfToken"));

        assertNull(
                session.getAttribute(
                        "joinCompanyCsrfToken"));

        verify(request).changeSessionId();
    }

    // TEST 11: Failed login

    @Test
    void failedLoginDisplaysErrorWithoutCreatingAuthenticatedSession() {

        UserService mockService =
                mock(UserService.class);

        when(mockService.authenticate(
                EMAIL, "wrong-password"))
                .thenReturn(false);

        MockHttpSession session =
                new MockHttpSession();

        HttpServletRequest request =
                mock(HttpServletRequest.class);

        ExtendedModelMap model =
                new ExtendedModelMap();

        String result = controller(mockService)
                .loginUser(
                        EMAIL,
                        "wrong-password",
                        session,
                        request,
                        model);

        assertEquals("login", result);

        assertEquals(
                "Invalid email or password!",
                model.get("loginError"));

        assertNull(
                session.getAttribute(
                        "loggedInUserEmail"));

        verify(request, never())
                .changeSessionId();
    }

    // TEST 12: Logout and session invalidation

    @Test
    void logoutInvalidatesSessionAndRedirectsToLogin() {

        MockHttpSession session =
                new MockHttpSession();

        session.setAttribute(
                "loggedInUserEmail", EMAIL);

        String result = controller(
                mock(UserService.class))
                .logout(session);

        assertEquals(
                "redirect:/login", result);

        assertTrue(session.isInvalid());
    }
}