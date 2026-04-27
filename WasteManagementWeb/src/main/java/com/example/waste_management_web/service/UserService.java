package com.example.waste_management_web.service;

import com.example.waste_management_web.entity.User;
import com.example.waste_management_web.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PostConstruct
    public void init() {
        // Create default users if they don't exist
        if (userRepository.findByUsername("admin").isEmpty()) {
            userRepository.save(new User("admin", "admin", "ADMIN"));
        }
        if (userRepository.findByUsername("user").isEmpty()) {
            userRepository.save(new User("user", "user", "USER"));
        }
    }

    public Optional<User> authenticate(String username, String password) {
        Optional<User> user = userRepository.findByUsername(username);
        if (user.isPresent() && user.get().getPassword().equals(password)) {
            return user;
        }
        return Optional.empty();
    }

    public boolean registerUser(String username, String password) {
        if (userRepository.findByUsername(username).isPresent()) {
            return false; // User already exists
        }
        userRepository.save(new User(username, password, "USER"));
        return true;
    }
}
