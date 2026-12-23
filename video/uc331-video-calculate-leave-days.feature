Feature: Calculate leave days

  Example: Workday
    Given the employee works at Paderborn
    When the employee requests Monday, 16.03.2026
    Then 1 leave day is needed

  Example: Weekend
    Given the employee works at Paderborn
    When the employee requests Saturday, 21.03.2026
    Then 0 leave days are needed

  Example: Regional Holiday
    Given the employee works at Munich
    When the employee requests Thursday, 04.06.2026
    Then 0 leave days are needed
