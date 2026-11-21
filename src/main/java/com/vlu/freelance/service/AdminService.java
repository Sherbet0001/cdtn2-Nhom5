package com.vlu.freelance.service;

import com.vlu.freelance.dto.JobResponse;
import com.vlu.freelance.entity.Job;
import com.vlu.freelance.exception.BusinessRuleException;
import com.vlu.freelance.exception.ResourceNotFoundException;
import com.vlu.freelance.repository.ApplicationRepository;
import com.vlu.freelance.repository.JobRepository;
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
    private JobService jobService;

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
            // Admin chỉ được ẩn tin đang OPEN hoặc FILLED
            if (!"OPEN".equalsIgnoreCase(currentStatus) && !"FILLED".equalsIgnoreCase(currentStatus)) {
                throw new BusinessRuleException("Chỉ có thể ẩn tin đang ở trạng thái OPEN hoặc FILLED");
            }
            job.setStatus("HIDDEN");
        } else if ("OPEN".equalsIgnoreCase(newStatus) || "RESTORE".equalsIgnoreCase(newStatus)) {
            // Khôi phục tin từ HIDDEN: trở về OPEN nếu ACCEPTED < slots, ngược lại về FILLED
            if (!"HIDDEN".equalsIgnoreCase(currentStatus)) {
                throw new BusinessRuleException("Chỉ có thể khôi phục tin đang bị ẩn (HIDDEN)");
            }
            long acceptedCount = applicationRepository.countByJobIdAndStatus(job.getId(), "ACCEPTED");
            if (acceptedCount < job.getSlots()) {
                job.setStatus("OPEN");
            } else {
                job.setStatus("FILLED");
            }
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
     * FR-31: Thống kê số lượng sinh viên, NTD, tin tuyển dụng và hồ sơ ứng tuyển
     */
    public Map<String, Object> getSystemStats() {
        long totalUsers = userRepository.count();
        long totalStudents = userRepository.findAll().stream().filter(u -> "STUDENT".equalsIgnoreCase(u.getRole())).count();
        long totalEmployers = userRepository.findAll().stream().filter(u -> "EMPLOYER".equalsIgnoreCase(u.getRole())).count();
        long totalJobs = jobRepository.count();
        long totalApplications = applicationRepository.count();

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
        return stats;
    }
}
