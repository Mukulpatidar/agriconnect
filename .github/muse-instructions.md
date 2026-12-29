# Muse project instructions

1. `blueprint.pdf` in the project root is the single source of truth. Read it before any feature work.
2. Build only features marked "Agreed / included" or "Optional".
   - `Proposed / pending` and `Later possibility` items are future scope.
   - Never build weighment, delivery updates, GPS tracking, weather, community features,
     government schemes, or AI matching unless explicitly requested.
3. Never build land ownership documents, public auction/bidding, compulsory negotiation,
   or a daily crop diary.
4. Stack: Java 17, Spring Boot 3, Spring Security + JWT, Spring Data JPA, MySQL
   (H2 for development), React, and Vite.
5. Use the backend architecture `controller -> service -> repository`, with DTOs for APIs,
   Bean Validation, a global exception handler, and ownership/participant authorization
   on every private endpoint.
6. Never place secrets in code. Configure secrets only through environment variables.
7. Keep sample data clearly labelled as sample data.
8. After each task, run the relevant build/tests, fix errors, and summarize changed files.

I confirm that I will follow these rules in every task.
