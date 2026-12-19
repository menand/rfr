package io.student.rangiffler.data;

import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public final class StaticUserFixture implements UserFixture {
  private static final BlockingQueue<TestUser> USERS = new ArrayBlockingQueue<>(3, true,
      List.of(TestUser.unique(), TestUser.unique(), TestUser.unique()));

  private TestUser user;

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
      user = USERS.poll(2, TimeUnit.SECONDS);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while waiting for a static user", interrupted);
    }
    if (user == null) {
      throw new IllegalStateException("No static user available after 2 seconds");
    }
  }

  @Override
  public void close() {
    if (user != null) {
      USERS.add(user);
      user = null;
    }
  }
}
