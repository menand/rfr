package io.student.rangiffler.data.fixture;

import io.student.rangiffler.data.TestUser;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public final class StaticUserFixture implements UserFixture {
  private static final BlockingQueue<TestUser> USERS = new ArrayBlockingQueue<>(3, true,
      List.of(TestUser.unique(), TestUser.unique(), TestUser.unique()));

  private final BlockingQueue<TestUser> queue;
  private final Duration timeout;
  private TestUser user;

  public StaticUserFixture() {
    this(USERS, Duration.ofSeconds(2));
  }

  public StaticUserFixture(BlockingQueue<TestUser> queue, Duration timeout) {
    this.queue = queue;
    this.timeout = timeout;
  }

  @Override
  public TestUser user() {
    if (user == null) {
      throw new IllegalStateException("No static user acquired");
    }
    return user;
  }

  @Override
  public void create() {
    if (user != null) {
      throw new IllegalStateException("Static user already acquired");
    }
    try {
      user = queue.poll(timeout.toMillis(), TimeUnit.MILLISECONDS);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while waiting for a static user", interrupted);
    }
    if (user == null) {
      throw new IllegalStateException("No static user available after " + timeout);
    }
  }

  @Override
  public void close() {
    if (user != null) {
      queue.add(user);
      user = null;
    }
  }
}
