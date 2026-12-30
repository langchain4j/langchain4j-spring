package dev.langchain4j.service.spring.mode.automatic.withHallucinatedToolNameHandler;

import dev.langchain4j.agent.tool.Tool;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Component;

@SpringBootApplication
class AiServiceWithHallucinatedToolNameHandlerApplication {

    @Component
    static class Tools {

        @Tool("Greets a person by name")
        String greet(String name) {
            return "Hello " + name + "!";
        }
    }

    public static void main(String[] args) {
        SpringApplication.run(AiServiceWithHallucinatedToolNameHandlerApplication.class, args);
    }
}
