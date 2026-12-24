package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("ui")
@UsePlaywright
@DisplayName("People — Income invitations")
class IncomeInvitationsTabTest {
  @Test
  @DisplayName("В списке только отправитель заявки основному пользователю")
  void listsOnlyInviters(Page page,
                         @User(friends = 1, incomeInvitations = 1, outcomeInvitations = 1) TestUser user,
                         @User(incomeInvitations = 1) TestUser outsider) {
    PeopleLogin.open(page, user).clickIncomeInvitations()
        .checkThatPeople(List.of(user.incomeInvitations().getFirst().username()));
  }

  @Test
  @DisplayName("У входящей заявки есть кнопки Accept и Decline")
  void invitationOffersAcceptAndDecline(Page page, @User(incomeInvitations = 1) TestUser user) {
    String username = user.incomeInvitations().getFirst().username();
    PeopleLogin.open(page, user).clickIncomeInvitations()
        .checkThatActionsOf(username, "Accept", "Decline");
  }

  @Test
  @DisplayName("Без входящих заявок вкладка пуста")
  void showsEmptyStateWithoutInvitations(Page page, @User TestUser user) {
    PeopleLogin.open(page, user).clickIncomeInvitations().checkThatNoUsers();
  }
}
