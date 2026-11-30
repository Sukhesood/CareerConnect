package Sprint1.demo.service;


import Sprint1.demo.model.OutsideJobPosting;
import Sprint1.demo.model.User;
import Sprint1.demo.repository.OutsideJobPostingRepository;
import Sprint1.demo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;


@Import(OutsideJobPostingService.class)
@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
public class OutsideJobPostingServiceTest {

    @Autowired OutsideJobPostingRepository outsideJobPostingRepository;
    @Autowired  UserRepository userRepository;
    @Autowired OutsideJobPostingService outsideJobPostingService;


    private OutsideJobPosting helperOutsideJobPostingCreation(){
        OutsideJobPosting outsideJobPosting = new OutsideJobPosting();

        outsideJobPosting.setState("closed");
        outsideJobPosting.setAppliedDate(LocalDate.now());
        outsideJobPosting.setCompany("Google");
        outsideJobPosting.setTitle("Software");
        outsideJobPosting.setUrl("aaa.com");

        return outsideJobPosting;
    }

    private  void helperCreateUser(String email){
        User user = new User();
        user.setEmail(email);
        user.setPhoneNumber("654561456214561");
        user.setPassword("4645656adsasdasd");
        user.setLastName("456456asasd");
        user.setFirstName("John");
        user.setRole("SEEKER");
        user.setAddress("mrBoom street");
        userRepository.save(user);
    }

    @Test
    public void creatingAOutsideJobPostingWithAnIllegalEmail() {
        String email = "dwho@gmail.com";
        helperCreateUser(email);

        OutsideJobPosting outsideJobPosting = helperOutsideJobPostingCreation();
        outsideJobPosting.setEmail(email);

        assertThrows(IllegalArgumentException.class, () ->
                outsideJobPostingService.createOutsideJobPosting(outsideJobPosting, "Incorrectemail@gmail.com")
        );

        assertThat(outsideJobPostingRepository.findAll()).isEmpty();
    }


    @Test
    public void creatingAOutsideJobPosting(){
        String email = "dwho@gmail.com";
        helperCreateUser(email);

        OutsideJobPosting outsideJobPosting = helperOutsideJobPostingCreation();

        outsideJobPosting.setEmail(email);
        outsideJobPostingService.createOutsideJobPosting(outsideJobPosting, email);

        assertThat(outsideJobPostingRepository.findAll().contains(outsideJobPosting));
    }


    @Test
    public void modifyOutsideJobPosting(){
        String email = "dwho@gmail.com";
        helperCreateUser(email);

        OutsideJobPosting outsideJobPosting = helperOutsideJobPostingCreation();
        outsideJobPostingService.createOutsideJobPosting(outsideJobPosting, email);
        Long id = outsideJobPosting.getId();
        outsideJobPostingService.updateState("Active", id, email);

        assertThat(outsideJobPostingRepository.getReferenceById(id).getState().equals("Active"));

    }

    @Test
    public void deleteOutsideJobPosting(){
        String email = "dwho@gmail.com";
        helperCreateUser(email);


        OutsideJobPosting outsideJobPosting = helperOutsideJobPostingCreation();
        outsideJobPostingService.createOutsideJobPosting(outsideJobPosting, email);

        Long id = outsideJobPosting.getId();

        outsideJobPostingService.deleteOutsideJobPosting(id, email);
        assertThat(outsideJobPostingRepository.existsById(id));
    }




}
