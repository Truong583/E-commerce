package com.myapp.myapp.mapper;

import com.myapp.myapp.dto.AddressRequest;
import com.myapp.myapp.dto.AddressResponse;
import com.myapp.myapp.model.Address;
import org.springframework.stereotype.Component;

@Component
public class AddressMapper {

    public void copyFromRequest(Address address, AddressRequest request) {
        address.setFullName(request.fullName().trim());
        address.setStreet(request.street().trim());
        address.setCity(request.city().trim());
        address.setPostalCode(request.postalCode().trim());
        address.setCountry(request.country().trim());
        address.setDefaultAddress(request.isDefault());
    }

    public AddressResponse toResponse(Address address) {
        return new AddressResponse(
                address.getId(),
                address.getUser().getId(),
                address.getFullName(),
                address.getStreet(),
                address.getCity(),
                address.getPostalCode(),
                address.getCountry(),
                address.isDefaultAddress(),
                address.getCreatedAt());
    }
}

