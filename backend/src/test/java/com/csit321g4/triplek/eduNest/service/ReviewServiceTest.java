package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.dto.ReviewResponse;
import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.Review;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.repository.ReviewRepository;
import com.csit321g4.triplek.eduNest.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReviewServiceTest {

    @Test
    void createUsesAuthenticatedStudentInsteadOfStudentFromRequest() {
        Student authenticatedStudent = student(7);
        Student otherStudent = student(8);
        Review request = new Review();
        request.setStudent(otherStudent);

        ReviewRepository reviewRepository = mock(ReviewRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        when(studentRepository.findById(7)).thenReturn(Optional.of(authenticatedStudent));
        when(reviewRepository.save(request)).thenReturn(request);

        ReviewService service = new ReviewService(reviewRepository, studentRepository);
        service.create(request, 7);

        assertSame(authenticatedStudent, request.getStudent());
        verify(reviewRepository).save(request);
    }

    @Test
    void updateRejectsAnotherStudentsReview() {
        Review existing = new Review();
        existing.setStudent(student(8));

        ReviewRepository reviewRepository = mock(ReviewRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        when(reviewRepository.findById(1)).thenReturn(Optional.of(existing));

        ReviewService service = new ReviewService(reviewRepository, studentRepository);

        assertThrows(AccessDeniedException.class, () -> service.update(1, new Review(), 7));
    }

    @Test
    void getByStudentIdReturnsOnlyRepositoryResultsWithDisplayNames() {
        Student student = student(7);
        student.setFirstName("Alex");
        Dorm dorm = new Dorm();
        dorm.setDormId(3);
        dorm.setName("Cedar House");
        Review review = new Review();
        review.setReviewId(10);
        review.setStudent(student);
        review.setDorm(dorm);
        review.setRating(5);
        review.setNoiseRating(4);
        review.setInternetSpeedRating(3);

        ReviewRepository reviewRepository = mock(ReviewRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        when(reviewRepository.findByStudent_StudentIdOrderByCreatedAtDesc(7)).thenReturn(List.of(review));

        ReviewService service = new ReviewService(reviewRepository, studentRepository);
        List<ReviewResponse> result = service.getByStudentId(7);

        assertEquals(1, result.size());
        assertEquals(new ReviewResponse(10, 3, "Alex", "Cedar House", 5, 4, 3, null, null), result.get(0));
    }

    private Student student(Integer id) {
        Student student = new Student();
        student.setStudentId(id);
        return student;
    }
}
