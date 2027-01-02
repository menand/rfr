package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.db.ApiProfile;
import io.student.rangiffler.data.db.AuthAccount;
import io.student.rangiffler.data.db.AuthorityGrant;
import io.student.rangiffler.data.db.Friendship;
import io.student.rangiffler.data.db.FriendshipStatus;
import io.student.rangiffler.data.db.Friendships;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.extension.UserExtension;
import java.util.EnumSet;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import static io.student.rangiffler.domain.Authority.READ;
import static io.student.rangiffler.domain.Authority.WRITE;
import static io.student.rangiffler.jupiter.probe.Probes.entries;
import static io.student.rangiffler.jupiter.probe.Probes.failure;
import static io.student.rangiffler.jupiter.probe.Probes.requiredEntry;
import static io.student.rangiffler.jupiter.probe.Probes.run;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("engine-probe")
@Tag("db")
@DisplayName("UserExtension")
class UserExtensionTest {
  @Test
  @DisplayName("Тест с @User проходит")
  void testWithUserSucceeds() {
    assertEquals(1L, run(Observed.class).testEvents().succeeded().count(), "Test with @User did not succeed");
  }

  @Test
  @DisplayName("Во время теста пользователь есть в auth")
  void accountExistsDuringTest() {
    assertEquals("true", runAndReturnEntries(Observed.class).get("account"), "Account did not exist during the test");
  }

  @Test
  @DisplayName("Во время теста у пользователя есть профиль в api")
  void profileExistsDuringTest() {
    assertEquals("true", runAndReturnEntries(Observed.class).get("profile"), "Profile did not exist during the test");
  }

  @Test
  @DisplayName("Во время теста друг связан со статусом ACCEPTED")
  void friendshipIsAcceptedDuringTest() {
    assertEquals("true", runAndReturnEntries(Observed.class).get("friendship"), "Accepted friendship did not exist during the test");
  }

  @Test
  @DisplayName("Во время теста входящая заявка связана со статусом PENDING")
  void invitationIsPendingDuringTest() {
    assertEquals("true", runAndReturnEntries(Observed.class).get("invitation"), "Pending invitation did not exist during the test");
  }

  @Test
  @DisplayName("Исходящая заявка имеет статус PENDING и удаляется вместе с профилем приглашённого")
  void outcomeInvitationIsPendingUntilTestEnds() {
    Map<String, String> entries = runAndReturnEntries(OutcomeInvitation.class);
    assertEquals("1", entries.get("outcomeInvitations"));
    assertEquals("true", entries.get("pending"));
    String inviteeId = requiredEntry(entries, "inviteeId");
    assertFalse(new Friendships(inviteeId, EnumSet.allOf(FriendshipStatus.class)).exists(),
        "Outgoing invitation was not removed after the test");
    assertFalse(new ApiProfile(requiredEntry(entries, "invitee")).exists(),
        "Invitee profile was not removed after the test");
  }

  @Test
  @DisplayName("В параметр приходит пользователь с запрошенными друзьями")
  void resolvedUserCarriesFriends() {
    assertEquals("1", runAndReturnEntries(Observed.class).get("friends"), "Resolved user did not carry the requested friends");
  }

  @Test
  @DisplayName("В параметр приходит пользователь с запрошенными входящими заявками")
  void resolvedUserCarriesIncomeInvitations() {
    assertEquals("1", runAndReturnEntries(Observed.class).get("incomeInvitations"),
        "Resolved user did not carry the requested income invitations");
  }

  @Test
  @DisplayName("После теста пользователя нет в auth")
  void accountIsRemovedAfterTest() {
    Map<String, String> entries = runAndReturnEntries(Observed.class);
    assertFalse(new AuthAccount(requiredEntry(entries, "username"), requiredEntry(entries, "password")).exists(),
        "Account was not removed after the test");
  }

  @Test
  @DisplayName("После теста профиля нет в api")
  void profileIsRemovedAfterTest() {
    assertFalse(new ApiProfile(requiredEntry(runAndReturnEntries(Observed.class), "username")).exists(),
        "Profile was not removed after the test");
  }

  @Test
  @DisplayName("После теста профиля друга нет в api")
  void friendProfileIsRemovedAfterTest() {
    assertFalse(new ApiProfile(requiredEntry(runAndReturnEntries(Observed.class), "friend")).exists(),
        "Friend profile was not removed after the test");
  }

  @Test
  @DisplayName("После теста профиля пригласившего нет в api")
  void inviterProfileIsRemovedAfterTest() {
    assertFalse(new ApiProfile(requiredEntry(runAndReturnEntries(Observed.class), "inviter")).exists(),
        "Inviter profile was not removed after the test");
  }

  @Test
  @DisplayName("После упавшего теста профиля нет в api")
  void profileIsRemovedAfterFailedTest() {
    var failed = run(Failing.class);
    assertEquals(1, failed.testEvents().failed().count());
    String username = requiredEntry(entries(failed), "username");
    assertEquals("Probe target fails on purpose", failure(failed).getMessage());
    assertFalse(new ApiProfile(username).exists(),
        "Profile was not removed after the failed test");
  }

  @Test
  @DisplayName("Два параметра @User получают разных пользователей")
  void twoParametersGetDifferentUsers() {
    Map<String, String> entries = runAndReturnEntries(TwoUsers.class);
    assertNotEquals(entries.get("first"), entries.get("second"), "Two @User parameters got the same user");
  }

  @Test
  @DisplayName("Отрицательное число друзей валит тест до создания пользователя")
  void negativeFriendsFailTest() {
    assertInstanceOf(IllegalArgumentException.class, failure(NegativeFriends.class),
        "Negative friends count did not fail the test with IllegalArgumentException");
  }

  @Test
  @DisplayName("Отрицательное число исходящих заявок отклоняется до создания пользователя")
  void negativeOutcomeInvitationsFailTest() {
    assertInstanceOf(IllegalArgumentException.class, failure(NegativeOutcomeInvitations.class));
  }

  @Test
  @DisplayName("TestUser без @User не резолвится")
  void userWithoutAnnotationIsNotResolved() {
    assertInstanceOf(ParameterResolutionException.class, failure(Unannotated.class),
        "TestUser without @User was resolved");
  }

  @Test
  @DisplayName("@User в параметре @BeforeEach не резолвится")
  void userInBeforeEachIsNotResolved() {
    assertInstanceOf(ParameterResolutionException.class, failure(BeforeEachUser.class),
        "@User in @BeforeEach parameter was resolved");
  }

  @Test
  @DisplayName("Другое расширение получает пользователя по индексу, а после ошибки разрешения параметра он удаляется")
  void unresolvedUserIsAvailableByIndexAndRemovedAfterFailure() {
    var results = run(UnresolvedType.class);
    assertInstanceOf(ParameterResolutionException.class, failure(results));
    var entries = entries(results);
    assertEquals("true", entries.get("account"));
    assertFalse(new AuthAccount(requiredEntry(entries, "username"), requiredEntry(entries, "password")).exists());
  }

  private Map<String, String> runAndReturnEntries(Class<?> target) {
    var results = run(target);
    assertEquals(1, results.testEvents().succeeded().count(), target.getSimpleName());
    return entries(results);
  }

  @Test
  void readOnlyUserIsRemovedAfterTest() {
    String username = requiredEntry(runAndReturnEntries(ReadOnly.class), "username");
    assertFalse(new AuthAccount(username, "").exists());
    assertFalse(new ApiProfile(username).exists());
  }

  @Test
  void duplicateAuthorityFailsBeforeCreation() {
    assertInstanceOf(IllegalArgumentException.class, failure(DuplicateAuthority.class));
  }

  @ProbeTarget
  static final class ReadOnly {
    @Test
    void observe(TestReporter reporter, @User(authorities = READ) TestUser user) {
      assertTrue(new AuthorityGrant(user.username(), READ).exists());
      assertFalse(new AuthorityGrant(user.username(), WRITE).exists());
      assertTrue(new ApiProfile(user.username()).exists());
      reporter.publishEntry("username", user.username());
    }
  }

  @ProbeTarget
  static final class DuplicateAuthority {
    @Test
    void observe(@User(authorities = {READ, READ}) TestUser user) {
    }
  }

  @ProbeTarget
  static final class Observed {
    @Test
    void observe(TestReporter reporter, @User(friends = 1, incomeInvitations = 1) TestUser user) {
      TestUser friend = user.friends().getFirst();
      TestUser inviter = user.incomeInvitations().getFirst();
      reporter.publishEntry(Map.of(
          "username", user.username(),
          "password", user.password(),
          "friend", friend.username(),
          "inviter", inviter.username(),
          "friends", String.valueOf(user.friends().size()),
          "incomeInvitations", String.valueOf(user.incomeInvitations().size())));
      reporter.publishEntry(Map.of(
          "account", String.valueOf(new AuthAccount(user.username(), user.password()).exists()),
          "profile", String.valueOf(new ApiProfile(user.username()).exists()),
          "friendship", String.valueOf(
              new Friendship(user.username(), friend.username(), FriendshipStatus.ACCEPTED).exists()),
          "invitation", String.valueOf(
              new Friendship(inviter.username(), user.username(), FriendshipStatus.PENDING).exists())));
    }
  }

  @ProbeTarget
  static final class OutcomeInvitation {
    @Test
    void observe(TestReporter reporter, @User(outcomeInvitations = 1) TestUser user) {
      TestUser invitee = user.outcomeInvitations().getFirst();
      reporter.publishEntry(Map.of(
          "inviteeId", new ApiProfile(invitee.username()).id(),
          "invitee", invitee.username(),
          "outcomeInvitations", String.valueOf(user.outcomeInvitations().size()),
          "pending", String.valueOf(
              new Friendship(user.username(), invitee.username(), FriendshipStatus.PENDING).exists())));
    }
  }

  @ProbeTarget
  static final class Failing {
    @Test
    void fail(TestReporter reporter, @User TestUser user) {
      reporter.publishEntry("username", user.username());
      throw new IllegalStateException("Probe target fails on purpose");
    }
  }

  @ProbeTarget
  static final class TwoUsers {
    @Test
    void observe(TestReporter reporter, @User TestUser first, @User TestUser second) {
      reporter.publishEntry(Map.of("first", first.username(), "second", second.username()));
    }
  }

  @ProbeTarget
  static final class NegativeFriends {
    @Test
    void observe(@User(friends = -1) TestUser user) {
    }
  }

  @ProbeTarget
  static final class NegativeOutcomeInvitations {
    @Test
    void observe(@User(outcomeInvitations = -1) TestUser user) {
    }
  }

  @ProbeTarget
  static final class Unannotated {
    @Test
    void observe(TestUser user) {
    }
  }

  @ProbeTarget
  static final class BeforeEachUser {
    @BeforeEach
    void prepare(@User TestUser user) {
    }

    @Test
    void observe() {
    }
  }

  static final class UserTakenByIndex implements BeforeTestExecutionCallback {
    @Override
    public void beforeTestExecution(ExtensionContext context) {
      TestUser user = UserExtension.user(context, 0);
      context.publishReportEntry(Map.of(
          "username", user.username(),
          "password", user.password(),
          "account", String.valueOf(new AuthAccount(user.username(), user.password()).exists())));
    }
  }

  @ProbeTarget
  @ExtendWith(UserTakenByIndex.class)
  static final class UnresolvedType {
    @Test
    void observe(@User String user) {
    }
  }
}
