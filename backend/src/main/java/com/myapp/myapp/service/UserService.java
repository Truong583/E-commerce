package com.myapp.myapp.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.myapp.myapp.dto.AddressDTO;
import com.myapp.myapp.dto.UserResponse;
import com.myapp.myapp.dto.UserUpsertRequest;
import com.myapp.myapp.mapper.UserMapper;
import com.myapp.myapp.model.Address;
import com.myapp.myapp.model.User;
import com.myapp.myapp.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public List<UserResponse> fetchAllUsers() {
        return userRepository.findAll().stream()
                .map(userMapper::toResponse)
                .toList();
    }

    public void addUser(UserUpsertRequest request) {
        User user = new User();
        copyEditableFields(user, request);
        userRepository.save(user);
    }

    public UserResponse fetchUser(Long id) {
        return userRepository.findById(id)
                .map(userMapper::toResponse)
                .orElse(null);
    }

    public UserResponse updateUser(Long id, UserUpsertRequest request) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return null;
        }

        copyEditableFields(user, request);
        return userMapper.toResponse(userRepository.save(user));
    }

    private void copyEditableFields(User user, UserUpsertRequest request) {
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());

        AddressDTO addressDto = request.getAddress();
        if (addressDto != null) {
            Address address = user.getAddress() != null ? user.getAddress() : new Address();
            address.setXa(addressDto.getXa());
            address.setCity(addressDto.getCity());
            address.setCountry(addressDto.getCountry());
            user.setAddress(address);
        }
    }
}
