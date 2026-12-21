package io.github.kyuhayi.batchjob.ticket;

import io.github.kyuhayi.batchjob.classifier.Classification;
import io.github.kyuhayi.batchjob.classifier.TicketClassifier;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.stereotype.Component;

/** The "P" in read-process-write: one ticket in, one classified result out. */
@Component
public class TicketClassificationProcessor implements ItemProcessor<Ticket, TicketResult> {

    private final TicketClassifier classifier;

    public TicketClassificationProcessor(TicketClassifier classifier) {
        this.classifier = classifier;
    }

    @Override
    public TicketResult process(Ticket ticket) {
        Classification c = classifier.classify(ticket);
        return new TicketResult(ticket.id(), ticket.customer(), c.category(), c.sentiment(), c.summary());
    }
}
