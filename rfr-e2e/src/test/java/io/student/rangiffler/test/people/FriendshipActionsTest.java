package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.ui.page.PeopleTab;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Действия с дружбой на двух сессиях")
class FriendshipActionsTest {
  @Test
  @DisplayName("Отправленная заявка появляется у адресата во входящих")
  void invitationReachesAddressee(Page page, @ApiLogin @User TestUser alice, @Session @User UserSession bob) {
    String username = bob.user().username();
    PeoplePage people = new PeoplePage(page).open()
        .openTab(PeopleTab.ALL_PEOPLE)
        .searchPeople(username);
    people.table().row(username).clickAdd();
    people.checkThatNotification(Notification.INVITATION_SENT);
    bob.mainPage()
        .clickPeople()
        .openTab(PeopleTab.INCOME_INVITATIONS)
        .table()
        .checkThatPeople(List.of(alice.username()));
  }

  @Test
  @DisplayName("Принятая заявка делает отправителя и адресата друзьями")
  void acceptedInvitationMakesFriends(Page page, @Session @User(outcomeInvitations = 1) UserSession alice) {
    TestUser invitee = alice.user().outcomeInvitations().getFirst();
    PeoplePage people = new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(invitee.username(), invitee.password())
        .clickSignIn()
        .clickPeople()
        .openTab(PeopleTab.INCOME_INVITATIONS);
    people.table().row(alice.user().username()).clickAccept();
    people.checkThatNotification(Notification.INVITATION_ACCEPTED);
    alice.mainPage()
        .clickPeople()
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatPeople(List.of(invitee.username()));
  }

  @Test
  @DisplayName("Отклонённая заявка пропадает из исходящих отправителя")
  void declinedInvitationLeavesSender(Page page, @Session @User(outcomeInvitations = 1) UserSession alice) {
    TestUser invitee = alice.user().outcomeInvitations().getFirst();
    PeoplePage people = new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(invitee.username(), invitee.password())
        .clickSignIn()
        .clickPeople()
        .openTab(PeopleTab.INCOME_INVITATIONS);
    people.table().row(alice.user().username()).clickDecline();
    people.checkThatNotification(Notification.INVITATION_DECLINED);
    alice.mainPage()
        .clickPeople()
        .openTab(PeopleTab.OUTCOME_INVITATIONS)
        .table()
        .checkThatEmpty();
  }

  @Test
  @DisplayName("Отменённая заявка пропадает из входящих адресата")
  void cancelledInvitationLeavesAddressee(Page page, @Session @User(outcomeInvitations = 1) UserSession alice) {
    TestUser invitee = alice.user().outcomeInvitations().getFirst();
    PeoplePage people = alice.mainPage().clickPeople().openTab(PeopleTab.OUTCOME_INVITATIONS);
    people.table().row(invitee.username()).clickCancel();
    people.checkThatNotification(Notification.INVITATION_CANCELLED);
    new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(invitee.username(), invitee.password())
        .clickSignIn()
        .clickPeople()
        .openTab(PeopleTab.INCOME_INVITATIONS)
        .table()
        .checkThatEmpty();
  }

  @Test
  @DisplayName("Дружба, удалённая отправителем, пропадает у адресата")
  void friendRemovedByRequesterDisappearsForAddressee(Page page, @Session @User(friends = 1) UserSession alice) {
    TestUser friend = alice.user().friends().getFirst();
    PeoplePage people = alice.mainPage().clickPeople().openTab(PeopleTab.FRIENDS);
    people.table().row(friend.username()).clickRemove();
    people.checkThatNotification(Notification.FRIEND_DELETED);
    new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(friend.username(), friend.password())
        .clickSignIn()
        .clickPeople()
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatEmpty();
  }

  @Test
  @DisplayName("Дружба, удалённая адресатом, пропадает у отправителя")
  void friendRemovedByAddresseeDisappearsForRequester(Page page, @Session @User(friends = 1) UserSession alice) {
    TestUser friend = alice.user().friends().getFirst();
    PeoplePage people = new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(friend.username(), friend.password())
        .clickSignIn()
        .clickPeople()
        .openTab(PeopleTab.FRIENDS);
    people.table().row(alice.user().username()).clickRemove();
    people.checkThatNotification(Notification.FRIEND_DELETED);
    alice.mainPage()
        .clickPeople()
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatEmpty();
  }
}
