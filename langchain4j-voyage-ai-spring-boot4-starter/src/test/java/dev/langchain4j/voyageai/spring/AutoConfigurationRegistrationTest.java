package dev.langchain4j.voyageai.spring;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.annotation.ImportCandidates;

class AutoConfigurationRegistrationTest {

    @Test
    void should_register_auto_configuration_for_spring_boot() {
        ImportCandidates candidates = ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader());

        assertThat(candidates.getCandidates()).contains(VoyageAiAutoConfiguration.class.getName());
    }
}
