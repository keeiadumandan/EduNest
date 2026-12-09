package com.csit321g4.triplek.eduNest.service;

import com.csit321g4.triplek.eduNest.entity.Dorm;
import com.csit321g4.triplek.eduNest.entity.Match;
import com.csit321g4.triplek.eduNest.entity.NotificationType;
import com.csit321g4.triplek.eduNest.entity.Student;
import com.csit321g4.triplek.eduNest.entity.StudentPreference;
import com.csit321g4.triplek.eduNest.entity.UserRole;
import com.csit321g4.triplek.eduNest.event.DormSavedEvent;
import com.csit321g4.triplek.eduNest.event.PreferenceSavedEvent;
import com.csit321g4.triplek.eduNest.repository.DormRepository;
import com.csit321g4.triplek.eduNest.repository.MatchRepository;
import com.csit321g4.triplek.eduNest.repository.StudentPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Match notifications: when a dorm is listed or changed, or a student updates preferences, recompute the
 * match score and notify the student about dorms that newly reach the threshold.
 *
 * Scores are stored in the student_match table, so a student is told about a dorm once when it crosses
 * the threshold, not every time the listing is edited.
 */
@Service
public class MatchNotificationService {

    private static final Logger log = LoggerFactory.getLogger(MatchNotificationService.class);
    static final int MAX_NOTIFICATIONS_PER_PREFERENCE_SAVE = 3;

    private final BigDecimal threshold;
    private final MatchService matchService;
    private final DormRepository dormRepository;
    private final StudentPreferenceRepository preferenceRepository;
    private final MatchRepository matchRepository;
    private final NotificationService notificationService;

    public MatchNotificationService(
            @Value("${app.notifications.match-threshold:80}") BigDecimal threshold,
            MatchService matchService,
            DormRepository dormRepository,
            StudentPreferenceRepository preferenceRepository,
            MatchRepository matchRepository,
            NotificationService notificationService
    ) {
        this.threshold = threshold;
        this.matchService = matchService;
        this.dormRepository = dormRepository;
        this.preferenceRepository = preferenceRepository;
        this.matchRepository = matchRepository;
        this.notificationService = notificationService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onDormSaved(DormSavedEvent event) {
        try {
            Optional<Dorm> found = dormRepository.findById(event.dormId());
            if (found.isEmpty()) {
                return;
            }
            Dorm dorm = found.get();
            boolean hasStudySpace = matchService.dormIdsWithStudySpaces(List.of(dorm.getDormId())).contains(dorm.getDormId());
            for (StudentPreference preference : latestPreferencePerStudent()) {
                matchService.scoreFor(preference, dorm, hasStudySpace).ifPresent(score -> {
                    if (recordAndCheckNewlyMatched(preference.getStudent(), dorm, score)) {
                        notificationService.notify(
                                preference.getStudent().getStudentId(),
                                NotificationType.MATCH,
                                (event.created() ? "New dorm match: " : "Dorm now matches you: ") + dorm.getName(),
                                dorm.getName() + " is a " + score.stripTrailingZeros().toPlainString()
                                        + "% match for your preferences.",
                                dorm.getDormId(),
                                null);
                    }
                });
            }
        } catch (RuntimeException exception) {
            // A notification problem must never undo or break the owner's save.
            log.warn("Could not compute match notifications for dorm {}", event.dormId(), exception);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onPreferenceSaved(PreferenceSavedEvent event) {
        try {
            Optional<StudentPreference> latest = preferenceRepository
                    .findByStudent_StudentIdOrderByUpdatedAtDesc(event.studentId()).stream().findFirst();
            if (latest.isEmpty() || latest.get().getStudent() == null) {
                return;
            }
            StudentPreference preference = latest.get();
            List<Dorm> dorms = dormRepository.findAll();
            Set<Integer> withStudySpace = matchService.dormIdsWithStudySpaces(dorms.stream().map(Dorm::getDormId).toList());

            Map<Dorm, BigDecimal> newMatches = new LinkedHashMap<>();
            for (Dorm dorm : dorms) {
                matchService.scoreFor(preference, dorm, withStudySpace.contains(dorm.getDormId())).ifPresent(score -> {
                    if (recordAndCheckNewlyMatched(preference.getStudent(), dorm, score)) {
                        newMatches.put(dorm, score);
                    }
                });
            }
            newMatches.entrySet().stream()
                    .sorted(Map.Entry.<Dorm, BigDecimal>comparingByValue(Comparator.reverseOrder()))
                    .limit(MAX_NOTIFICATIONS_PER_PREFERENCE_SAVE)
                    .forEach(entry -> notificationService.notify(
                            event.studentId(),
                            NotificationType.MATCH,
                            "Top match: " + entry.getKey().getName(),
                            entry.getKey().getName() + " is a " + entry.getValue().stripTrailingZeros().toPlainString()
                                    + "% match for your updated preferences.",
                            entry.getKey().getDormId(),
                            null));
        } catch (RuntimeException exception) {
            log.warn("Could not compute match notifications for student {}", event.studentId(), exception);
        }
    }

    /** Stores the latest score; true only when the dorm crosses the threshold (was below or never scored). */
    private boolean recordAndCheckNewlyMatched(Student student, Dorm dorm, BigDecimal score) {
        if (student == null || student.getStudentId() == null) {
            return false;
        }
        Optional<Match> existing = matchRepository.findFirstByStudent_StudentIdAndDorm_DormId(student.getStudentId(), dorm.getDormId());
        boolean wasMatched = existing.map(match -> match.getMatchScore() != null && match.getMatchScore().compareTo(threshold) >= 0)
                .orElse(false);
        Match match = existing.orElseGet(Match::new);
        match.setStudent(student);
        match.setDorm(dorm);
        match.setMatchScore(score);
        match.setGeneratedAt(java.time.LocalDateTime.now());
        matchRepository.save(match);
        return !wasMatched && score.compareTo(threshold) >= 0;
    }

    private List<StudentPreference> latestPreferencePerStudent() {
        Map<Integer, StudentPreference> latest = new LinkedHashMap<>();
        for (StudentPreference preference : preferenceRepository.findAll()) {
            Student student = preference.getStudent();
            if (student == null || student.getRole() != UserRole.STUDENT) {
                continue;
            }
            latest.merge(student.getStudentId(), preference, (current, candidate) ->
                    candidate.getUpdatedAt() != null && (current.getUpdatedAt() == null
                            || candidate.getUpdatedAt().isAfter(current.getUpdatedAt())) ? candidate : current);
        }
        return List.copyOf(latest.values());
    }
}
