package io.github.kyuhayi.batchjob.ticket;

/** One row of the input CSV: a customer support ticket. */
public record Ticket(long id, String customer, String message) {
}
