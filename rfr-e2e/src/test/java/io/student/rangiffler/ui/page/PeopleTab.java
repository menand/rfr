package io.student.rangiffler.ui.page;

public enum PeopleTab {
  FRIENDS("Friends", "GetFriends"),
  ALL_PEOPLE("All People", "GetPeople"),
  OUTCOME_INVITATIONS("Outcome invitations", "GetOutcomeInvitations"),
  INCOME_INVITATIONS("Income invitations", "GetInvitations");

  private final String title;
  private final String operation;

  PeopleTab(String title, String operation) {
    this.title = title;
    this.operation = operation;
  }

  public String title() {
    return title;
  }

  String operation() {
    return operation;
  }
}
