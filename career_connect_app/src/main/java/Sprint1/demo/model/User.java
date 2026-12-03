 package Sprint1.demo.model;

 import jakarta.persistence.*;

 import jakarta.validation.constraints.Email;
 import jakarta.validation.constraints.NotBlank;
 import jakarta.validation.constraints.Pattern;
 import jakarta.validation.constraints.Size;
 import java.util.Objects;
 @Entity
 @Table(name = "users")
 public class User {

     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long id;

     @NotBlank(message = "First name is mandatory")
     private String firstName;

     @NotBlank(message = "Last name is mandatory")
     private String lastName;

     @NotBlank(message = "Phone number is mandatory")
     @Pattern(regexp = "^\\+?[0-9. ()-]{7,25}$", message = "Invalid phone number format")
     private String phoneNumber;

     @NotBlank(message = "Address is mandatory")
     private String address;

     @NotBlank(message = "Email is mandatory")
     @Email(message = "Invalid email format")
     @Column(unique = true)
     private String email;

     @NotBlank(message = "Password is mandatory")
     @Size(min = 6, message = "Password must be at least 6 characters long")
     private String password;

     private String role = "JOB_SEEKER"; // "JOB_SEEKER" or "RECRUITER"
     // Default Constructor
     public User() {
     }

     // Getters and Setters
     public Long getId() {
         return id;
     }

     public void setId(Long id) {
         this.id = id;
     }

     public String getFirstName() {
         return firstName;
     }

     public void setFirstName(String firstName) {
         this.firstName = firstName;
     }

     public String getLastName() {
         return lastName;
     }

     public void setLastName(String lastName) {
         this.lastName = lastName;
     }

     public String getPhoneNumber() {
         return phoneNumber;
     }

     public void setPhoneNumber(String phoneNumber) {
         this.phoneNumber = phoneNumber;
     }

    public String getAddress() {
         return address;
     }

     public void setAddress(String address) {
         this.address = address;
     }

     public String getEmail() {
         return email;
     }

     public void setEmail(String email) {
         this.email = email;
     }

     public String getPassword() {
         return password;
     }

     public void setPassword(String password) {
         this.password = password;
     }

     public String getRole() {
         return role;
     }

     public void setRole(String role) {
         this.role = role;
     }
     private String resumeFilename;

     private String resumeContentType;

     @Lob
     @Column(columnDefinition = "LONGBLOB")
     private byte[] resumeData;

     public String getResumeFilename() {
         return resumeFilename;
     }

     public void setResumeFilename(String resumeFilename) {
         this.resumeFilename = resumeFilename;
     }

     public String getResumeContentType() {
         return resumeContentType;
     }

     public void setResumeContentType(String resumeContentType) {
         this.resumeContentType = resumeContentType;
     }

     public byte[] getResumeData() {
         return resumeData;
     }

     public void setResumeData(byte[] resumeData) {
         this.resumeData = resumeData;
     }
 
 
     @ManyToOne(fetch = FetchType.LAZY)
     @JoinColumn(name = "company_id")
     private Company company;

     public Company getCompany() {
         return company;
     }

     public void setCompany(Company company) {

    	    if (this.company == null
    	            || company == null
    	            || !Objects.equals(
    	                    this.company.getId(),
    	                    company.getId())) {

    	        this.companyMembershipApproved = false;
    	    }

    	    this.company = company;
    	}

public boolean isRecruiterVerified() {

    if (!"RECRUITER".equals(getRole())
            || company == null
            || !company.isVerified()) {

        return false;
    }

    boolean isRepresentative =
            getId() != null
            && Objects.equals(
                    company.getRepresentativeUserId(),
                    getId());

    return isRepresentative
            || isCompanyMembershipApproved();
}
private Boolean companyMembershipApproved = false;

public boolean isCompanyMembershipApproved() {

    return Boolean.TRUE.equals(
            companyMembershipApproved);
}

public void setCompanyMembershipApproved(
        boolean approved) {

    this.companyMembershipApproved = approved;
}

 }