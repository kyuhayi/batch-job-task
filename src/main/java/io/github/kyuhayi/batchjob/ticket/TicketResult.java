package io.github.kyuhayi.batchjob.ticket;

import io.github.kyuhayi.batchjob.classifier.Category;
import io.github.kyuhayi.batchjob.classifier.Sentiment;

/** One row written to the ticket_result table. */
public record TicketResult(long ticketId, String customer, Category category, Sentiment sentiment, String summary) {
}
