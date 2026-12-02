package Sprint1.demo.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "companies")
public class Company {
	private Long representativeUserId;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @NotBlank
    @Email
    @Column(nullable = false)
    private String contactEmail;

    private String website;

    @Column(length = 1000)
    private String description;

    // New company verification attributes

   

    private String registrationNumber;

    @Enumerated(EnumType.STRING)
    private VerificationStatus verificationStatus =
            VerificationStatus.UNVERIFIED;

    private LocalDateTime verifiedAt;

    public Company() {}

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    // New getters and setters

    
    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(
            String registrationNumber) {

        this.registrationNumber = registrationNumber;
    }

    public VerificationStatus getVerificationStatus() {
        return verificationStatus == null
                ? VerificationStatus.UNVERIFIED
                : verificationStatus;
    }

    public void setVerificationStatus(
            VerificationStatus verificationStatus) {

        this.verificationStatus = verificationStatus;
    }

    public LocalDateTime getVerifiedAt() {
        return verifiedAt;
    }
    public Long getRepresentativeUserId() {
        return representativeUserId;
    }

    public void setRepresentativeUserId(
            Long representativeUserId) {

        this.representativeUserId = representativeUserId;
    }
    public void setVerifiedAt(LocalDateTime verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public boolean isVerified() {
        return getVerificationStatus()
                == VerificationStatus.VERIFIED;
    }
}