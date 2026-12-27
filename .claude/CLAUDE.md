    
## Stack
- Java 25
- Spring Boot 4.1.1
- Maven
- MySQL

## Package Structure
Base package: `org.ebi.sportbets`

Sub-packages:
- `controller`
- `service`
- `repository`
- `entity`
- `dto`
- `exception`
- `config`

## Architecture Rules
- Always use DTOs in controllers — never expose entities directly.
- All business logic lives in the service layer — keep controllers thin.
- Centralised exception handling via `GlobalExceptionHandler`.
- All endpoints are served under `/bulitipper/api/v1/` (see `rules/api-design.md`).


## Things to Avoid
- No System.out.println — use SLF4J logger
- No wildcard imports
- No magic strings — use constants or enums

## Lombok
- `@RequiredArgsConstructor` for injection everywhere (with `final` fields). No `@Autowired`.
- Entities: `@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor`.
- DTOs: `@Data @Builder @NoArgsConstructor @AllArgsConstructor`.

## Exceptions
All handled in `GlobalExceptionHandler`, returning `ErrorResponse` JSON:

| Exception                    | HTTP Status |
|------------------------------|-------------|
| `ResourceNotFoundException`  | 404         |
| `BusinessRuleException`      | 422         |
| `DuplicateResourceException` | 409         |
| `AccessDeniedException`      | 403         |

## Database
- MySQL, database `bulitipper2`.


## JPA & Query Standards
- No FetchType.EAGER on @OneToMany or @ManyToMany
- All @OneToMany relationships must use @EntityGraph at query level
- No child collection access inside loops — always fetch upfront
- Every foreign key column must have an index
- Any WHERE clause column on a table >1000 rows needs an index



## Commands
- Run: `./mvnw spring-boot:run`
- Test: `./mvnw test`
- Compile check: `./mvnw clean compile`
