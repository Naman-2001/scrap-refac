package tech.dcluttr.main;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(
        scanBasePackages = {
                "tech.dcluttr.main",
                "tech.dcluttr.persistence",
        },
        exclude = {
                org.springframework.boot.autoconfigure.data.jdbc.JdbcRepositoriesAutoConfiguration.class
        }
)
@EnableAsync
@EnableScheduling
@EnableJpaRepositories(basePackages = "tech.dcluttr.persistence.repository")
@EntityScan(basePackages = "tech.dcluttr.persistence.models")
public class Main {

    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }
}