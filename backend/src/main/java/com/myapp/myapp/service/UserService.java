package com.myapp.myapp.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.myapp.myapp.dto.AddressDTO;
import com.myapp.myapp.dto.UserReponse;
import com.myapp.myapp.model.User;
import com.myapp.myapp.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;

    public List<UserReponse> fetchAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::mapToUserReponse)
                .toList();
    }

    public void addUser(User user) {
        userRepository.save(user);
    }

    public UserReponse fetchUser(Long id) {
        return userRepository.findById(id)
                .map(this::mapToUserReponse)
                .orElse(null);
    }

    public UserReponse updateUser(Long id, User updatedUser) {
        User user = userRepository.findById(id).orElse(null);

        if (user == null) {
            return null;
        }

        user.setFirstName(updatedUser.getFirstName());
        user.setLastName(updatedUser.getLastName());
        user.setEmail(updatedUser.getEmail());
        user.setPhone(updatedUser.getPhone());

        return mapToUserReponse(userRepository.save(user));
    }

    private UserReponse mapToUserReponse(User user) {
        UserReponse response = new UserReponse();
        response.setId(user.getId());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setEmail(user.getEmail());
        response.setPhone(user.getPhone());
        response.setRole(user.getRole());

        if (user.getAddress() != null) {
            AddressDTO addressDTO = new AddressDTO();
            addressDTO.setId(user.getAddress().getId());
            addressDTO.setXa(user.getAddress().getXa());
            addressDTO.setCity(user.getAddress().getCity());
            addressDTO.setCountry(user.getAddress().getCountry());
            response.setAddress(addressDTO);
        }

        return response;
    }
}
