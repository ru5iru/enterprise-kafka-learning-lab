package io.github.ru5iru.kafkalab.starter.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LearningGuideTest {
    @Test
    void usesTheProvidedObjectiveWithoutSpring() {
        var guide = new LearningGuide(() -> "Synthetic learning objective");

        assertEquals("Synthetic learning objective", guide.objective());
    }

    @Test
    void rejectsANullObjectiveSource() {
        assertThrows(NullPointerException.class, () -> new LearningGuide(null));
    }
}
