
package Sprint1.demo.controller;

import Sprint1.demo.service.AdminService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.UUID;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {

        this.adminService = adminService;
    }

    // Administrator dashboard
    @GetMapping("/companies")
    public String showCompanies(
            HttpSession session,
            Model model) {

        String email = (String) session.getAttribute(
                "loggedInUserEmail");

        if (email == null) {
            return "redirect:/login";
        }

        AdminService.Dashboard dashboard =
                adminService.getDashboard(email);

        model.addAttribute(
                "pendingCompanies", dashboard.pending());

        model.addAttribute(
                "pendingCount", dashboard.pending().size());

        model.addAttribute(
                "verifiedCount", dashboard.verified());

        model.addAttribute(
                "rejectedCount", dashboard.rejected());

        // Create a security token for administrator forms
        String token = (String) session.getAttribute(
                "adminCsrfToken");

        if (token == null) {

            token = UUID.randomUUID().toString();

            session.setAttribute(
                    "adminCsrfToken", token);
        }

        model.addAttribute("adminCsrfToken", token);

        return "admin-companies";
    }

    // Approve company
    @PostMapping("/companies/{id}/approve")
    public String approveCompany(
            @PathVariable("id") Long id,
            @RequestParam("csrfToken") String csrfToken,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        String email = (String) session.getAttribute(
                "loggedInUserEmail");

        validateRequest(email, csrfToken, session);

        try {

            adminService.approveCompany(email, id);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Company verified successfully.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());
        }

        return "redirect:/admin/companies";
    }

    // Reject company
    @PostMapping("/companies/{id}/reject")
    public String rejectCompany(
            @PathVariable("id") Long id,
            @RequestParam("csrfToken") String csrfToken,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        String email = (String) session.getAttribute(
                "loggedInUserEmail");

        validateRequest(email, csrfToken, session);

        try {

            adminService.rejectCompany(email, id);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Company verification rejected.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());
        }

        return "redirect:/admin/companies";
    }

    // Protect administrator actions
    private void validateRequest(
            String email,
            String csrfToken,
            HttpSession session) {

        if (!adminService.isAdmin(email)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Administrator access required.");
        }

        String expectedToken = (String)
                session.getAttribute("adminCsrfToken");

        if (expectedToken == null
                || !expectedToken.equals(csrfToken)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid security token.");
        }
    }
}
