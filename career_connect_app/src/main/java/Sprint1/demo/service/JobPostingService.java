
package Sprint1.demo.service;

import Sprint1.demo.model.*;
import Sprint1.demo.repository.*;

import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Objects;
@Service
public class JobPostingService {

    private final UserRepository userRepository;
    private final JobRepository jobRepository;
    private final JobApplicationRepository jobApplicationRepository;

    // Constructor Injection
    public JobPostingService(
            UserRepository userRepository,
            JobRepository jobRepository,
            JobApplicationRepository jobApplicationRepository) {

        this.userRepository = userRepository;
        this.jobRepository = jobRepository;
        this.jobApplicationRepository = jobApplicationRepository;
    }

    // ==================================================
    // CREATE JOB POSTING
    // ==================================================

    @Transactional
    public JobListing createJobListing(
            JobListingForm form,
            String identifyingEmail) {

        // Verify recruiter and company
        User user = requireVerifiedRecruiter(
                identifyingEmail);

        Company company = user.getCompany();

        JobListing job = new JobListing();

        job.setTitle(form.getTitle());
        job.setJobType(form.getJobType());
        job.setLocation(form.getLocation());
        job.setWorkMode(form.getWorkMode());
        job.setDescription(form.getDescription());
        job.setRequirement(form.getRequirement());
        job.setSkills(form.getSkills());
        job.setSalaryMin(form.getSalaryMin());
        job.setSalaryMax(form.getSalaryMax());
        job.setSalaryPeriod(form.getSalaryPeriod());
        job.setApplyUrl(form.getApplyUrl());

        job.setCoverLetterRequired(
                form.isCoverLetterRequired());

        job.setDeadline(form.getDeadline());

        // Associate authenticated recruiter
        job.setRecruiter(user);

        // Associate verified company
        job.setCompany(company);

        // Use official company name from database
        job.setCompanyName(company.getName());

        return jobRepository.save(job);
    }

    // ==================================================
    // GET JOB POSTINGS CREATED BY RECRUITER
    // ==================================================

    public List<JobListing> getJobListingsForRecruiter(
            String recruiterEmail) {

        if (recruiterEmail == null) {
            return List.of();
        }

        return jobRepository
                .findByRecruiter_EmailAndDeletedFalseOrderByPostedDateDescIdDesc(
                        recruiterEmail);
    }

    // ==================================================
    // GET AVAILABLE JOB POSTINGS FOR JOB SEEKERS
    // ==================================================

    public List<JobListing> getAvailableJobListings(
            String applicantEmail) {

        if (applicantEmail == null) {
            return List.of();
        }

        return jobRepository
                .findAvailableForApplicant(applicantEmail)
                .stream()
                .filter(job -> job.getDeadline() == null || !job.getDeadline().isBefore(LocalDate.now()))
                .toList();
    }

    // ==================================================
    // GET A SINGLE JOB POSTING
    // ==================================================

    public Optional<JobListing> getJobListing(Long jobId) {

        return jobRepository.findByIdAndDeletedFalse(jobId)
                .filter(job -> job.getDeadline() == null || !job.getDeadline().isBefore(LocalDate.now()));
    }


    // ==================================================
    // GET JOB POSTING OWNED BY RECRUITER
    // ==================================================

    public Optional<JobListing> getOwnedJobListing(
            Long jobId,
            String recruiterEmail) {

        if (jobId == null || recruiterEmail == null) {
            return Optional.empty();
        }
        return jobRepository.findByIdAndRecruiter_EmailAndDeletedFalse(jobId, recruiterEmail);
    }

    // ==================================================
    // CONVERT JOB LISTING TO EDIT FORM
    // ==================================================

    public JobListingForm toForm(JobListing job) {

        JobListingForm form = new JobListingForm();

        form.setTitle(job.getTitle());
        form.setCompanyName(job.getCompanyName());
        form.setLocation(job.getLocation());
        form.setWorkMode(job.getWorkMode());
        form.setJobType(job.getJobType());
        form.setDescription(job.getDescription());
        form.setRequirement(job.getRequirement());
        form.setSkills(job.getSkills());
        form.setSalaryMin(job.getSalaryMin());
        form.setSalaryMax(job.getSalaryMax());
        form.setSalaryPeriod(job.getSalaryPeriod());
        form.setApplyUrl(job.getApplyUrl());
        form.setCoverLetterRequired(job.isCoverLetterRequired());
        form.setDeadline(job.getDeadline());

        return form;
    }

    // ==================================================
    // UPDATE AN EXISTING JOB POSTING
    // ==================================================


@Transactional
public JobListing updateJobListing(
        Long jobId,
        JobListingForm form,
        String recruiterEmail) {

    // Verify authenticated recruiter
    User recruiter =
            requireVerifiedRecruiter(recruiterEmail);

    // Verify ownership of job posting
    JobListing job = jobRepository
            .findByIdAndRecruiter_EmailAndDeletedFalse(
                    jobId, recruiterEmail)
            .orElseThrow(() ->
                new IllegalArgumentException(
                        "Job posting not found."));

    Company company = recruiter.getCompany();

    // Prevent changing the original company
    if (job.getCompany() == null
            || !Objects.equals(
                    job.getCompany().getId(),
                    company.getId())) {

        throw new IllegalArgumentException(
                "This job does not belong to your "
                + "current verified company.");
    }

    // Update job information
    job.setTitle(form.getTitle());
    job.setLocation(form.getLocation());
    job.setWorkMode(form.getWorkMode());
    job.setJobType(form.getJobType());
    job.setDescription(form.getDescription());
    job.setRequirement(form.getRequirement());
    job.setSkills(form.getSkills());
    job.setSalaryMin(form.getSalaryMin());
    job.setSalaryMax(form.getSalaryMax());
    job.setSalaryPeriod(form.getSalaryPeriod());
    job.setApplyUrl(form.getApplyUrl());

    job.setCoverLetterRequired(
            form.isCoverLetterRequired());

    job.setDeadline(form.getDeadline());

    // Preserve official company identity
    job.setCompanyName(company.getName());

    return jobRepository.save(job);
}


    // ==================================================
    // DELETE / ARCHIVE JOB POSTING
    // ==================================================

    @Transactional
    public void deleteJobListing(JobListing job) {

        // Find applications submitted for this job
        List<JobApplication> applications =
                jobApplicationRepository
                        .findByJobListing_Id(job.getId());

        // Reject all applications
        for (JobApplication application : applications) {

            application.setStatus("Rejected");
        }

        // Save updated application statuses
        jobApplicationRepository.saveAll(applications);

        // Soft delete the job
        job.setDeleted(true);

        jobRepository.save(job);
    }

private User requireVerifiedRecruiter(String email) {

    if (email == null) {

        throw new IllegalArgumentException(
                "Please log in first.");
    }

    User recruiter = userRepository.findByEmail(email)
            .orElseThrow(() ->
                new IllegalArgumentException(
                        "Recruiter not found."));

    if (!"RECRUITER".equals(recruiter.getRole())) {

        throw new IllegalArgumentException(
                "Only recruiters can publish jobs.");
    }

    Company company = recruiter.getCompany();

    if (company == null) {

        throw new IllegalArgumentException(
                "Please register or join a company first.");
    }

    if (!company.isVerified()) {

        throw new IllegalArgumentException(
                "Your company must be verified "
                + "before publishing jobs.");
    }

    if (!recruiter.isRecruiterVerified()) {

        throw new IllegalArgumentException(
                "Your company membership must be approved "
                + "before publishing jobs.");
    }
    return recruiter;
}


@Transactional
public String getVerifiedCompanyName(String email) {

    return requireVerifiedRecruiter(email)
            .getCompany().getName();
}


@Transactional
public boolean canPublishJobs(String email) {

    try {

        requireVerifiedRecruiter(email);
        return true;

    } catch (IllegalArgumentException e) {

        return false;
    }
}

}

