package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.PeopleTab;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Изоляция сессий при выходе")
class LogoutIsolationTest {
  @Test
  @DisplayName("После выхода в основном окне во втором по-прежнему виден друг")
  void logoutKeepsOtherContextSignedIn(Page page, @Session @User(friends = 1) UserSession bob) {
    TestUser user = bob.user();
    TestUser friend = user.friends().getFirst();
    new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .clickLogout()
        .checkThatLoginAvailable();

    bob.mainPage().clickPeople()
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatPeople(List.of(friend.username() + "_missing"));
  }
}
