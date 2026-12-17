package io.github.divyesh5981.journey.support;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Every 11 seconds it freezes one stand-in and, while that one is silent, kills one program. */
public final class Troublemaker implements AutoCloseable {

  private static final Logger LOG = LoggerFactory.getLogger(Troublemaker.class);
  private static final int EVERY = 11;

  private final Iterator<String> victims =
      forever(
          "order-service",
          "payment-service",
          "inventory-service",
          "kafka",
          "cart-service",
          "notification-service",
          "postgres",
          "cart-store");
  private final Iterator<String> standIns = forever("payment-provider", "mailbox");
  private final Map<String, Action> repairs = new ConcurrentHashMap<>();
  private final Queue<Exception> failures = new ConcurrentLinkedQueue<>();
  private final ScheduledExecutorService clock = Executors.newScheduledThreadPool(4);

  public Troublemaker() {
    clock.scheduleAtFixedRate(this::freezeTheNext, 3, EVERY, SECONDS);
    clock.scheduleAtFixedRate(this::killTheNext, 5, EVERY, SECONDS);
  }

  /** Stops making trouble and repairs what is still broken. */
  @Override
  public void close() {
    clock.close();
    repairs.keySet().forEach(this::repair);
    assertThat(failures).isEmpty();
  }

  private void freezeTheNext() {
    String service = standIns.next();
    LOG.info("Freeze {}", service);
    repairs.put(service, () -> LocalSystem.unfreeze(service));
    attempt(() -> LocalSystem.freeze(service));
    repairLater(service, 8);
  }

  private void killTheNext() {
    String service = victims.next();
    LOG.info("Kill {}", service);
    repairs.put(service, () -> LocalSystem.restart(service));
    attempt(() -> LocalSystem.kill(service));
    repairLater(service, 3);
  }

  private void repairLater(String service, int seconds) {
    try {
      clock.schedule(() -> repair(service), seconds, SECONDS);
    } catch (RejectedExecutionException _) {
      LOG.info("The storm is over. {} is repaired at the end", service);
    }
  }

  private void repair(String service) {
    Action repair = repairs.remove(service);
    if (repair != null) {
      attempt(repair);
    }
  }

  private void attempt(Action action) {
    try {
      action.run();
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      failures.add(exception);
    } catch (Exception exception) {
      failures.add(exception);
    }
  }

  private static Iterator<String> forever(String... names) {
    return Stream.generate(() -> List.of(names)).flatMap(List::stream).iterator();
  }

  @FunctionalInterface
  private interface Action {
    void run() throws Exception;
  }
}
