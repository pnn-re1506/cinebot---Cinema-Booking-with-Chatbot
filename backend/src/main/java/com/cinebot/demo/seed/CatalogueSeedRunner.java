package com.cinebot.demo.seed;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Runs before {@code TemplateSeedLoader} so movie slugs and room names exist. */
@Component
@Profile({"local", "demo"})
@Order(Ordered.LOWEST_PRECEDENCE - 1)
public class CatalogueSeedRunner implements ApplicationRunner {

    private final CatalogueSeedLoader loader;

    public CatalogueSeedRunner(CatalogueSeedLoader loader) {
        this.loader = loader;
    }

    @Override
    public void run(ApplicationArguments args) {
        loader.load();
    }
}
