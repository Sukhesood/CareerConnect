package Sprint1.demo.controller;

import Sprint1.demo.model.User;
import Sprint1.demo.repository.UserRepository;
import Sprint1.demo.service.CompanyJoinRequestService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.UUID;

@Controller
@RequestMapping("/recruiter/company/join")
public class CompanyJoinRequestController {

    private final CompanyJoinRequestService joinRequestService;
    private final UserRepository userRepository;

    public CompanyJoinRequestController(
            CompanyJoinRequestService joinRequestService,
            UserRepository userRepository) {

        this.joinRequestService = joinRequestService;
        this.userRepository = userRepository;
    }

    // Display verified companies
    @GetMapping
    public String showJoinCompany(
            HttpSession session,
            Model model) {

        String email = (String) session.getAttribute(
                "loggedInUserEmail");

        if (email == null) {
            return "redirect:/login";
        }

        User recruiter = userRepository
                .findByEmail(email)
                .orElse(null);

        if (recruiter == null) {
            return "redirect:/login";
        }

        if (!"RECRUITER".equals(recruiter.getRole())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN);
        }

        model.addAttribute(
                "companies",
                joinRequestService.getVerifiedCompanies());

        model.addAttribute(
                "myRequests",
                joinRequestService.getMyRequests(email));

        model.addAttribute(
                "hasCompany",
                recruiter.getCompany() != null);

        // Generate security token
        String csrfToken = (String) session.getAttribute(
                "joinCompanyCsrfToken");

        if (csrfToken == null) {

            csrfToken = UUID.randomUUID().toString();

            session.setAttribute(
                    "joinCompanyCsrfToken", csrfToken);
        }

        model.addAttribute(
                "csrfToken", csrfToken);

        return "join-company";
    }
    @GetMapping("/manage")
    public String manageRecruiters(
            HttpSession session,
            Model model) {

        String email = (String) session.getAttribute(
                "loggedInUserEmail");

        if (email == null) {
            return "redirect:/login";
        }

        model.addAttribute(
                "requests",
                joinRequestService.getPendingRequests(email));

        String csrfToken = (String) session.getAttribute(
                "joinCompanyCsrfToken");

        if (csrfToken == null) {

            csrfToken = UUID.randomUUID().toString();

            session.setAttribute(
                    "joinCompanyCsrfToken", csrfToken);
        }

        model.addAttribute("csrfToken", csrfToken);

        return "company-join-requests";
    }
    @PostMapping("/manage/{requestId}")
    public String reviewRequest(
            @PathVariable("requestId") Long requestId,
            @RequestParam("decision") String decision,
            @RequestParam("csrfToken") String csrfToken,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        String email = (String) session.getAttribute(
                "loggedInUserEmail");

        if (email == null) {
            return "redirect:/login";
        }

        String expectedToken =
                (String) session.getAttribute(
                        "joinCompanyCsrfToken");

        if (expectedToken == null
                || !expectedToken.equals(csrfToken)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid security token.");
        }

        try {

            if (!"approve".equals(decision)
                    && !"reject".equals(decision)) {

                throw new IllegalArgumentException(
                        "Invalid decision.");
            }

            boolean approved = "approve".equals(decision);

            joinRequestService.reviewRequest(
                    email, requestId, approved);

            redirectAttributes.addFlashAttribute(
                    "success",
                    approved
                        ? "Recruiter approved successfully."
                        : "Recruiter request rejected.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());
        }

        return "redirect:/recruiter/company/join/manage";
    }
    // Submit join request
    @PostMapping("/request")
    public String requestToJoin(
            @RequestParam("companyId") Long companyId,
            @RequestParam("csrfToken") String csrfToken,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        String email = (String) session.getAttribute(
                "loggedInUserEmail");

        if (email == null) {
            return "redirect:/login";
        }

        String expectedToken =
                (String) session.getAttribute(
                        "joinCompanyCsrfToken");

        if (expectedToken == null
                || !expectedToken.equals(csrfToken)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid security token.");
        }

        try {

            joinRequestService.requestToJoin(
                    email, companyId);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Company join request submitted successfully.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());

        } catch (DataIntegrityViolationException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Unable to submit request. Please refresh.");
        }

        return "redirect:/recruiter/company/join";
    }
}