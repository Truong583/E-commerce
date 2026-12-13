package com.myapp.myapp.service;

import java.util.List;
import java.util.Map;

import com.myapp.myapp.dto.AddressRequest;
import com.myapp.myapp.dto.AddressResponse;
import com.myapp.myapp.exception.ResourceNotFoundException;
import com.myapp.myapp.exception.UnauthorizedException;
import com.myapp.myapp.mapper.AddressMapper;
import com.myapp.myapp.model.Address;
import com.myapp.myapp.model.User;
import com.myapp.myapp.repository.AddressRepository;
import com.myapp.myapp.repository.UserRepository;
import com.myapp.myapp.security.AuthenticatedUser;
import com.myapp.myapp.security.OwnershipGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final AddressMapper addressMapper;
    private final OwnershipGuard ownershipGuard;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<AddressResponse> getMyAddresses(AuthenticatedUser currentUser) {
        Long userId = requireActorId(currentUser);
        return addressRepository.findByUserIdOrderByDefaultAddressDescCreatedAtDesc(userId)
                .stream()
                .map(addressMapper::toResponse)
                .toList();
    }

    @Transactional
    public AddressResponse createMyAddress(AuthenticatedUser currentUser, AddressRequest request) {
        Long userId = requireActorId(currentUser);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User không tồn tại"));

        if (request.isDefault()) {
            List<Address> existingAddresses =
                    addressRepository.findByUserIdOrderByDefaultAddressDescCreatedAtDesc(userId);
            existingAddresses.stream()
                    .filter(Address::isDefaultAddress)
                    .forEach(addr -> addr.setDefaultAddress(false));
            addressRepository.saveAll(existingAddresses);
        }

        Address address = new Address();
        address.setUser(user);
        addressMapper.copyFromRequest(address, request);
        return addressMapper.toResponse(addressRepository.save(address));
    }

    @Transactional(readOnly = true)
    public AddressResponse getAddressById(AuthenticatedUser currentUser, Long addressId) {
        Address address = findAddressOrThrow(addressId);
        ownershipGuard.requireOwnerOrAdmin(
                currentUser,
                address.getUser().getId(),
                "Bạn không có quyền truy cập địa chỉ này");
        return addressMapper.toResponse(address);
    }

    @Transactional
    public void deleteAddress(AuthenticatedUser currentUser, Long addressId) {
        Address address = findAddressOrThrow(addressId);
        Long ownerUserId = address.getUser().getId();
        ownershipGuard.requireOwnerOrAdmin(
                currentUser,
                ownerUserId,
                "Bạn không có quyền xóa địa chỉ này");
        addressRepository.delete(address);
        auditLogService.record(
                currentUser != null ? currentUser.getId() : null,
                "ADDRESS_DELETED",
                "ADDRESS",
                addressId.toString(),
                Map.of("ownerUserId", ownerUserId));
    }

    private Long requireActorId(AuthenticatedUser currentUser) {
        if (currentUser == null) {
            throw new UnauthorizedException("Vui lòng đăng nhập để tiếp tục");
        }
        return currentUser.getId();
    }

    private Address findAddressOrThrow(Long addressId) {
        return addressRepository.findById(addressId)
                .orElseThrow(() -> new ResourceNotFoundException("Địa chỉ không tồn tại"));
    }
}

