package io.github.divyesh5981.catalog.support;

import io.github.divyesh5981.support.test.FakeKeycloak;
import io.github.divyesh5981.support.test.PostgresContainer;
import io.github.divyesh5981.support.test.RedisServer;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;

/**
 * The whole service on a random port, with a real Postgres and Redis that all integration tests
 * share.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import({PostgresContainer.class, RedisServer.class, FakeKeycloak.Setup.class})
public @interface IntegrationTest {}
