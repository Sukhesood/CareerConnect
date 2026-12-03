package Sprint1.demo.controller;

import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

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
import java.util.ArrayList;
import java.util.List;

// Gives the apply page a cover letter draft ("Write with AI") and turns the letter into a PDF
@Controller
public class CoverLetterController {

    private static final int MAX_LETTER_LENGTH = 10000;

    private final JobPostingService jobPostingService;
    private final UserService userService;
    private final CoverLetterPromptBuilder promptBuilder;
    private final CoverLetterService coverLetterService;
    private final ResumeService resumeService;
    private final ResumeTextService resumeTextService;
    private final CoverLetterPdfService pdfService;

    public CoverLetterController(JobPostingService jobPostingService,
                                 UserService userService,
                                 CoverLetterPromptBuilder promptBuilder,
                                 CoverLetterService coverLetterService,
                                 ResumeService resumeService,
                                 ResumeTextService resumeTextService,
                                 CoverLetterPdfService pdfService) {
        this.jobPostingService = jobPostingService;
        this.userService = userService;
        this.promptBuilder = promptBuilder;
        this.coverLetterService = coverLetterService;
        this.resumeService = resumeService;
        this.resumeTextService = resumeTextService;
        this.pdfService = pdfService;
    }

    @GetMapping("/job_postings/{jobId}/cover-letter/draft")
    @ResponseBody
    public ResponseEntity<String> draft(@PathVariable Long jobId,
                                        @RequestParam(value = "resumeId", required = false) Long resumeId,
                                        HttpSession session) {
        // 1. The user must be logged in
        String email = (String) session.getAttribute("loggedInUserEmail");
        if (email == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Please log in first.");
        }

        // 2. The user and the job must exist
        Optional<User> applicant = userService.findByEmail(email);
        Optional<JobListing> job = jobPostingService.getJobListing(jobId);
        if (applicant.isEmpty() || job.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("The job posting could not be found.");
        }
        // 2b. The profile must have a name, because the letter is signed with it
        User seeker = applicant.get();
        if (isBlank(seeker.getFirstName()) || isBlank(seeker.getLastName())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Please fill in your profile (first and last name) before using Write with AI.");
        }       
        // 3. Read the words of the chosen resume (only the user's own resume can be read)
        String resumeText = null;
        if (resumeId != null) {
            try {
                Resume resume = resumeService.getOwned(email, resumeId);
                resumeText = resumeTextService.extractText(resume.getData());
            } catch (RuntimeException exception) {
                resumeText = null; // no readable resume, so the letter is written without it
            }
        }

        // 4. Build the prompt, ask for the draft, and send the text back
        try {
            String prompt = promptBuilder.buildPrompt(applicant.get(), job.get(), resumeText);
            return ResponseEntity.ok(coverLetterService.generateDraft(prompt));
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Could not generate a letter. Please try again.");
        }
    }

    // Turns the text in the cover letter box into a PDF file
    @PostMapping("/cover-letter/pdf")
    @ResponseBody
    public ResponseEntity<byte[]> pdf(@RequestParam("text") String text, HttpSession session) {
        if (session.getAttribute("loggedInUserEmail") == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (text == null || text.isBlank() || text.length() > MAX_LETTER_LENGTH) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        try {
             String email = (String) session.getAttribute("loggedInUserEmail");
            List<String> contact = userService.findByEmail(email).map(this::contactLines).orElse(List.of());
            byte[] pdf = pdfService.createPdf(text, contact);
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"cover-letter.pdf\"")
                    .body(pdf);
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }

    }   
    // The applicant's name and contact details, skipping anything that is empty
    private List<String> contactLines(User user) {
        List<String> lines = new ArrayList<>();
        String firstName = user.getFirstName() == null ? "" : user.getFirstName();
        String lastName = user.getLastName() == null ? "" : user.getLastName();
        String fullName = (firstName + " " + lastName).trim();

        if (!fullName.isEmpty()) lines.add(fullName);
        if (user.getEmail() != null && !user.getEmail().isBlank()) lines.add(user.getEmail());
        if (user.getPhoneNumber() != null && !user.getPhoneNumber().isBlank()) lines.add(user.getPhoneNumber());
        if (user.getAddress() != null && !user.getAddress().isBlank()) lines.add(user.getAddress());
        return lines;
    }
        private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}