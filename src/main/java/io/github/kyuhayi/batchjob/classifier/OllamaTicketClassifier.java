package io.github.kyuhayi.batchjob.classifier;

import io.github.kyuhayi.batchjob.ticket.Ticket;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Classifies a ticket with a local LLM served by Ollama, through Spring AI's ChatClient. */
@Component
@ConditionalOnProperty(name = "app.classifier", havingValue = "ollama", matchIfMissing = true)
public class OllamaTicketClassifier implements TicketClassifier {

    private static final String SYSTEM_PROMPT = """
            You triage customer support tickets.
            For the ticket you are given, return:
            - category: DELIVERY (shipping, late or missing orders), BILLING (charges, refunds, payments),
              TECHNICAL (app or website errors, login problems) or OTHER.
            - sentiment: POSITIVE, NEUTRAL or NEGATIVE.
            - summary: one short line, at most 12 words, in the same language as the ticket.
            """;

    private final ChatClient chatClient;

    public OllamaTicketClassifier(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.defaultSystem(SYSTEM_PROMPT).build();
    }

    @Override
    public Classification classify(Ticket ticket) {
        // entity(...) asks the model for JSON matching the record and maps it back.
        return chatClient.prompt()
                .user(ticket.message())
                .call()
                .entity(Classification.class);
    }
}
