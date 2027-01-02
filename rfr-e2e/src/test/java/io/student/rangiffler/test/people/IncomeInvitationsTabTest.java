package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.PeopleTab;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("People — Income invitations")
class IncomeInvitationsTabTest {
  @Test
  @DisplayName("Выбранная вкладка задаёт имя открытой панели")
  void tabsNameOpenPanel(Page page, @ApiLogin @User TestUser user) {
    new PeoplePage(page).open()
        .openTab(PeopleTab.INCOME_INVITATIONS)
        .checkThatTabsAriaSnapshot(PeopleTab.INCOME_INVITATIONS);
  }

  @Test
  @DisplayName("В списке только отправитель заявки основному пользователю")
  void listsOnlyInviters(Page page,
                         @ApiLogin @User(friends = 1, incomeInvitations = 1, outcomeInvitations = 1) TestUser user,
                         @User(incomeInvitations = 1) TestUser outsider) {
    new PeoplePage(page).open().openTab(PeopleTab.INCOME_INVITATIONS).table()
        .checkThatPeople(List.of(user.incomeInvitations().getFirst().username()));
  }

  @Test
  @DisplayName("У входящей заявки есть кнопки Accept и Decline")
  void invitationOffersAcceptAndDecline(Page page, @ApiLogin @User(incomeInvitations = 1) TestUser user) {
    String username = user.incomeInvitations().getFirst().username();
    new PeoplePage(page).open().openTab(PeopleTab.INCOME_INVITATIONS).table()
        .row(username).checkThatStatus(FriendStatus.INVITATION_RECEIVED);
  }

  @Test
  @DisplayName("Строка отправителя приглашения совпадает с ARIA-снимком")
  void inviterRowMatchesAriaSnapshot(Page page, @ApiLogin @User(incomeInvitations = 1) TestUser user) {
    new PeoplePage(page).open()
        .openTab(PeopleTab.INCOME_INVITATIONS)
        .table()
        .row(user.incomeInvitations().getFirst().username())
        .checkThatAriaSnapshot("Russian Federation", FriendStatus.INVITATION_RECEIVED);
  }

  @Test
  @DisplayName("Без входящих заявок вкладка пуста")
  void showsEmptyStateWithoutInvitations(Page page, @ApiLogin @User TestUser user) {
    new PeoplePage(page).open().openTab(PeopleTab.INCOME_INVITATIONS).table()
        .checkThatEmpty();
  }
}
