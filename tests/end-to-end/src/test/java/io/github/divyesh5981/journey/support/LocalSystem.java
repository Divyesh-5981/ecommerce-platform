package io.github.divyesh5981.journey.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;

/** Stops and starts one service, in Compose or in the local Kubernetes cluster. */
public final class LocalSystem {

  private static final List<String> COMPOSE = List.of("docker", "compose");
  private static final List<String> KUBERNETES =
      List.of("kubectl", "--context", "kind-shop", "--namespace", "shop");

  private LocalSystem() {}

  public static void stop(String service) throws IOException, InterruptedException {
    if (Settings.IN_KUBERNETES) {
      run(KUBERNETES, "scale", "deployment", service, "--replicas=0");
      run(KUBERNETES, "wait", "pod", "--selector=app=" + service, "--for=delete", "--timeout=2m");
    } else {
      run(COMPOSE, "stop", service);
    }
  }

  public static void start(String service) throws IOException, InterruptedException {
    if (Settings.IN_KUBERNETES) {
      run(KUBERNETES, "scale", "deployment", service, "--replicas=1");
      run(KUBERNETES, "rollout", "status", "deployment", service, "--timeout=3m");
    } else {
      run(COMPOSE, "start", "--wait", service);
    }
  }

  /** Pulls the plug. The program has no chance to finish anything. Only in Compose. */
  static void kill(String service) throws IOException, InterruptedException {
    run(COMPOSE, "kill", service);
  }

  static void restart(String service) throws IOException, InterruptedException {
    run(COMPOSE, "start", service);
  }

  /** The program stays there, but answers nothing. That is often worse than a dead one. */
  static void freeze(String service) throws IOException, InterruptedException {
    run(COMPOSE, "pause", service);
  }

  static void unfreeze(String service) throws IOException, InterruptedException {
    run(COMPOSE, "unpause", service);
  }

  /** Looks straight into a database, as no service may do. Only a test may compare them all. */
  static List<String[]> query(String database, String sql)
      throws IOException, InterruptedException {
    String rows =
        run(
            COMPOSE,
            "exec",
            "-T",
            "postgres",
            "psql",
            "-U",
            "postgres",
            "-d",
            database,
            "-tAc",
            sql);
    return rows.lines().filter(row -> !row.isBlank()).map(row -> row.split("\\|", -1)).toList();
  }

  private static String run(List<String> program, String... arguments)
      throws IOException, InterruptedException {
    List<String> command = Stream.concat(program.stream(), Stream.of(arguments)).toList();
    Process process =
        new ProcessBuilder(command)
            .directory(Settings.PROJECT.toFile())
            .redirectErrorStream(true)
            .start();
    String output = new String(process.getInputStream().readAllBytes());
    assertThat(process.waitFor()).as("%s: %s", command, output).isZero();
    return output;
  }
}
