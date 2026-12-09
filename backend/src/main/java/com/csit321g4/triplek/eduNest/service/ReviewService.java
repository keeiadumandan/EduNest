package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.dto.ReviewResponse;
import com.csit321g4.triplek.eduNest.entity.Review;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.repository.ReviewRepository;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class ReviewService {

    private final ReviewRepository repo;
    private final StudentRepository studentRepository;

    public ReviewService(ReviewRepository repo, StudentRepository studentRepository) {
        this.repo = repo;
        this.studentRepository = studentRepository;
    }

    public Review create(Review review, Integer studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student account not found"));
        review.setStudent(student);
        return repo.save(review);
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> getByStudentId(Integer studentId) {
        return repo.findByStudent_StudentIdOrderByCreatedAtDesc(studentId).stream()
                .map(ReviewService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> getByDormId(Integer dormId) {
        return repo.findByDorm_DormIdOrderByCreatedAtDesc(dormId).stream()
                .map(ReviewService::toResponse)
                .toList();
    }

    public Optional<Review> getById(Integer id) {
        return repo.findById(id);
    }

    @Transactional
    public Optional<Review> update(Integer id, Review newData, Integer studentId) {
        Optional<Review> existing = repo.findById(id);
        if (existing.isEmpty()) {
            return Optional.empty();
        }

        Review review = existing.get();
        requireOwner(review, studentId);
        review.setDorm(newData.getDorm());
        review.setRating(newData.getRating());
        review.setNoiseRating(newData.getNoiseRating());
        review.setInternetSpeedRating(newData.getInternetSpeedRating());
        if (newData.getStudyFriendlyRating() != null) {
            review.setStudyFriendlyRating(newData.getStudyFriendlyRating());
        }
        review.setComment(newData.getComment());
        return Optional.of(repo.save(review));
    }

    public boolean delete(Integer id, Integer studentId) {
        Optional<Review> existing = repo.findById(id);
        if (existing.isEmpty()) {
            return false;
        }

        requireOwner(existing.get(), studentId);
        repo.delete(existing.get());
        return true;
    }

    private void requireOwner(Review review, Integer studentId) {
        if (review.getStudent() == null
                || !Objects.equals(review.getStudent().getStudentId(), studentId)) {
            throw new AccessDeniedException("You do not own this review");
        }
    }

    private static ReviewResponse toResponse(Review review) {
        return new ReviewResponse(
                review.getReviewId(),
                review.getDorm() == null ? null : review.getDorm().getDormId(),
                review.getStudent() == null ? null : review.getStudent().getFirstName(),
                review.getDorm() == null ? null : review.getDorm().getName(),
                review.getRating(),
                review.getNoiseRating(),
                review.getInternetSpeedRating(),
                review.getComment(),
                review.getCreatedAt()
        );
    }
}