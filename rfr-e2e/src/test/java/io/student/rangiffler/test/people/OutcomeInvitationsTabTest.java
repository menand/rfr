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
@DisplayName("People — Outcome invitations")
class OutcomeInvitationsTabTest {
  @Test
  @DisplayName("В списке только получатель заявки основного пользователя")
  void listsOnlyInvitees(Page page,
                         @User(friends = 1, incomeInvitations = 1, outcomeInvitations = 1) TestUser user,
                         @User(outcomeInvitations = 1) TestUser outsider) {
    PeopleLogin.open(page, user).clickOutcomeInvitations()
        .checkThatPeople(List.of(user.outcomeInvitations().getFirst().username()));
  }

  @Test
  @DisplayName("У исходящей заявки есть статус Waiting... и кнопка Cancel")
  void invitationIsWaitingAndCancellable(Page page, @User(outcomeInvitations = 1) TestUser user) {
    String username = user.outcomeInvitations().getFirst().username();
    PeopleLogin.open(page, user).clickOutcomeInvitations()
        .checkThatInvitationSent(username)
        .checkThatActionsOf(username, "Cancel");
  }

  @Test
  @DisplayName("Без исходящих заявок вкладка пуста")
  void showsEmptyStateWithoutInvitations(Page page, @User TestUser user) {
    PeopleLogin.open(page, user).clickOutcomeInvitations().checkThatNoUsers();
  }
}
