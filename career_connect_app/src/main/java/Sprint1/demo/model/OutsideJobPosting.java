package Sprint1.demo.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;


@Entity
@Table(name = "outsideJobPosting")
public class OutsideJobPosting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String email;

    @NotBlank private String title;
    @NotBlank private String company;
    @NotBlank @Size(max = 2048) private String url;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @PastOrPresent private LocalDate appliedDate;

    @NotBlank String state;




    public String getState(){
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public long getId() {
        return id;
    }

    public LocalDate getAppliedDate() {
        return appliedDate;
    }

    public String getCompany() {
        return company;
    }

    public String getTitle() {
        return title;
    }

    public void setAppliedDate(LocalDate appliedDate) {
        this.appliedDate = appliedDate;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setUrl(String url) { this.url = url; }

    public String getUrl() { return url; }


}





