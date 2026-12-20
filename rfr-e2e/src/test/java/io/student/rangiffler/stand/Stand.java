package io.student.rangiffler.stand;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

public final class Stand {
  private final List<Service> services;
  private final Duration timeout;
  private final Duration pause;

  public Stand(List<Service> services, Duration timeout, Duration pause) {
    this.services = List.copyOf(services);
    this.timeout = timeout;
    this.pause = pause;
  }

  public void await() {
    List<Service> pending = new ArrayList<>(services);
    long deadline = System.nanoTime() + timeout.toNanos();
    try {
      while (!pending.isEmpty() && deadline - System.nanoTime() > 0) {
        var iterator = pending.iterator();
        while (iterator.hasNext() && deadline - System.nanoTime() > 0) {
          if (responds(iterator.next(), deadline)) {
            iterator.remove();
          }
        }
        if (!pending.isEmpty()) {
          TimeUnit.NANOSECONDS.sleep(Math.min(pause.toNanos(), deadline - System.nanoTime()));
        }
      }
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while waiting for the stand", interrupted);
    }
    if (!pending.isEmpty()) {
      throw new IllegalStateException("Stand not ready after " + timeout + ": " + pending.stream()
          .map(service -> service.name() + " (" + service.hint() + ")")
          .collect(Collectors.joining(", ")));
    }
  }

  private boolean responds(Service service, long deadline) throws InterruptedException {
    FutureTask<Boolean> call = new FutureTask<>(() -> deadline - System.nanoTime() > 0 && service.responds());
    Thread.startVirtualThread(call);
    try {
      long remaining = Math.min(TimeUnit.SECONDS.toNanos(5), deadline - System.nanoTime());
      return call.get(remaining, TimeUnit.NANOSECONDS) && deadline - System.nanoTime() > 0;
    } catch (TimeoutException timeout) {
      return false;
    } catch (ExecutionException failure) {
      throw new IllegalStateException("Cannot check " + service.name(), failure.getCause());
    } finally {
      call.cancel(true);
    }
  }
}
