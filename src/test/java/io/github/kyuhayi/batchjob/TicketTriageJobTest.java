package io.github.kyuhayi.batchjob;

import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.test.JobOperatorTestUtils;
import org.springframework.batch.test.context.SpringBatchTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the whole job end to end with the keyword classifier, so no Ollama is needed. */
@SpringBatchTest
@SpringBootTest(properties = {
        "app.classifier=keyword",
        "spring.batch.job.enabled=false"
})
class TicketTriageJobTest {

    @Autowired
    JobOperatorTestUtils jobOperatorTestUtils;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void classifiesEveryTicketAndStoresTheResult() throws Exception {
        JobExecution execution = jobOperatorTestUtils.startJob(jobOperatorTestUtils.getUniqueJobParameters());

        assertThat(execution.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM ticket_result", Long.class)).isEqualTo(8L);
        assertThat(jdbc.queryForObject("SELECT category FROM ticket_result WHERE ticket_id = 1", String.class))
                .isEqualTo("DELIVERY");
        assertThat(jdbc.queryForObject("SELECT category FROM ticket_result WHERE ticket_id = 2", String.class))
                .isEqualTo("BILLING");
        assertThat(jdbc.queryForObject("SELECT sentiment FROM ticket_result WHERE ticket_id = 3", String.class))
                .isEqualTo("NEGATIVE");
    }
}
