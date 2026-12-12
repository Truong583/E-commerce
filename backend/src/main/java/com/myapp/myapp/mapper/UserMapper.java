package com.myapp.myapp.mapper;

import org.springframework.stereotype.Component;

import com.myapp.myapp.dto.AddressDTO;
import com.myapp.myapp.dto.UserResponse;
import com.myapp.myapp.model.Address;
import com.myapp.myapp.model.User;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        UserResponse response = new UserResponse();
        response.setId(user.getId());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setEmail(user.getEmail());
        response.setPhone(user.getPhone());
        response.setRole(user.getRole());

        if (user.getAddress() != null) {
            response.setAddress(toAddressDTO(user.getAddress()));
        }

        return response;
    }

    private AddressDTO toAddressDTO(Address address) {
        AddressDTO addressDTO = new AddressDTO();
        addressDTO.setId(address.getId());
        addressDTO.setXa(address.getXa());
        addressDTO.setCity(address.getCity());
        addressDTO.setCountry(address.getCountry());
        return addressDTO;
    }
}

