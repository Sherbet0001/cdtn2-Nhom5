package com.vlu.freelance.service;

import com.vlu.freelance.dto.JobResponse;
import com.vlu.freelance.dto.ReviewResponse;
import com.vlu.freelance.entity.Job;
import com.vlu.freelance.entity.Profile;
import com.vlu.freelance.entity.Review;
import com.vlu.freelance.entity.User;
import com.vlu.freelance.exception.BusinessRuleException;
import com.vlu.freelance.exception.ResourceNotFoundException;
import com.vlu.freelance.repository.ApplicationRepository;
import com.vlu.freelance.repository.JobRepository;
import com.vlu.freelance.repository.ProfileRepository;
import com.vlu.freelance.repository.ReviewRepository;
import com.vlu.freelance.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class AdminService {

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private JobService jobService;

    @Autowired
    private ReviewService reviewService;

    /**
     * FR-25: Admin xem danh sách tài khoản người dùng (SV, NTD, Admin)
     */
    public Page<Map<String, Object>> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(user -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", user.getId());
            item.put("email", user.getEmail());
            item.put("role", user.getRole());
            item.put("status", user.getStatus());
            item.put("createdAt", user.getCreatedAt());
            String fullName = profileRepository.findByUserId(user.getId())
                    .map(Profile::getFullName)
                    .orElse(user.getEmail());
            item.put("fullName", fullName);
            return item;
        });
    }

    /**
     * FR-26: Admin khóa (LOCKED) hoặc mở khóa (ACTIVE) tài khoản người dùng
     */
    @Transactional
    public Map<String, Object> updateUserStatus(Long userId, String status) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với ID: " + userId));

        String newStatus = status.toUpperCase();
        if (!"ACTIVE".equals(newStatus) && !"LOCKED".equals(newStatus)) {
            throw new BusinessRuleException("Trạng thái tài khoản chỉ hỗ trợ ACTIVE hoặc LOCKED");
        }
        if ("ADMIN".equalsIgnoreCase(user.getRole()) && "LOCKED".equals(newStatus)) {
            throw new BusinessRuleException("Không thể khóa tài khoản Quản trị viên");
        }

        user.setStatus(newStatus);
        User saved = userRepository.save(user);

        Map<String, Object> res = new HashMap<>();
        res.put("userId", saved.getId());
        res.put("email", saved.getEmail());
        res.put("status", saved.getStatus());
        res.put("message", "Cập nhật trạng thái tài khoản thành công");
        return res;
    }

    /**
     * FR-27: Admin xem danh sách tất cả tin tuyển dụng ở mọi trạng thái
     */
    public Page<JobResponse> getAllJobs(Pageable pageable) {
        return jobRepository.findAll(pageable).map(jobService::mapToJobResponse);
    }

    /**
     * FR-27: Admin ẩn tin vi phạm (HIDDEN) hoặc khôi phục (OPEN / FILLED) theo quy tắc mục 3.4
     */
    @Transactional
    public Map<String, Object> updateJobStatusByAdmin(Long id, String targetStatus) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng với ID: " + id));

        String currentStatus = job.getStatus();
        String newStatus = targetStatus.toUpperCase();

        // Quy tắc mục 3.4: CLOSED và COMPLETED là trạng thái cuối, không mở lại và không bị ẩn
        if ("CLOSED".equalsIgnoreCase(currentStatus) || "COMPLETED".equalsIgnoreCase(currentStatus)) {
            throw new BusinessRuleException("Tin tuyển dụng đã ở trạng thái kết thúc (" + currentStatus + "), Admin không thể ẩn hoặc mở lại");
        }

        if ("HIDDEN".equalsIgnoreCase(newStatus)) {
            if (!"OPEN".equalsIgnoreCase(currentStatus) && !"FILLED".equalsIgnoreCase(currentStatus)) {
                throw new BusinessRuleException("Chỉ có thể ẩn tin đang ở trạng thái OPEN hoặc FILLED");
            }
            job.setStatus("HIDDEN");
        } else if ("OPEN".equalsIgnoreCase(newStatus) || "RESTORE".equalsIgnoreCase(newStatus)) {
            if (!"HIDDEN".equalsIgnoreCase(currentStatus)) {
                throw new BusinessRuleException("Chỉ có thể khôi phục tin đang bị ẩn (HIDDEN)");
            }
            long acceptedCount = applicationRepository.countByJobIdAndStatus(job.getId(), "ACCEPTED");
            job.setStatus(acceptedCount < job.getSlots() ? "OPEN" : "FILLED");
        } else {
            throw new BusinessRuleException("Trạng thái quản trị không hợp lệ: " + targetStatus);
        }

        Job savedJob = jobRepository.save(job);
        Map<String, Object> response = new HashMap<>();
        response.put("jobId", savedJob.getId());
        response.put("status", savedJob.getStatus());
        response.put("message", "Cập nhật trạng thái quản trị thành công");
        return response;
    }

    /**
     * FR-30: Admin xem toàn bộ đánh giá & ẩn/khôi phục đánh giá vi phạm
     */
    public Page<ReviewResponse> getAllReviews(Pageable pageable) {
        return reviewRepository.findAll(pageable).map(reviewService::mapToResponse);
    }

    @Transactional
    public ReviewResponse updateReviewVisibility(Long reviewId, boolean hidden) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đánh giá với ID: " + reviewId));
        review.setHidden(hidden);
        return reviewService.mapToResponse(reviewRepository.save(review));
    }

    /**
     * FR-31: Thống kê số lượng sinh viên, NTD, tin tuyển dụng, đánh giá và hồ sơ ứng tuyển
     */
    public Map<String, Object> getSystemStats() {
        long totalUsers = userRepository.count();
        long totalStudents = userRepository.findAll().stream().filter(u -> "STUDENT".equalsIgnoreCase(u.getRole())).count();
        long totalEmployers = userRepository.findAll().stream().filter(u -> "EMPLOYER".equalsIgnoreCase(u.getRole())).count();
        long totalJobs = jobRepository.count();
        long totalApplications = applicationRepository.count();
        long totalReviews = reviewRepository.count();

        long openJobs = jobRepository.findAll().stream().filter(j -> "OPEN".equalsIgnoreCase(j.getStatus())).count();
        long completedJobs = jobRepository.findAll().stream().filter(j -> "COMPLETED".equalsIgnoreCase(j.getStatus())).count();
        long hiddenJobs = jobRepository.findAll().stream().filter(j -> "HIDDEN".equalsIgnoreCase(j.getStatus())).count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", totalUsers);
        stats.put("totalStudents", totalStudents);
        stats.put("totalEmployers", totalEmployers);
        stats.put("totalJobs", totalJobs);
        stats.put("openJobs", openJobs);
        stats.put("completedJobs", completedJobs);
        stats.put("hiddenJobs", hiddenJobs);
        stats.put("totalApplications", totalApplications);
        stats.put("totalReviews", totalReviews);
        return stats;
    }
}
