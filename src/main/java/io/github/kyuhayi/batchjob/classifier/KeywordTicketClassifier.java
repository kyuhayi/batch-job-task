package io.github.kyuhayi.batchjob.classifier;

import io.github.kyuhayi.batchjob.ticket.Ticket;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * A tiny rule-based classifier. Used by the tests and when you run the job
 * without Ollama (app.classifier=keyword). It is the baseline the LLM should beat.
 */
@Component
@ConditionalOnProperty(name = "app.classifier", havingValue = "keyword")
public class KeywordTicketClassifier implements TicketClassifier {

    private static final List<String> DELIVERY = List.of("배송", "택배", "도착", "deliver", "shipping", "package");
    private static final List<String> BILLING = List.of("결제", "환불", "청구", "charged", "refund", "payment", "invoice");
    private static final List<String> TECHNICAL = List.of("앱", "로그인", "오류", "에러", "꺼져", "app", "login", "error", "crash");
    private static final List<String> POSITIVE = List.of("감사", "좋아", "최고", "thank", "great", "love");
    private static final List<String> NEGATIVE = List.of("안 와", "안 왔", "꺼져", "두 번", "불만", "twice", "never", "broken", "not working");

    @Override
    public Classification classify(Ticket ticket) {
        String text = ticket.message().toLowerCase(Locale.ROOT);
        Category category = containsAny(text, DELIVERY) ? Category.DELIVERY
                : containsAny(text, BILLING) ? Category.BILLING
                : containsAny(text, TECHNICAL) ? Category.TECHNICAL
                : Category.OTHER;
        Sentiment sentiment = containsAny(text, NEGATIVE) ? Sentiment.NEGATIVE
                : containsAny(text, POSITIVE) ? Sentiment.POSITIVE
                : Sentiment.NEUTRAL;
        String summary = ticket.message().length() <= 40 ? ticket.message() : ticket.message().substring(0, 40) + "...";
        return new Classification(category, sentiment, summary);
    }

    private static boolean containsAny(String text, List<String> words) {
        return words.stream().anyMatch(text::contains);
    }
}
