# Review Buddy Requirements

This document derives implementable use cases from the [Product Requirements Document](PRD.md). Where the PRD leaves detail open (its "Open Questions"), the screens in the [`mockup`](../mockup/) directory are used as the source of concrete behavior (fields, labels, messages, layout). Where the PRD and the mockups disagree or stay silent, the gap is called out under [Open Points](#open-points) instead of being decided here.

**Out of scope** (PRD section 6): payments, featured listings, advanced moderation, and a mobile app. These are not covered by any use case.

**Status meaning:**

- `NOT_IMPLEMENTED` — no work has been done for the use case.
- `IN_PROGRESS` — implementation has started but acceptance criteria are not all met.
- `COMPLETED` — all acceptance criteria are met and verified.

## Use Case Summary

| UseCase ID | Use Case Title                                  | Status          |
|------------|-------------------------------------------------|-----------------|
| UC-001     | Register an Account                             | COMPLETED       |
| UC-002     | Log In and Log Out                              | COMPLETED       |
| UC-003     | Submit a Product                                | COMPLETED       |
| UC-004     | Browse Public Products                          | COMPLETED       |
| UC-005     | Search and Filter Products                      | COMPLETED       |
| UC-006     | View a Product Page                             | COMPLETED       |
| UC-007     | Submit a Structured Review                      | COMPLETED       |
| UC-008     | View Product Reviews                            | IN_PROGRESS     |
| UC-009     | View Rating Summary and Distribution            | NOT_IMPLEMENTED |
| UC-010     | Generate an AI Summary of Product Reviews       | NOT_IMPLEMENTED |
| UC-011     | View an AI Summary or Its Unavailable Message   | NOT_IMPLEMENTED |

## Detailed Use Cases

### UC-001 — Register an Account

- **Status:** COMPLETED
- **Depends On:** None
- **Description:** A visitor creates an account with a name, email and password so they can submit products and write reviews (mockup: `registration.html`).
- **Acceptance Criteria:**
  - The registration form requires name, email and password.
  - Submitting valid data creates an account and redirects the visitor to the login page.
  - Submitting with a missing field or an invalid email format is rejected with a validation message and no account is created.
  - Registering with an email that already belongs to an account is rejected and no second account is created.
  - The registration page links to the login page ("Already have an account? Log in").
  - The registration page is accessible without being logged in.

### UC-002 — Log In and Log Out

- **Status:** COMPLETED
- **Depends On:** UC-001
- **Description:** A registered user authenticates with email and password and can end the session, gaining access to actions that require an identity (mockup: `login.html`, user menu "Log out").
- **Acceptance Criteria:**
  - The login form requires email and password.
  - Valid credentials start an authenticated session and redirect the user to the products list.
  - Invalid credentials are rejected with an error message and no session is started.
  - The login page links to registration ("New here? Create an account").
  - Selecting "Log out" ends the session and returns the user to the home page.
  - After logging out, the product list and product pages remain viewable.
  - Authenticated pages show a user menu with the log-out action; anonymous pages show a "Log in" link.

### UC-003 — Submit a Product

- **Status:** COMPLETED
- **Depends On:** UC-002
- **Description:** A logged-in maker submits a product for public feedback by providing its details; once submitted, the product page is public (mockup: `submit-product.html`).
- **Acceptance Criteria:**
  - The form collects name, tagline, product URL, category, description and an optional cover image URL.
  - Name, tagline, URL, category and description are required; the cover image URL is optional.
  - The tagline is limited to 100 characters; longer input is rejected.
  - The product URL must be a valid URL; an invalid URL is rejected.
  - The category must be one of: Productivity, Design, Finance, Developer tools, Writing, Logistics, Other.
  - A valid submission creates the product, records the submitting user as its maker and the submission date, and makes it publicly visible.
  - The form states that products are public once submitted and that no login is required to read them.
  - An invalid submission is rejected with validation messages and no product is created.
  - A user who is not logged in cannot submit a product and is directed to log in.

### UC-004 — Browse Public Products

- **Status:** COMPLETED
- **Depends On:** UC-003
- **Description:** Any visitor, logged in or not, browses the list of all submitted products (mockup: `products.html`, home page "latest products").
- **Acceptance Criteria:**
  - The products list is accessible without logging in.
  - Each product card shows name, tagline, category, average rating and review count.
  - Each card links to that product's page.
  - A product with no reviews is listed and shows no average rating, only a zero review count. (See Open Points.)
  - When no products exist, the list shows an empty state rather than an error.

### UC-005 — Search and Filter Products

- **Status:** COMPLETED
- **Depends On:** UC-004
- **Description:** A visitor narrows the product list by free-text search or by category (mockup: search box and category buttons "All", "Productivity", "Design", "Developer tools", ...).
- **Acceptance Criteria:**
  - Entering search text shows only products whose content matches the text.
  - Selecting a category shows only products in that category.
  - Selecting "All" removes the category filter.
  - Search text and category filter can be combined.
  - When no product matches, a "no results" state is shown.
  - Search and filtering are available without logging in.

### UC-006 — View a Product Page

- **Status:** COMPLETED
- **Depends On:** UC-003
- **Description:** Any visitor opens a product's public page to see what it is and who made it (mockup: `product.html`, `product-new.html`).
- **Acceptance Criteria:**
  - The page is accessible without logging in.
  - The page shows category, name, tagline, a link to the product URL that opens in a new tab, the maker's name and how long ago it was submitted.
  - The page shows the product description.
  - The page links back to the products list.
  - A request for a non-existent product returns a not-found page.
  - The page shows a "Write a review" action leading to UC-007.

### UC-007 — Submit a Structured Review

- **Status:** COMPLETED
- **Depends On:** UC-002, UC-006
- **Description:** A logged-in user reviews a product by giving a star rating, what they liked and what could be improved (mockup: `write-review.html`).
- **Acceptance Criteria:**
  - The review form names the product being reviewed.
  - The form collects a star rating, a "what you liked" text and a "could be improved" text.
  - The rating is a whole number from 1 to 5 stars. (See Open Points.)
  - All three fields are required; a missing rating or empty text is rejected with a validation message and no review is saved.
  - A valid submission saves the review linked to the product and the reviewer, with the submission time, and returns the user to the product page where the review is visible.
  - Cancelling returns the user to the product page without saving anything.
  - A user who is not logged in cannot submit a review and is directed to log in.

### UC-008 — View Product Reviews

- **Status:** IN_PROGRESS
- **Depends On:** UC-007
- **Description:** Any visitor reads the reviews written for a product (mockup: review list on `product.html`).
- **Acceptance Criteria:**
  - Reviews are visible without logging in.
  - Each review shows the reviewer's display name, how long ago it was written, the "What they liked" text and the "Could be improved" text.
  - Reviews are listed most recent first.
  - The page indicates how many reviews are shown out of the total (e.g. "Showing 5 of 12 reviews") when not all are displayed. (See Open Points.)
  - A product with no reviews shows no review entries and does not error.

### UC-009 — View Rating Summary and Distribution

- **Status:** NOT_IMPLEMENTED
- **Depends On:** UC-007
- **Description:** Any visitor sees the product's average rating, review count and the share of reviews at each star level (mockup: rating panel on `product.html`).
- **Acceptance Criteria:**
  - The panel shows the average rating out of 5, rounded to one decimal place, and "Based on N reviews".
  - The panel shows, for each of 5★ to 1★, the percentage of reviews with that rating.
  - A star level with no reviews shows 0%.
  - The average rating and review count update after a new review is submitted.
  - The same average and review count appear on the product's card in the products list (UC-004).

### UC-010 — Generate an AI Summary of Product Reviews

- **Status:** NOT_IMPLEMENTED
- **Depends On:** UC-007
- **Description:** The system produces an AI-generated summary of a product's reviews to help makers understand overall feedback. A summary is only generated once the product has at least 3 reviews (mockup: `product-new.html`: "needs at least 3 reviews").
- **Acceptance Criteria:**
  - No summary is generated for a product with fewer than 3 reviews.
  - Once a product has at least 3 reviews, a summary based on all of its reviews is generated.
  - The summary records the number of reviews it was generated from (shown as "Generated from N reviews").
  - Adding a review to a product that already has a summary triggers regeneration, so the summary reflects all reviews.
  - If generation fails, the review submission itself still succeeds.
  - If generation fails and a previous summary exists, the previous summary remains visible.

### UC-011 — View an AI Summary or Its Unavailable Message

- **Status:** NOT_IMPLEMENTED
- **Depends On:** UC-006, UC-010
- **Description:** Any visitor sees the product's AI summary on its page, or an explanation when none exists yet (mockup: AI summary panel on `product.html` and `product-new.html`).
- **Acceptance Criteria:**
  - The AI summary is visible without logging in.
  - When a summary exists, the page shows it labeled "AI Summary" with "Generated from N reviews".
  - When no summary exists, the page shows "AI summary not available yet."
  - When the product has fewer than 3 reviews, the unavailable message also states that at least 3 reviews are needed and how many the product currently has (e.g. "needs at least 3 reviews ... It currently has 2.").

## Open Points

These PRD open questions are not resolved by the PRD or mockups and are therefore not turned into requirements:

- **Reviewing own product:** the PRD asks whether makers can review their own products; the mockups do not say.
- **Edit/delete reviews and maker replies:** the PRD asks whether reviewers can edit or delete reviews and whether makers can respond; no mockup shows either, so neither is specified.
- **Spam/abuse prevention:** no mechanism is defined beyond requiring login to submit.
- **Rating range:** the mockup home page says "rate it from 0 to 5", while the review form offers 1–5 stars and the distribution shows 5★–1★. UC-007 follows the form (1–5).
- **Review pagination:** the product page shows "Showing 5 of 12 reviews", but how the remaining reviews are reached (paging, "load more") is not shown.
- **Products with no reviews:** the PRD asks how they are presented; the mockup shows only the AI-summary message for a product with 2 reviews, and no card layout for zero reviews.
- **Login required to submit/review:** the PRD leaves this open; the mockups only show a logged-in navigation on those pages, and UC-003/UC-007 assume login is required.
- **Search matching:** which product fields free-text search covers is not specified.
- **Category filter list:** the products page shows only some categories as filter buttons, while the submit form lists seven.
