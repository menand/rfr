package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.db.ApiProfile;
import io.student.rangiffler.data.db.AuthorityGrant;
import io.student.rangiffler.data.fixture.SingleUserFixture;
import io.student.rangiffler.domain.Authority;
import io.student.rangiffler.jupiter.annotation.User;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("db")
class SingleUserFixtureTest {
  @Test
  void failedInsertPreservesOriginalUser(@User TestUser owner) {
    try (var duplicate = new SingleUserFixture(owner)) {
      assertThrows(DuplicateKeyException.class, duplicate::create);
    }
    assertTrue(new ApiProfile(owner.username()).exists());
    assertTrue(new AuthorityGrant(owner.username(), Authority.WRITE).exists());
  }

  @Test
  void concurrentRegistrationWithAnotherPasswordSurvivesCleanup() {
    TestUser owner = TestUser.unique();
    TestUser other = new TestUser(owner.username(), owner.password() + "X");
    try (var original = new SingleUserFixture(owner)) {
      try (var registration = SingleUserFixture.forRegistration(other)) {
        original.create();
      }
      assertTrue(new ApiProfile(owner.username()).exists());
      assertTrue(new AuthorityGrant(owner.username(), Authority.WRITE).exists());
    }
  }

  @Test
  void registrationCannotClaimExistingUser(@User TestUser owner) {
    assertThrows(IllegalStateException.class, () -> SingleUserFixture.forRegistration(owner));
    assertTrue(new ApiProfile(owner.username()).exists());
    assertTrue(new AuthorityGrant(owner.username(), Authority.WRITE).exists());
  }
}
