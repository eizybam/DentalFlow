package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.controller.Dtos.UserDTO;
import mx.edu.utez.dentalflow.exception.BadRequestException;
import mx.edu.utez.dentalflow.exception.DuplicateResourceException;
import mx.edu.utez.dentalflow.exception.InactiveResourceException;
import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.model.role.Role;
import mx.edu.utez.dentalflow.model.user.User;
import mx.edu.utez.dentalflow.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

@Service
public class UserService {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleService roleService;

    public List<User> getAll(){
        return userRepository.findAll();
    }

    public User findById(Integer id){
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User with ID " + id + " does not exist."));
    }

    public User findActiveById(Integer id){
        User user = findById(id);
        if (!user.isActive()) {
            throw new InactiveResourceException("User with ID " + id + " is not active.");
        }
        return user;
    }

    @Transactional
    public User createUser(UserDTO userDTO){
        if (userDTO.getPassword() == null || userDTO.getPassword().isBlank()) {
            throw new BadRequestException("Password is mandatory.");
        }
        String email = userDTO.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("A user with email " + email + " already exists.");
        }

        Role role = roleService.findById(userDTO.getRoleId());

        User user = new User();
        user.setRole(role);
        user.setFirstName(userDTO.getFirstName().trim());
        user.setLastName(userDTO.getLastName().trim());
        user.setEmail(email);
        user.setPasswordHash(hashPassword(userDTO.getPassword()));
        user.setActive(userDTO.getActive() == null || userDTO.getActive());
        return userRepository.save(user);
    }

    @Transactional
    public User updateUser(Integer id, UserDTO userDTO){
        User user = findById(id);
        String email = userDTO.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailAndIdNot(email, id)) {
            throw new DuplicateResourceException("A user with email " + email + " already exists.");
        }

        user.setRole(roleService.findById(userDTO.getRoleId()));
        user.setFirstName(userDTO.getFirstName().trim());
        user.setLastName(userDTO.getLastName().trim());
        user.setEmail(email);
        if (userDTO.getPassword() != null && !userDTO.getPassword().isBlank()) {
            user.setPasswordHash(hashPassword(userDTO.getPassword()));
        }
        if (userDTO.getActive() != null) {
            user.setActive(userDTO.getActive());
        }
        return userRepository.save(user);
    }

    @Transactional
    public User changeStatus(Integer id, boolean active){
        User user = findById(id);
        user.setActive(active);
        return userRepository.save(user);
    }

    private String hashPassword(String password){
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm is not available.", e);
        }
    }
}
