package com.vlu.freelance.repository;

import com.vlu.freelance.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    boolean existsByJobIdAndReviewerIdAndRevieweeId(Long jobId, Long reviewerId, Long revieweeId);
    Page<Review> findByRevieweeIdAndHiddenFalse(Long revieweeId, Pageable pageable);
    List<Review> findByRevieweeIdAndHiddenFalse(Long revieweeId);
    Page<Review> findByJobIdAndHiddenFalse(Long jobId, Pageable pageable);
}
