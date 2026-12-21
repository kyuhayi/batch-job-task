package io.github.kyuhayi.batchjob;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** After the job, prints what landed in the DB so a run is easy to check by eye. */
@Component
public class TicketSummaryListener implements JobExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(TicketSummaryListener.class);

    private final JdbcTemplate jdbc;

    public TicketSummaryListener(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        log.info("Job finished with status {}", jobExecution.getStatus());
        jdbc.query("SELECT ticket_id, category, sentiment, summary FROM ticket_result ORDER BY ticket_id",
                rs -> {
                    log.info("#{} [{} / {}] {}", rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4));
                });
        jdbc.query("SELECT category, COUNT(*) FROM ticket_result GROUP BY category ORDER BY category",
                rs -> {
                    log.info("{}: {}", rs.getString(1), rs.getLong(2));
                });
    }
}
