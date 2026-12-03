package Sprint1.demo.controller;


import Sprint1.demo.model.JobListing;
import Sprint1.demo.model.Resume;
import Sprint1.demo.model.User;
import Sprint1.demo.service.CoverLetterPdfService;
import Sprint1.demo.service.CoverLetterPromptBuilder;
import Sprint1.demo.service.CoverLetterService;
import Sprint1.demo.service.JobPostingService;
import Sprint1.demo.service.ResumeService;
import Sprint1.demo.service.ResumeTextService;
import Sprint1.demo.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CoverLetterControllerTest {

    // Fake helpers, so the tests never call the real AI
    @Mock private JobPostingService jobPostingService;
    @Mock private UserService userService;
    @Mock private CoverLetterPromptBuilder promptBuilder;
    @Mock private CoverLetterService coverLetterService;
    @Mock private ResumeService resumeService;
    @Mock private ResumeTextService resumeTextService;
    @Mock private CoverLetterPdfService pdfService;
    @Mock private HttpSession session;

    private CoverLetterController controller;

    @BeforeEach
    void setUp() {
        controller = new CoverLetterController(jobPostingService, userService, promptBuilder,
                coverLetterService, resumeService, resumeTextService, pdfService);
    }

    // ---------- Draft route ----------

    @Test
    void draftIsRefusedWhenNobodyIsLoggedIn() {
        when(session.getAttribute("loggedInUserEmail")).thenReturn(null);

        ResponseEntity<String> response = controller.draft(1L, null, session);

        assertEquals(401, response.getStatusCode().value());
    }

    @Test
    void draftReturnsNotFoundWhenTheJobDoesNotExist() {
        when(session.getAttribute("loggedInUserEmail")).thenReturn("seeker@example.com");
        when(userService.findByEmail("seeker@example.com")).thenReturn(Optional.of(new User()));
        when(jobPostingService.getJobListing(5L)).thenReturn(Optional.empty());

        ResponseEntity<String> response = controller.draft(5L, null, session);

        assertEquals(404, response.getStatusCode().value());
    }

    @Test
    void draftReturnsTheTextWrittenByTheAi() {
        User seeker = seekerWithName();
        JobListing job = new JobListing();
        when(session.getAttribute("loggedInUserEmail")).thenReturn("seeker@example.com");
        when(userService.findByEmail("seeker@example.com")).thenReturn(Optional.of(seeker));
        when(jobPostingService.getJobListing(7L)).thenReturn(Optional.of(job));
        when(promptBuilder.buildPrompt(seeker, job, null)).thenReturn("the prompt");
        when(coverLetterService.generateDraft("the prompt")).thenReturn("Dear Hiring Manager, ...");

        ResponseEntity<String> response = controller.draft(7L, null, session);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("Dear Hiring Manager, ...", response.getBody());
    }

    @Test
    void draftShowsAFriendlyMessageWhenTheAiFails() {
         User seeker = seekerWithName();
        JobListing job = new JobListing();
        when(session.getAttribute("loggedInUserEmail")).thenReturn("seeker@example.com");
        when(userService.findByEmail("seeker@example.com")).thenReturn(Optional.of(seeker));
        when(jobPostingService.getJobListing(7L)).thenReturn(Optional.of(job));
        when(promptBuilder.buildPrompt(seeker, job, null)).thenReturn("the prompt");
        when(coverLetterService.generateDraft("the prompt")).thenThrow(new RuntimeException("AI is down"));

        ResponseEntity<String> response = controller.draft(7L, null, session);

        assertEquals(503, response.getStatusCode().value());
        assertEquals("Could not generate a letter. Please try again.", response.getBody());
    }

    @Test
    void draftUsesTheTextOfTheChosenResume() {
         User seeker = seekerWithName();
        JobListing job = new JobListing();
        Resume resume = new Resume(seeker, "cv.pdf", "application/pdf", new byte[]{1, 2, 3});
        when(session.getAttribute("loggedInUserEmail")).thenReturn("seeker@example.com");
        when(userService.findByEmail("seeker@example.com")).thenReturn(Optional.of(seeker));
        when(jobPostingService.getJobListing(7L)).thenReturn(Optional.of(job));
        when(resumeService.getOwned("seeker@example.com", 3L)).thenReturn(resume);
        when(resumeTextService.extractText(new byte[]{1, 2, 3})).thenReturn("Java and Spring Boot");
        when(promptBuilder.buildPrompt(seeker, job, "Java and Spring Boot")).thenReturn("the prompt");
        when(coverLetterService.generateDraft("the prompt")).thenReturn("A letter using the resume");

        ResponseEntity<String> response = controller.draft(7L, 3L, session);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("A letter using the resume", response.getBody());
    }

    @Test
    void draftStillWorksWhenTheResumeCannotBeFound() {
         User seeker = seekerWithName();
        JobListing job = new JobListing();
        when(session.getAttribute("loggedInUserEmail")).thenReturn("seeker@example.com");
        when(userService.findByEmail("seeker@example.com")).thenReturn(Optional.of(seeker));
        when(jobPostingService.getJobListing(7L)).thenReturn(Optional.of(job));
        when(resumeService.getOwned("seeker@example.com", 99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Resume not found."));
        when(promptBuilder.buildPrompt(seeker, job, null)).thenReturn("the prompt");
        when(coverLetterService.generateDraft("the prompt")).thenReturn("A letter without the resume");

        ResponseEntity<String> response = controller.draft(7L, 99L, session);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("A letter without the resume", response.getBody());
    }

    // ---------- PDF route ----------

    @Test
    void pdfIsRefusedWhenNobodyIsLoggedIn() {
        when(session.getAttribute("loggedInUserEmail")).thenReturn(null);

        ResponseEntity<byte[]> response = controller.pdf("Dear Hiring Manager", session);

        assertEquals(401, response.getStatusCode().value());
    }

    @Test
    void pdfRefusesAnEmptyLetter() {
        when(session.getAttribute("loggedInUserEmail")).thenReturn("seeker@example.com");

        ResponseEntity<byte[]> response = controller.pdf("   ", session);

        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void pdfReturnsAPdfFileForTheLetter() {
        byte[] fakePdf = new byte[]{37, 80, 68, 70};
        when(session.getAttribute("loggedInUserEmail")).thenReturn("seeker@example.com");
        when(userService.findByEmail("seeker@example.com")).thenReturn(Optional.of(new User()));
        when(pdfService.createPdf("Dear Hiring Manager", List.of())).thenReturn(fakePdf);

        ResponseEntity<byte[]> response = controller.pdf("Dear Hiring Manager", session);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("application/pdf", response.getHeaders().getContentType().toString());
        assertArrayEquals(fakePdf, response.getBody());
    }

        @Test
         void draftAsksTheSeekerToFillInTheProfileWhenTheNameIsMissing() {
        when(session.getAttribute("loggedInUserEmail")).thenReturn("seeker@example.com");
        when(userService.findByEmail("seeker@example.com")).thenReturn(Optional.of(new User()));
        when(jobPostingService.getJobListing(7L)).thenReturn(Optional.of(new JobListing()));

        ResponseEntity<String> response = controller.draft(7L, null, session);

        assertEquals(400, response.getStatusCode().value());
        assertEquals("Please fill in your profile (first and last name) before using Write with AI.", response.getBody());
    }
        private User seekerWithName() {
        User seeker = new User();
        seeker.setFirstName("Alex");
        seeker.setLastName("Tremblay");
        return seeker;
    }
}