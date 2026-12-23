Feature: Calculate leave days (complete)
  Spec: specman://uc331#4f6d2e91,3

  Background:
    Given these working locations
      | working location | federal state       |
      | Paderborn        | Nordrhein-Westfalen |
      | Berlin Mitte     | Berlin              |

  Rule: Only work days count as leave days
    Spec: specman://uc331#1d94b6f0,3.1.1

    Scenario Outline: Single day
      Given the employee works at <working location>
      When the employee requests <date>
      Then <leave days> leave days are needed

      Examples:
        | day type    | holiday                | working location | date                  | leave days |
        | Mon-Fri     | none                   | Paderborn        | Monday, 16.03.2026    | 1          |
        | Mon-Fri     | in own state           | Paderborn        | Thursday, 04.06.2026  | 0          |
        | Mon-Fri     | only in another state  | Berlin Mitte     | Thursday, 04.06.2026  | 1          |
        | Saturday    | none                   | Paderborn        | Saturday, 21.03.2026  | 0          |
        | Saturday    | in own state           | Paderborn        | Saturday, 03.10.2026  | 0          |
        | Saturday    | only in another state  | Paderborn        | Saturday, 31.10.2026  | 0          |
        | Sunday      | none                   | Paderborn        | Sunday, 22.03.2026    | 0          |
        | Sunday      | in own state           | Paderborn        | Sunday, 01.11.2026    | 0          |
        | Sunday      | only in another state  | Berlin Mitte     | Sunday, 01.11.2026    | 0          |

    Example: Holiday on a weekend is not subtracted twice
      Given the employee works at Paderborn
      When the employee requests Friday, 02.10.2026 to Monday, 05.10.2026
      Then 2 leave days are needed

    Example: Period starts on a weekend
      Given the employee works at Paderborn
      When the employee requests Saturday, 21.03.2026 to Wednesday, 25.03.2026
      Then 3 leave days are needed

    Example: Period without any work day
      Given the employee works at Paderborn
      When the employee requests Saturday, 21.03.2026 to Sunday, 22.03.2026
      Then the system shows a hint
      And the Request button stays disabled
