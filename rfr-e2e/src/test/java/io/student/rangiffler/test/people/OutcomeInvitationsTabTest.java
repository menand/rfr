package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.ui.page.PeopleTab;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Вкладка Outcome invitations")
class OutcomeInvitationsTabTest {
  @Test
  @DisplayName("Показывает приглашённых и не показывает друзей и отправителей")
  void listsOnlyInvitees(Page page,
                         @ApiLogin @User(friends = 1, incomeInvitations = 1, outcomeInvitations = 1) TestUser user) {
    new PeoplePage(page).open()
        .openTab(PeopleTab.OUTCOME_INVITATIONS)
        .table()
        .checkThatPeople(List.of(user.outcomeInvitations().getFirst().username()));
  }

  @Test
  @DisplayName("У исходящего приглашения статус Waiting и кнопка Cancel")
  void invitationIsWaitingAndCancellable(Page page, @ApiLogin @User(outcomeInvitations = 1) TestUser user) {
    new PeoplePage(page).open()
        .openTab(PeopleTab.OUTCOME_INVITATIONS)
        .table()
        .row(user.outcomeInvitations().getFirst().username())
        .checkThatStatus(FriendStatus.INVITATION_SENT);
  }

  @Test
  @DisplayName("Строка приглашённого совпадает с ARIA-снимком")
  void inviteeRowMatchesAriaSnapshot(Page page, @ApiLogin @User(outcomeInvitations = 1) TestUser user) {
    new PeoplePage(page).open()
        .openTab(PeopleTab.OUTCOME_INVITATIONS)
        .table()
        .row(user.outcomeInvitations().getFirst().username())
        .checkThatAriaSnapshot("Russian Federation", FriendStatus.INVITATION_SENT);
  }

  @Test
  @DisplayName("Без исходящих приглашений показывает пустое состояние")
  void showsEmptyStateWithoutInvitations(Page page, @ApiLogin @User TestUser user) {
    new PeoplePage(page).open()
        .openTab(PeopleTab.OUTCOME_INVITATIONS)
        .table()
        .checkThatEmpty();
  }
}
