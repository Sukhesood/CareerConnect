package Sprint1.demo.service;

import Sprint1.demo.model.OutsideJobPosting;
import Sprint1.demo.model.User;
import Sprint1.demo.repository.OutsideJobPostingRepository;
import Sprint1.demo.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class OutsideJobPostingService {

    private final OutsideJobPostingRepository repository;
    private final UserRepository userRepository;

    public OutsideJobPostingService(
            UserRepository userRepository,
            OutsideJobPostingRepository repository) {

        this.userRepository = userRepository;
        this.repository = repository;
    }



    public void createOutsideJobPosting(OutsideJobPosting outsideJobPosting, String identifyingEmail) {

        User user = userRepository.findByEmail(identifyingEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found"));

        if ("RECRUITER".equals(user.getRole())) {
            throw new IllegalArgumentException(
                    "Only seeker can create outside job posting reference");
        }

        outsideJobPosting.setEmail(identifyingEmail);

        repository.save(outsideJobPosting);
    }

    @Transactional
    public void deleteOutsideJobPosting(Long id, String userEmail){
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found"));
        if ("RECRUITER".equals(user.getRole())) {
            throw new IllegalArgumentException(
                    "Only seeker can create outside job posting reference");
        }
        OutsideJobPosting outsideJobPosting= repository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "posting not found"));
        if (!user.getEmail().equals(outsideJobPosting.getEmail())) {
            return;
        }

        repository.delete(outsideJobPosting);
    }

    @Transactional
    public void updateState(String state, Long id, String email ){
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found"));
        if ("RECRUITER".equals(user.getRole())) {
            throw new IllegalArgumentException(
                    "Only seeker can create outside job posting reference");
        }
        OutsideJobPosting outsideJobPosting= repository.findById(id)
                .orElseThrow(() ->
                     new IllegalArgumentException(
                            "posting not found"));
        if (!user.getEmail().equals(outsideJobPosting.getEmail())) {
            return;
        }
        outsideJobPosting.setState(state);
        repository.save(outsideJobPosting);

    }




}
