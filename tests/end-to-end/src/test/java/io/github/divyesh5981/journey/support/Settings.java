package io.github.divyesh5981.journey.support;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;

/** Where the running shop is. The passwords come from the same file that Compose reads. */
final class Settings {

  static final Path PROJECT = Path.of("../..").toAbsolutePath().normalize();
  static final String SHOP = or("SHOP_URL", "http://127.0.0.1:8000");
  static final String LOGIN = or("LOGIN_URL", "http://localhost:8180/realms/shop");
  static final String MAILBOX = or("MAILBOX_URL", "http://127.0.0.1:8025");
  static final String PROVIDER = or("PROVIDER_URL", "http://127.0.0.1:8090");
  static final boolean IN_KUBERNETES = "kubernetes".equals(or("SHOP_RUNS_IN", "compose"));

  private Settings() {}

  static String password() {
    return secret("SHOP_USER_PASSWORD");
  }

  static String secret(String name) {
    return Objects.requireNonNull(or(name, localFile().getProperty(name)), name);
  }

  private static String or(String name, String fallback) {
    return Objects.requireNonNullElse(System.getenv(name), fallback);
  }

  private static Properties localFile() {
    var settings = new Properties();
    try (Reader file = Files.newBufferedReader(PROJECT.resolve(".env"))) {
      settings.load(file);
    } catch (IOException exception) {
      throw new UncheckedIOException("Copy .env.example to .env first", exception);
    }
    return settings;
  }
}
