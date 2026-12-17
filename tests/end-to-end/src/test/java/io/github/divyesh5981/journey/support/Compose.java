package io.github.divyesh5981.journey.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;

/** Stops and starts one service of the local system. */
public final class Compose {

  private Compose() {}

  public static void stop(String service) throws IOException, InterruptedException {
    run("stop", service);
  }

  public static void start(String service) throws IOException, InterruptedException {
    run("start", "--wait", service);
  }

  private static void run(String... arguments) throws IOException, InterruptedException {
    List<String> command =
        Stream.concat(Stream.of("docker", "compose"), Stream.of(arguments)).toList();
    Process process =
        new ProcessBuilder(command)
            .directory(Settings.PROJECT.toFile())
            .redirectErrorStream(true)
            .start();
    String output = new String(process.getInputStream().readAllBytes());
    assertThat(process.waitFor()).as("%s: %s", command, output).isZero();
  }
}
