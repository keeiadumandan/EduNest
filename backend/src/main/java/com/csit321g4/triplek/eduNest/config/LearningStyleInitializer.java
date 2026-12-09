package com.csit321g4.triplek.eduNest.config;

import com.csit321g4.triplek.eduNest.entity.LearningStyle;
import com.csit321g4.triplek.eduNest.repository.LearningStyleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class LearningStyleInitializer implements CommandLineRunner {

    private static final List<String> DEFAULT_STYLES = List.of(
            "Visual",
            "Auditory",
            "Reading/Writing",
            "Kinesthetic"
    );

    private final LearningStyleRepository repository;

    public LearningStyleInitializer(LearningStyleRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        Set<String> existingNames = repository.findAll().stream()
                .map(LearningStyle::getStyleName)
                .filter(Objects::nonNull)
                .map(this::normalize)
                .collect(Collectors.toSet());

        for (String styleName : DEFAULT_STYLES) {
            if (existingNames.add(normalize(styleName))) {
                LearningStyle style = new LearningStyle();
                style.setStyleName(styleName);
                repository.save(style);
            }
        }
    }

    private String normalize(String styleName) {
        return styleName.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }
}
