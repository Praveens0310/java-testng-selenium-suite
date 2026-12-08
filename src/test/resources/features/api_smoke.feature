Feature: API smoke tests
  The JSONPlaceholder public API should answer the calls the dashboard's
  data layer depends on: single-resource reads, filtered lists, and a
  missing resource returning 404.

  Scenario: A single post can be read
    When I GET "/posts/1"
    Then the response status is 200
    And the response has "id" equal to 1

  Scenario: Posts can be filtered by user
    When I GET "/posts?userId=1"
    Then the response status is 200
    And the response contains 10 items

  Scenario: A missing post returns 404
    When I GET "/posts/999999"
    Then the response status is 404
