package io.github.kyuhayi.batchjob;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BatchJobApplication {

    public static void main(String[] args) {
        // Exit with the job's status so a scheduler (cron, k8s CronJob) can see failures.
        System.exit(SpringApplication.exit(SpringApplication.run(BatchJobApplication.class, args)));
    }
}
