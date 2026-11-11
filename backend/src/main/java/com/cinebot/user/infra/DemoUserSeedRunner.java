package com.cinebot.user.infra;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Loads demo accounts when the process runs as {@code local} or {@code demo}. */
@Component
@Profile({"local", "demo"})
public class DemoUserSeedRunner implements ApplicationRunner {

    private final DemoUserSeeder seeder;

    public DemoUserSeedRunner(DemoUserSeeder seeder) {
        this.seeder = seeder;
    }

    @Override
    public void run(ApplicationArguments args) {
        seeder.seed();
    }
}
