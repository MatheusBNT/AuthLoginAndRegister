package dev.matheus.authloginandregister.sevices;

import dev.matheus.authloginandregister.model.User;
import dev.matheus.authloginandregister.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public User findUserById(UUID uuid){
        return userRepository.findById(uuid).orElseThrow(()
                -> new RuntimeException("User not found!"));
    }

    public List<User> findAllUsers(){
        return userRepository.findAll();
    }

    public void updateUser(User user, UUID uuid){
        User oldUser = findUserById(uuid);
        User updatedUser = User.builder()
                .username(user.getUsername() != null ? user.getUsername() : oldUser.getUsername())
                .password(user.getPassword() != null ? user.getPassword() : oldUser.getPassword())
                .id(oldUser.getId())
                .build();
        userRepository.save(updatedUser);
    }
}
