package io.github.kyuhayi.batchjob;

import io.github.kyuhayi.batchjob.ticket.Ticket;
import io.github.kyuhayi.batchjob.ticket.TicketClassificationProcessor;
import io.github.kyuhayi.batchjob.ticket.TicketResult;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.parameters.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.database.JdbcBatchItemWriter;
import org.springframework.batch.infrastructure.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

/**
 * One job, one chunk-oriented step:
 * read tickets from CSV -> classify each with the LLM -> write results to the ticket_result table.
 */
@Configuration
public class TicketJobConfig {

    @Bean
    public FlatFileItemReader<Ticket> ticketReader(@Value("${app.input}") Resource input) {
        return new FlatFileItemReaderBuilder<Ticket>()
                .name("ticketReader")
                .resource(input)
                .encoding("UTF-8")
                .linesToSkip(1) // header row
                .delimited()
                .names("id", "customer", "message")
                .targetType(Ticket.class)
                .build();
    }

    @Bean
    public JdbcBatchItemWriter<TicketResult> ticketResultWriter(DataSource dataSource) {
        return new JdbcBatchItemWriterBuilder<TicketResult>()
                .dataSource(dataSource)
                .sql("""
                        INSERT INTO ticket_result (ticket_id, customer, category, sentiment, summary)
                        VALUES (:ticketId, :customer, :category, :sentiment, :summary)
                        """)
                .itemSqlParameterSourceProvider(r -> new MapSqlParameterSource()
                        .addValue("ticketId", r.ticketId())
                        .addValue("customer", r.customer())
                        .addValue("category", r.category().name())
                        .addValue("sentiment", r.sentiment().name())
                        .addValue("summary", r.summary()))
                .build();
    }

    @Bean
    public Step classifyTicketsStep(JobRepository jobRepository,
                                    PlatformTransactionManager transactionManager,
                                    FlatFileItemReader<Ticket> ticketReader,
                                    TicketClassificationProcessor processor,
                                    JdbcBatchItemWriter<TicketResult> ticketResultWriter,
                                    @Value("${app.chunk-size}") int chunkSize) {
        return new StepBuilder("classifyTicketsStep", jobRepository)
                .<Ticket, TicketResult>chunk(chunkSize)
                .transactionManager(transactionManager)
                .reader(ticketReader)
                .processor(processor)
                .writer(ticketResultWriter)
                .build();
    }

    @Bean
    public Job ticketTriageJob(JobRepository jobRepository, Step classifyTicketsStep, TicketSummaryListener summaryListener) {
        return new JobBuilder("ticketTriageJob", jobRepository)
                .incrementer(new RunIdIncrementer()) // lets you run the job again with a new run.id
                .listener(summaryListener)
                .start(classifyTicketsStep)
                .build();
    }
}
