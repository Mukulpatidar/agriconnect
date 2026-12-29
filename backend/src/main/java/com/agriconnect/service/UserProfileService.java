package com.agriconnect.service;

import com.agriconnect.dto.Dtos.PasswordChangeRequest;
import com.agriconnect.dto.Dtos.ProfileUpdateRequest;
import com.agriconnect.dto.Dtos.UserResponse;
import com.agriconnect.entity.ContactVisibility;
import com.agriconnect.entity.Role;
import com.agriconnect.entity.User;
import com.agriconnect.exception.ApiException;
import com.agriconnect.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserProfileService {
    private final UserRepository users;
    private final CurrentUserService current;
    private final PasswordEncoder passwordEncoder;

    public UserProfileService(UserRepository users, CurrentUserService current, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.current = current;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserResponse myProfile() {
        return UserResponse.from(current.require());
    }

    @Transactional
    public UserResponse updateMyProfile(ProfileUpdateRequest request) {
        User user = current.require();
        if (user.getRole() == Role.BUYER
                && (isBlank(request.businessName()) || isBlank(request.businessLocation()))) {
            throw ApiException.badRequest("Business name and business location are required for buyers");
        }

        if (!user.getMobile().equals(request.mobile())) {
            user.setPhoneVerified(false);
        }
        user.setName(request.name().trim());
        user.setMobile(request.mobile());
        user.setVillage(trimToNull(request.village()));
        user.setDistrict(request.district().trim());
        user.setState(trimToNull(request.state()));
        user.setPreferredLanguage(request.preferredLanguage().trim());
        user.setContactVisibility(request.contactSharing()
                ? ContactVisibility.ON_CONTACT : ContactVisibility.HIDDEN);

        if (user.getRole() == Role.BUYER) {
            user.setBusinessName(request.businessName().trim());
            user.setBusinessLocation(request.businessLocation().trim());
            user.setCropsPurchased(trimToNull(request.cropsPurchased()));
        } else if (user.getRole() == Role.TRANSPORT_PROVIDER) {
            user.setServiceAreas(trimToNull(request.serviceAreas()));
            user.setVehicleTypes(trimToNull(request.vehicleTypes()));
        }
        return UserResponse.from(users.save(user));
    }

    @Transactional
    public void changePassword(PasswordChangeRequest request) {
        User user = current.require();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        users.save(user);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String trimToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }
}
