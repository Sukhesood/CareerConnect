
package Sprint1.demo.controller;

import Sprint1.demo.model.*;
import Sprint1.demo.repository.UserRepository;
import Sprint1.demo.service.CompanyService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataIntegrityViolationException;

@Controller
@RequestMapping("/recruiter/company")
public class CompanyController {

    private final UserRepository userRepository;
    private final CompanyService companyService;

    public CompanyController(
            UserRepository userRepository,
            CompanyService companyService) {

        this.userRepository = userRepository;
        this.companyService = companyService;
    }

    // Only allow company profile fields from the form
    @InitBinder("company")
    public void initBinder(WebDataBinder binder) {

        binder.setAllowedFields(
                "name",
                "contactEmail",
                "website",
                "description"
        );
    }

    // Display company profile
    @GetMapping
    public String showCompany(
            HttpSession session,
            Model model) {

        String email = (String)
                session.getAttribute("loggedInUserEmail");

        if (email == null) {
            return "redirect:/login";
        }

        User recruiter = userRepository.findByEmail(email)
                .orElse(null);

        if (recruiter == null) {
            return "redirect:/login";
        }

        if (!"RECRUITER".equals(recruiter.getRole())) {
            return "redirect:/dashboard";
        }

        Company company = recruiter.getCompany();

        model.addAttribute(
                "company",
                company == null ? new Company() : company
        );
        
        model.addAttribute(
                "isCompanyRepresentative",
                company != null
                    && java.util.Objects.equals(
                            company.getRepresentativeUserId(),
                            recruiter.getId())
        );

        return "company-settings";
    }

    // Save company profile
    @PostMapping
    public String saveCompany(
            @Valid @ModelAttribute("company") Company company,
            BindingResult result,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        String email = (String)
                session.getAttribute("loggedInUserEmail");

        if (email == null) {
            return "redirect:/login";
        }

        if (result.hasErrors()) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Please enter valid company information."
            );

            return "redirect:/recruiter/company";
        }

        try {

            companyService.saveCompany(email, company);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Company information saved successfully."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage()
            );
        }

        return "redirect:/recruiter/company";
    }

    // Submit company verification request
    @PostMapping("/verify")
    public String requestVerification(
            @RequestParam String registrationNumber,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        String email = (String)
                session.getAttribute("loggedInUserEmail");

        if (email == null) {
            return "redirect:/login";
        }

        try {

            companyService.requestVerification(
                    email,
                    registrationNumber
            );

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Verification request submitted successfully."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Unable to save verification request."
            );
        }

        return "redirect:/recruiter/company";
    }}
