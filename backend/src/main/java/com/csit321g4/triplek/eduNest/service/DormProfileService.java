package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.dto.DormProfileResponse;
import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.Review;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.repository.DormRepository;
import com.csit321g4.triplek.eduNest.repository.ReviewRepository;
import com.csit321g4.triplek.eduNest.repository.RoomRepository;
import com.csit321g4.triplek.eduNest.service.ai.DormKnowledgeService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DormProfileService {

    static final int RECENT_REVIEWS = 5;

    private final DormRepository dormRepository;
    private final RoomRepository roomRepository;
    private final ReviewRepository reviewRepository;
    private final DormDetailsService dormDetailsService;

    public DormProfileService(
            DormRepository dormRepository,
            RoomRepository roomRepository,
            ReviewRepository reviewRepository,
            DormDetailsService dormDetailsService
    ) {
        this.dormRepository = dormRepository;
        this.roomRepository = roomRepository;
        this.reviewRepository = reviewRepository;
        this.dormDetailsService = dormDetailsService;
    }

    @Transactional(readOnly = true)
    public DormProfileResponse profile(Integer dormId) {
        Dorm dorm = dormRepository.findById(dormId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dorm not found"));
        List<Review> reviews = reviewRepository.findByDorm_DormIdOrderByCreatedAtDesc(dormId);
        DormKnowledgeService.ReviewStats stats = DormKnowledgeService.stats(reviews);

        List<DormProfileResponse.RoomSummary> rooms = roomRepository.findByDorm_DormIdOrderByRoomNumberAsc(dormId).stream()
                .map(room -> new DormProfileResponse.RoomSummary(room.getRoomId(), room.getRoomNumber(),
                        room.getCapacity(), room.getMonthlyPrice(), room.getOccupancyStatus()))
                .toList();
        List<DormProfileResponse.ReviewSummary> recent = reviews.stream()
                .limit(RECENT_REVIEWS)
                .map(review -> new DormProfileResponse.ReviewSummary(review.getReviewId(), firstName(review.getStudent()),
                        review.getRating(), review.getNoiseRating(), review.getInternetSpeedRating(),
                        review.getStudyFriendlyRating(), review.getComment(), review.getCreatedAt()))
                .toList();

        return new DormProfileResponse(
                dormDetailsService.toResponses(List.of(dorm)).get(dormId),
                dorm.getOwnerId(),
                dorm.getContactEmail(),
                dorm.getLatitude(),
                dorm.getLongitude(),
                stats.count(),
                stats.averageNoise(),
                stats.averageStudyFriendly(),
                rooms,
                recent
        );
    }

    /** Reviews show first names only, to keep reviewers' full names private. */
    private static String firstName(Student student) {
        if (student == null) {
            return "Student";
        }
        return student.getFirstName() == null || student.getFirstName().isBlank() ? "Student" : student.getFirstName().trim();
    }
}
