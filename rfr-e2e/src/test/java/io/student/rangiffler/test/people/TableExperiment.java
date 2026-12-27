package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.qameta.allure.Allure;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.component.PeopleTable;
import io.student.rangiffler.ui.page.PeopleTab;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

final class TableExperiment {
  private static final Map<Page, String> owners = new ConcurrentHashMap<>();
  private static final CyclicBarrier ready = new CyclicBarrier(Integer.getInteger("rfr.threads") == 1 ? 1 : 3);
  private static Page page;

  private static synchronized Page start(Page own) {
    page = own;
    return page;
  }

  static void check(Page own, TestUser user) throws Exception {
    String owner = Thread.currentThread().getName() + "/" + user.username() + "/" + System.identityHashCode(own);
    owners.put(own, owner);
    Allure.step("Login " + owner);
    PeopleLogin.open(start(own), user).openTab(PeopleTab.FRIENDS);
    ready.await(45, TimeUnit.SECONDS);
    try {
      synchronized (TableExperiment.class) {
        Page actual = page;
        PeopleTable table = new PeopleTable(actual);
        Allure.step("Expected " + owner + " actual " + owners.get(actual));
        if (user.friends().isEmpty()) {
          table.checkThatEmpty();
        } else {
          table.checkThatPeople(List.of(user.friends().getFirst().username()));
        }
      }
    } finally {
      ready.await(45, TimeUnit.SECONDS);
    }
  }
}

@UiTest
class EmptyTableExperimentTest {
  @Test
  void noFriends(Page page, @User TestUser user) throws Exception {
    TableExperiment.check(page, user);
  }
}

@UiTest
class AnotherTableExperimentTest {
  @Test
  void noFriendsEither(Page page, @User TestUser user) throws Exception {
    TableExperiment.check(page, user);
  }
}

@UiTest
class FriendTableExperimentTest {
  @Test
  void oneFriend(Page page, @User(friends = 1) TestUser user) throws Exception {
    TableExperiment.check(page, user);
  }
}
