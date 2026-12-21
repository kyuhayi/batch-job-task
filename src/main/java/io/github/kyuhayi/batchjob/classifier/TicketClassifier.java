package io.github.kyuhayi.batchjob.classifier;

import io.github.kyuhayi.batchjob.ticket.Ticket;

/**
 * Port for "decide what this ticket is about".
 * The batch step only depends on this interface, so the LLM can be swapped
 * (Ollama, a cloud model, or a plain keyword rule for tests) without touching the job.
 */
public interface TicketClassifier {

    Classification classify(Ticket ticket);
}
