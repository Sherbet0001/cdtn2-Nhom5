package com.vlu.freelance.service;

import com.vlu.freelance.dto.ReviewRequest;
import com.vlu.freelance.dto.ReviewResponse;
import com.vlu.freelance.entity.Application;
import com.vlu.freelance.entity.Job;
import com.vlu.freelance.entity.Profile;
import com.vlu.freelance.entity.Review;
import com.vlu.freelance.exception.BusinessRuleException;
import com.vlu.freelance.exception.ForbiddenException;
import com.vlu.freelance.exception.ResourceNotFoundException;
import com.vlu.freelance.repository.ApplicationRepository;
import com.vlu.freelance.repository.JobRepository;
import com.vlu.freelance.repository.ProfileRepository;
import com.vlu.freelance.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReviewService {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ProfileRepository profileRepository;

    /**
     * FR-15 (SV đánh giá NTD) & FR-24 (NTD đánh giá SV) sau khi công việc COMPLETED
     */
    @Transactional
    public ReviewResponse createReview(ReviewRequest request, Long reviewerId) {
        if (reviewerId.equals(request.getRevieweeId())) {
            throw new BusinessRuleException("Không thể tự đánh giá chính mình");
        }

        Job job = jobRepository.findById(request.getJobId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng với ID: " + request.getJobId()));

        if (!"COMPLETED".equalsIgnoreCase(job.getStatus())) {
            throw new BusinessRuleException("Chỉ được đánh giá sau khi công việc đã hoàn thành (COMPLETED)");
        }

        // Kiểm tra cặp reviewer - reviewee có tham gia hợp lệ trong công việc (1 bên là employer, 1 bên là student ACCEPTED)
        boolean validPair = false;
        if (job.getEmployerId().equals(reviewerId)) {
            validPair = applicationRepository.findByJobIdAndStudentId(job.getId(), request.getRevieweeId())
                    .map(app -> "ACCEPTED".equalsIgnoreCase(app.getStatus()))
                    .orElse(false);
        } else if (job.getEmployerId().equals(request.getRevieweeId())) {
            validPair = applicationRepository.findByJobIdAndStudentId(job.getId(), reviewerId)
                    .map(app -> "ACCEPTED".equalsIgnoreCase(app.getStatus()))
                    .orElse(false);
        }

        if (!validPair) {
            throw new ForbiddenException("Bạn chỉ có thể đánh giá đối tác đã được nhận (ACCEPTED) trong công việc này");
        }

        if (reviewRepository.existsByJobIdAndReviewerIdAndRevieweeId(job.getId(), reviewerId, request.getRevieweeId())) {
            throw new BusinessRuleException("Bạn đã đánh giá người này cho công việc này rồi");
        }

        Review review = new Review();
        review.setJobId(job.getId());
        review.setReviewerId(reviewerId);
        review.setRevieweeId(request.getRevieweeId());
        review.setRating(request.getRating());
        review.setComment(request.getComment());
        review.setHidden(false);

        return mapToResponse(reviewRepository.save(review));
    }

    public Page<ReviewResponse> getReviewsForUser(Long userId, Pageable pageable) {
        return reviewRepository.findByRevieweeIdAndHiddenFalse(userId, pageable)
                .map(this::mapToResponse);
    }

    public Map<String, Object> getUserRatingSummary(Long userId) {
        List<Review> reviews = reviewRepository.findByRevieweeIdAndHiddenFalse(userId);
        double avg = reviews.stream().mapToInt(Review::getRating).average().orElse(0.0);
        Map<String, Object> summary = new HashMap<>();
        summary.put("userId", userId);
        summary.put("totalReviews", reviews.size());
        summary.put("averageRating", Math.round(avg * 10.0) / 10.0);
        return summary;
    }

    public ReviewResponse mapToResponse(Review review) {
        ReviewResponse res = ReviewResponse.fromEntity(review);
        jobRepository.findById(review.getJobId()).ifPresent(j -> res.setJobTitle(j.getTitle()));
        profileRepository.findByUserId(review.getReviewerId()).map(Profile::getFullName).ifPresent(res::setReviewerName);
        profileRepository.findByUserId(review.getRevieweeId()).map(Profile::getFullName).ifPresent(res::setRevieweeName);
        return res;
    }
}
