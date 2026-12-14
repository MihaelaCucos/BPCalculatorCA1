@acceptance
Feature: Blood pressure categorization
  As a user of the blood pressure calculator
  I want readings categorized according to their values
  So that I can see the corresponding blood pressure category

  Scenario Outline: Categorize valid blood pressure readings in the browser
    Given I have opened the blood pressure calculator
    When I submit a reading with systolic <systolic> and diastolic <diastolic>
    Then the calculator displays category "<category>"

    Examples:
      | systolic | diastolic | category                |
      | 89       | 59        | Low Blood Pressure      |
      | 100      | 60        | Ideal Blood Pressure    |
      | 120      | 79        | Pre-High Blood Pressure |
      | 80       | 80        | Pre-High Blood Pressure |
      | 75       | 95        | High Blood Pressure     |
      | 140      | 70        | High Blood Pressure     |

  Scenario: Show validation for an out-of-range reading
    Given I have opened the blood pressure calculator
    When I submit a reading with systolic 69 and diastolic 60
    Then the calculator displays validation message "Invalid Systolic Value"
    And result history is empty

  Scenario: Keep successful calculations in browser history
    Given I have opened the blood pressure calculator
    When I submit a reading with systolic 120 and diastolic 79
    And I return to the calculator
    Then result history contains "120 / 79 mmHg" and a timestamp
    When I clear result history
    Then result history is empty
