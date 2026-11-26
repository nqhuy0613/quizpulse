package vn.edu.ptit.quizpulse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

@SpringBootApplication
@EnableScheduling
public class QuizPulseApplication {
    public static void main(String[] args) {
        SpringApplication.run(QuizPulseApplication.class, args);
    }

    @Bean
    public ThreadPoolTaskScheduler gameScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(6);
        scheduler.setThreadNamePrefix("quiz-timer-");
        scheduler.setRemoveOnCancelPolicy(true);
        return scheduler;
    }
}
