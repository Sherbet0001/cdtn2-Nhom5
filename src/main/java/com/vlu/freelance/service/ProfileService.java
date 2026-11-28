package com.vlu.freelance.service;

import com.vlu.freelance.dto.ProfileResponse;
import com.vlu.freelance.dto.ProfileUpdateRequest;
import com.vlu.freelance.entity.Profile;
import com.vlu.freelance.exception.ResourceNotFoundException;
import com.vlu.freelance.repository.LocationRepository;
import com.vlu.freelance.repository.ProfileRepository;
import com.vlu.freelance.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LocationRepository locationRepository;

    /**
     * FR-11, FR-20: Xem hồ sơ chi tiết của người dùng (Sinh viên hoặc Nhà tuyển dụng)
     */
    public ProfileResponse getProfileByUserId(Long userId) {
        Profile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ người dùng với ID: " + userId));
        return mapToResponse(profile);
    }

    /**
     * FR-05, FR-16: Cập nhật hồ sơ cá nhân (Sinh viên) hoặc hồ sơ doanh nghiệp (Nhà tuyển dụng)
     */
    @Transactional
    public ProfileResponse updateMyProfile(Long userId, ProfileUpdateRequest request) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("Không tìm thấy tài khoản với ID: " + userId);
        }

        Profile profile = profileRepository.findByUserId(userId)
                .orElseGet(() -> {
                    Profile p = new Profile();
                    p.setUserId(userId);
                    return p;
                });

        profile.setFullName(request.getFullName().trim());
        profile.setPhone(request.getPhone());
        profile.setLocationId(request.getLocationId());
        profile.setBio(request.getBio());
        profile.setSchool(request.getSchool());
        profile.setMajor(request.getMajor());
        profile.setCvContent(request.getCvContent());
        profile.setCompanyName(request.getCompanyName());

        Profile saved = profileRepository.save(profile);
        return mapToResponse(saved);
    }

    private ProfileResponse mapToResponse(Profile profile) {
        ProfileResponse res = ProfileResponse.fromEntity(profile);
        userRepository.findById(profile.getUserId()).ifPresent(u -> {
            res.setEmail(u.getEmail());
            res.setRole(u.getRole());
        });
        if (profile.getLocationId() != null) {
            locationRepository.findById(profile.getLocationId())
                    .ifPresent(loc -> res.setLocation(loc.getFormattedLocation()));
        }
        return res;
    }
}
