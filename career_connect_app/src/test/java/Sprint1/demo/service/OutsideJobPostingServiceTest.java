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

    private  void helperCreateUser(String email, int type){
        User user = new User();
        user.setEmail(email);
        user.setPhoneNumber("654561456214561");
        user.setPassword("4645656adsasdasd");
        user.setLastName("456456asasd");
        user.setFirstName("John");
        if (type==1) {
            user.setRole("SEEKER");
        }
        else {
            user.setRole("RECRUITER");
        }
        user.setAddress("mrBoom street");
        userRepository.save(user);
    }

    @Test
    public void creatingAOutsideJobPostingWithAnIllegalEmail() {
        String email = "dwho@gmail.com";
        helperCreateUser(email,1);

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
        helperCreateUser(email,1);

        OutsideJobPosting outsideJobPosting = helperOutsideJobPostingCreation();

        outsideJobPosting.setEmail(email);
        outsideJobPostingService.createOutsideJobPosting(outsideJobPosting, email);

        List<OutsideJobPosting> all = outsideJobPostingRepository.findAll();
        assertThat(all).hasSize(1);

        OutsideJobPosting saved = all.get(0);
        assertThat(saved.getEmail()).isEqualTo(email);
        assertThat(saved.getTitle()).isEqualTo("Software");
        assertThat(saved.getCompany()).isEqualTo("Google");
        assertThat(saved.getUrl()).isEqualTo("aaa.com");
        assertThat(saved.getAppliedDate()).isEqualTo(LocalDate.now());
        assertThat(saved.getState()).isEqualTo("closed");
    }


    @Test
    public void modifyOutsideJobPosting(){
        String email = "dwho@gmail.com";
        helperCreateUser(email,1);

        OutsideJobPosting outsideJobPosting = helperOutsideJobPostingCreation();
        outsideJobPostingService.createOutsideJobPosting(outsideJobPosting, email);
        Long id = outsideJobPosting.getId();
        outsideJobPostingService.updateState("Active", id, email);

        assertThat(outsideJobPostingRepository.getReferenceById(id).getState().equals("Active")).isTrue();

    }

    @Test
    public void deleteOutsideJobPosting(){
        String email = "dwho@gmail.com";
        helperCreateUser(email,1);

        OutsideJobPosting outsideJobPosting = helperOutsideJobPostingCreation();
        outsideJobPostingService.createOutsideJobPosting(outsideJobPosting, email);

        Long id = outsideJobPosting.getId();

        outsideJobPostingService.deleteOutsideJobPosting(id, email);
        assertThat(outsideJobPostingRepository.existsById(id)).isFalse();
    }


    @Test
    public void deletingOutsideJobPostingDoesNotAffectOthers(){
        String email = "dwho@gmail.com";
        helperCreateUser(email,1);
        String email1 = "other@gmail.com";
        helperCreateUser(email1,1);

        OutsideJobPosting outsideJobPosting = helperOutsideJobPostingCreation();
        outsideJobPostingService.createOutsideJobPosting(outsideJobPosting, email);
        OutsideJobPosting outsideJobPosting1 = helperOutsideJobPostingCreation();
        outsideJobPostingService.createOutsideJobPosting(outsideJobPosting1,email);
        OutsideJobPosting outsideJobPosting2 = helperOutsideJobPostingCreation();
        outsideJobPostingService.createOutsideJobPosting(outsideJobPosting2, email1);


        Long id = outsideJobPosting.getId();
        Long id1 = outsideJobPosting1.getId();
        Long id2 = outsideJobPosting2.getId();

        outsideJobPostingService.deleteOutsideJobPosting(id, email);
        assertThat(outsideJobPostingRepository.existsById(id)).isFalse();
        assertThat(outsideJobPostingRepository.existsById(id1)).isTrue();
        assertThat(outsideJobPostingRepository.existsById(id2)).isTrue();
    }

    @Test
    public void onlySeekerCanCreateOutsideJobPosting(){
        String email = "IAmRecruiter@gmail.com";
        helperCreateUser(email, 2);

        OutsideJobPosting outsideJobPosting = helperOutsideJobPostingCreation();


        assertThrows(IllegalArgumentException.class, () ->
                outsideJobPostingService.createOutsideJobPosting(outsideJobPosting, email));


        assertThat(outsideJobPostingRepository.findAll()).isEmpty();
    }




}
