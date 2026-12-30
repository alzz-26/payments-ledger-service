# Concepts

What I learned while building this project, one milestone at a time. Rows marked ✍️ are things I found myself.

## M0: Skeleton

### Spring Boot basics
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Layers | Controller (HTTP in and out) → Service (business rules, transactions) → Repository (database) | The service is not a wrapper around the repository. It holds the rules and the `@Transactional` boundary that spans several repositories |
| Dependency injection | Spring creates objects (beans) and passes them in through the constructor; you never write `new` | Easy to swap in fakes for tests; loose coupling |
| Beans are singletons | One instance is created at startup by **component scanning** (the main class's package and its subpackages) and shared by every request | Tomcat calls it from many threads, so **never keep request data in fields**. A class outside the scanned package isn't found, which shows up as a 404 |
| `@RestController` | `@Controller` + `@ResponseBody`: return values become the response body | Jackson turns objects, maps and records into JSON automatically |
| `Map.of(...)` | Immutable map factory (Java 9+), up to 10 pairs, no nulls | Immutable means thread-safe and can't change by accident. `Map.entry` creates a single pair, not a map. Use records for real response types |
| Embedded Tomcat | The web server is a library inside the jar; `java -jar app.jar` runs everything | Jar = server inside the app; War = deploy into a separately installed Tomcat (the old way) |
| `javax` → `jakarta` | Java EE moved to the Eclipse Foundation and its packages were renamed (Jakarta EE 9) | Tomcat 9 = `javax`, Tomcat 10.1+ = `jakarta`. Mixing them gives class-not-found errors. Boot 3+ is `jakarta` only |
| Starter parent | `spring-boot-starter-parent` picks compatible versions for every library | A hand-written pom with hand-picked versions drifts apart and breaks |
| `mvnw` wrapper | A script that downloads the right Maven version automatically | No Maven install needed; everyone (and CI) builds with the same version |
| Properties vs YAML | Two formats for the same config | Properties is flat and safe; in YAML, indentation matters |
| Java LTS | Long-term support releases: 17, 21, 25 | A JDK only compiles for its own version or older (JDK 22 can build 21, not 25) |

### Database
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Flyway | Versioned SQL migrations (`V1__init.sql`), run at startup and recorded in `flyway_schema_history` with a checksum | Name it with **two underscores**, otherwise the file is silently skipped. **Never edit a migration that has run**; add a new one |
| `ddl-auto=validate` | Hibernate only checks that entities match the tables | `update` changes tables silently, with no history and no safe renames or drops. Flyway owns the schema |
| Postgres in Docker Compose | `docker compose up -d` starts the same database for everyone | A named volume keeps data across restarts; nothing is installed on the PC |

### Running and debugging
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Ping vs health | `/api/ping` = the app is alive; `/actuator/health` = the app **and** its dependencies (DB) are up, otherwise 503 | Load balancers and Kubernetes use liveness/readiness probes. A dead app's "error" is no response at all |
| Default errors | Spring returns 404 (wrong path), 405 (wrong method) and 500 (exception) as JSON | Custom errors come later with `@RestControllerAdvice` + ProblemDetail (RFC 9457) |
| Stack traces | Read the **last** `Caused by:` first | Everything above it is a chain of consequences |
| JVM flags | `-D` + property name + `=value`, e.g. `-Duser.timezone=UTC` | Without the leading `-`, the JVM treats the text as the main class name |
| UTC everywhere | Store and process time in UTC; convert only for display | One timeline on every server, no daylight-saving gaps. Also fixed the `Asia/Calcutta` connection error |
| CLI vs editor | The `./mvnw` build is the source of truth | If the CLI builds but the editor complains, reload the project or clean the editor workspace |
| Save before building | The build reads the file on disk, not what's open in the editor | A classic "but I fixed it!" moment |
| Conventional Commits | `type: imperative summary` with types `feat`, `fix`, `docs`, `chore`, `test`, `refactor` | Small, focused commits make history and reviews easy to read |

## M1a: Accounts and the ledger schema

| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Never `UPDATE balance` | Store every money movement as an immutable row; **balance = SUM(entries)** | Gives a full audit trail. Mistakes are fixed with a new correcting entry, never by editing an old one |
| Double entry | Every transaction has ≥2 entries that **sum to zero**; money moves *from* one account *to* another | A sum other than zero means a bug, and that can be checked automatically. Deposits come from a `SYSTEM` account (the outside world) |
| Debit / credit | The accountants' names for the two sides | Here represented as signed amounts (− / +) |
| No `double` for money | `0.1 + 0.2 = 0.30000000000000004` | Use minor units (`long` paise, `BIGINT`) or `BigDecimal` (`NUMERIC`). Minor units are simpler; you need to know each currency's decimals (JPY 0, KWD 3) |
| JPA entity rules | `@Entity`, `@Id`, a no-arg constructor (can be `protected`), not `final` | JPA builds and proxies entities itself, so **records can't be entities** |
| `@GeneratedValue(IDENTITY)` | The database generates the id (`GENERATED ALWAYS AS IDENTITY`) | The id only exists after the insert |
| `@Enumerated(EnumType.STRING)` | Stores the enum's name, e.g. `'USER'` | `ORDINAL` stores 0, 1, 2…, so reordering or inserting an enum value silently corrupts existing data |
| `@ManyToOne(fetch = LAZY)` | Each entry belongs to one account and one transaction; they're loaded only when used | Eager loading everywhere leads to slow, huge queries |
| `Instant` ↔ `TIMESTAMPTZ` | A UTC point in time in both Java and Postgres | Follows from the UTC decision |
| DB constraints | `UNIQUE(owner, currency)`, foreign keys, `CHECK (amount <> 0)`, `NOT NULL` | The database is the last line of defence; constraints catch bugs that application code misses |
| Index | Speeds up lookups such as `WHERE account_id = ?` | Balances are queried per account all the time |
| Package by feature | Everything for one feature (`ledger/`) lives in one package, not split into `entities/`, `repositories/`… | One place to understand a feature; add subfolders only past ~10–15 files |
| Domain concept vs role | **Concept** = a real-world business thing that exists without software (`Account`, `LedgerEntry`, `Transfer`), named after the thing. **Role** = a job a class does in the software for a concept, named thing + job suffix (`AccountRepository` stores it, `AccountController` handles HTTP, `LedgerService` holds the business logic, `DepositRequest` / `AccountResponse` are the API input and output shapes) | No `AccountEntity`: don't name the core concept after its storage mechanism. Test: would an accountant use the word? Analogy: a hospital *patient* (concept) vs *receptionist, nurse, billing clerk* (roles) |
| Entity ≠ API response | `Account` mirrors the DB table; `AccountResponse` is the contract with API clients | Returning entities directly means a DB change breaks the API and can leak internal fields. Keeping them separate lets each change independently |

### Learned while building M1a
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Spring Data repositories | `interface AccountRepository extends JpaRepository<Account, Long>`; Spring writes the implementation at startup | You get `save`, `findById`, `findAll`… for free. It must be an **interface**; `@Repository` is optional |
| Relations vs raw ids | `@ManyToOne Account account` + `@JoinColumn(name = "account_id")`, not `Long accountId` | Type safety: with three `Long` parameters in a row, a swap compiles and money goes to the wrong account; with real types it doesn't compile. With `LAZY`, `getAccount().getId()` doesn't run a query |
| camelCase ↔ snake_case | Spring Boot maps `transactionType` to the `transaction_type` column automatically | `@Column(name = …)` is only needed when the names really differ |
| NULL passes CHECK | `CHECK (amount != 0)` with NULL is "unknown", which counts as a pass | Always pair a CHECK with `NOT NULL` |
| Transactional DDL | Postgres runs each migration inside a transaction | A failing migration rolls back completely: fix the file and rerun. MySQL and Oracle can't do this |
| Hibernate `@Check` | Only used when **Hibernate** generates the tables | With Flyway it does nothing. Constraints belong in the SQL migration |
| `ddl-auto=validate` | At startup, Hibernate compares entities with the real tables and refuses to start on any mismatch | Catches Java/SQL drift immediately (e.g. `missing column [type]`) |
| The never-edit-migrations rule | It protects **shared** history: teammates, CI, production. Flyway checksums include comments | Unshared local work: reset with `docker compose down -v` (deletes all local data!) and edit. Shared: add a new migration, e.g. `ALTER TABLE … RENAME COLUMN …` |
| Connection refused vs rejected | "Refused" = nothing is listening on the port (the DB isn't running); "FATAL: …" = the DB answered and said no | Different symptom, different cause: check the container first vs check the config |

**Questions I should be able to answer:**
1. Why `EnumType.STRING` and not `ORDINAL`?
2. Why is there no `balance` column on `accounts`?
3. What should happen if someone tries to `UPDATE` or `DELETE` a ledger entry?

## M1b: Deposits and the derived balance

### Records and DTOs
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| `record` keyword | Declares an immutable data carrier (Java 16+), like `class` / `enum` / `interface` declare their kinds of type | `public record DepositRequest(long amount) {}` generates the `private final` field, the constructor, the accessor `amount()` (no `get`), `equals`, `hashCode` and `toString` |
| Records as DTOs | Requests and responses are records; they only carry data between HTTP and the service and **never touch SQL** | Jackson maps JSON keys to component names (`{"amount":…}` → `amount`), so the names must match. One public record per file |
| Record vs entity | Record = API shape (Jackson, immutable). Entity = DB shape (Hibernate, mutable, no-arg constructor) | That's why records can't be entities. The service converts between them |
| Record methods | records use x(). entities/normal classes use getX() | records are used for transfer of data, so do not get confused and write getX() |

### Spring Data repositories: interface vs your own class
| | `interface … extends JpaRepository<Account, Long>` ✅ | Your own `class AccountRepository` |
|---|---|---|
| Who writes the code | **Spring generates** the implementation at startup (a proxy) | You write every method with `EntityManager` or JDBC |
| What you get | `save`, `findById`, `findAll`, `delete`, `count`… plus queries derived from method names | Only what you write yourself |
| Custom queries | Method name (`findByTypeAndCurrency`) or `@Query("JPQL…")` | Hand-written SQL strings |
| Gotcha | It must be an **interface**; an empty `class` compiles but does nothing | Lots of boilerplate, easy to get wrong |

| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Derived queries | Spring builds the query from the method name: `findByTypeAndCurrency(type, currency)` → `where type = ? and currency = ?` | Returns `Optional<…>` for "zero or one" results |
| JPQL `@Query` | Queries **entities and fields** (`e.account.id`), not tables and columns | `SUM` over zero rows is **NULL**, so wrap it in `coalesce(…, 0)` |

### Service layer
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| `@Transactional` | Wraps a service method in one DB transaction: all writes commit together or none do | A deposit writes 3 rows; without it a crash halfway leaves a ledger that doesn't sum to zero. Rolls back on unchecked exceptions by default. ⚠️ Calling it from **inside the same class** skips the proxy, so there's no transaction |
| Constructor injection | Dependencies come in through the constructor into `private final` fields | Explicit, immutable, and easy to test with fakes. No field `@Autowired` |
| Thin controller | Each method: take the request → call **one** service method → wrap the result | Business rules (anything about money) live in the service |

### HTTP methods
| Method | Meaning | Idempotent? | In this project |
|---|---|---|---|
| `GET` | Read; changes nothing | ✅ | `GET /api/accounts/{id}` |
| `POST` | Create something new or trigger an action; the server picks the id | ❌ two calls = two deposits | Create an account, make a deposit |
| `PUT` | **Replace** the whole resource at a URL the client already knows | ✅ same call twice = same result | Not needed: accounts and ledger entries are never replaced |
| `PATCH` | Change part of a resource | Usually not | Not needed |
| `DELETE` | Remove | ✅ | Never for ledger data: corrections are new entries |

Idempotent means repeating the request has the same effect as sending it once. POST isn't, which is why M4 adds an `Idempotency-Key` header to make retried deposits and transfers safe.

## M2a: Exchange rates

### BigDecimal and rates
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| `BigDecimal` | Exact decimal numbers, used for rates (`NUMERIC(19,8)` in SQL) | Create from a String (`new BigDecimal("0.1")`), never from a double; compare with `compareTo`, not `equals`; it's immutable, so use the returned value; division needs a scale and a `RoundingMode` |
| Scale vs precision | `123.4500` has precision 7 (total digits) and scale 4 (digits after the point) | `NUMERIC(19,8)` = up to 19 digits, 8 after the point. Seen live: the PUT response showed `95.0` (the value as sent), the GET showed `95.00000000` (read back from the column with scale 8). Same number, different scale, so `equals` says false and `compareTo` says 0 |
| Instant precision | Java `Instant` has nanoseconds; Postgres `TIMESTAMPTZ` stores microseconds | Seen live: `…33.354488500Z` in the PUT response vs `…33.354489Z` from the DB. Don't compare timestamps that went through the DB with `equals` |
| Directional rates | INR→USD and USD→INR are separate rows; `rate(A→B) × rate(B→A)` is just under 1 | The gap is the **spread** (the provider's margin) |
| Fee in minor units | Flat fee stored as `BIGINT` in minor units of the base currency (`200` = $2.00) | Money amounts stay exact integers (DECISIONS #6); only the rate is a decimal |

### Optional and JPA updates
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Optional is never null | It's either *empty* or holds a value | `if (opt == null)` is always false; unwrap with `orElseThrow`, `orElseGet`, `isPresent()/get()` or `map` |
| `orElseGet` vs `orElseThrow` vs `map` | `orElseGet` = value or create one; `orElseThrow` = value or error; `map` = transform only if present | `orElseGet` never returns null, so a null check after it is dead code. The lambdas run **only when needed** |
| Managed entity / dirty checking | An entity loaded inside `@Transactional` is tracked; at commit Hibernate compares it and runs the `UPDATE` itself | No `save()` needed to update a loaded entity, but without the transaction the change is lost |
| `save()` new vs existing | New entity → `persist` (INSERT); already-managed → `merge`, which does nothing extra | Calling it on a managed entity isn't harmful, just redundant |
| Upsert | "Insert, or update if it exists". In Postgres: `INSERT … ON CONFLICT … DO UPDATE` | One statement and race-safe; the JPA find-then-save version can race when two requests create the same new pair |
| Stream + method reference | `findAll().stream().map(this::toResponse).toList()` | `this::toResponse` is shorthand for `rate -> toResponse(rate)`. A plain loop does the same |

### API design
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| PUT as upsert | `PUT /api/admin/rates/{base}/{quote}` creates or replaces the pair | Idempotent: sending it twice gives the same result. Strictly 201 on create, 200 on update |
| Paths combine | A method's `@GetMapping("/x")` is **added to** the class's `@RequestMapping("/api/rates")` | Writing the full path on the method gives `/api/rates/api/...`. Separate prefixes (`/api/admin`) need their own controller |
| Plural resource names | `/api/rates`, `/api/admin/rates`, `/api/accounts` | One convention everywhere; singular vs plural mismatches cause 404s |
| Validating path variables | `@PathVariable @Pattern(regexp = "^[A-Z]{3}$") String base` | Spring 6.1+ validates method parameters automatically and returns 400. Otherwise bad input reaches the DB and comes back as a misleading 409 |
| `HttpStatus` vs `int` vs `HttpStatusCode` | `HttpStatus.NOT_FOUND` (enum), `404` (int overload), `HttpStatusCode.valueOf(404)` (interface) | Prefer the enum for readability. Replace deprecated constants (`UNPROCESSABLE_ENTITY` → `UNPROCESSABLE_CONTENT`) rather than suppressing the warning |
| Mutable config vs immutable ledger | Rates are updated in place; ledger entries never are | So a conversion must **store the rate it used** (M2b) |

### Environment
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Port already in use | Only one program can listen on a port; another project's container mapped 8080 | Find the owner with `Get-NetTCPConnection -LocalPort 8080` → `Get-Process -Id …`; if it's `com.docker.backend`, check `docker ps`. Fix: stop that container or set `server.port` |

## M2b: Currency conversion

### The conversion in the ledger
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Two meanings of "transaction" | `@Transactional` = a **database** transaction (all writes commit or roll back together); `LedgerTransaction` = a **business event**, one row in `ledger_transactions` | One `@Transactional` method creates one `LedgerTransaction` header plus its entries and receipt |
| Balanced per currency | Dollars and rupees can't be added, so each currency's entries must sum to 0 on their own | $100 → INR: USD −10000 / +200 FEE / +9800 SYSTEM; INR −862400 SYSTEM / +862400 user. Verified with `GROUP BY currency` |
| Fee account | A separate `FEE` account type per currency collects fees | Fee income is visible as its own balance instead of being mixed into SYSTEM |
| Header → entries + receipt | The header is saved first; entries and the `conversions` row both point to it through `transaction_id` | In JPA you pass the saved object (`new LedgerEntry(tx, …)`); Hibernate writes the foreign key. `IDENTITY` ids exist right after `save()` |
| Entries vs receipt | Entries = **what moved** (balances come from them); `conversions` row = **how it was calculated** (rate, fee, amounts) | Rates change later, so the rate used must be stored with the conversion |
| Reconciliation query | Join the receipt to its entries and look for rows that disagree (`-e.amount <> c.source_amount`) | Empty result = consistent. A standard check in payment systems |
| Rounding | `BigDecimal.valueOf(x).multiply(rate).setScale(0, RoundingMode.DOWN).longValueExact()` | Round once, at the end (DECISIONS #7). `longValueExact()` throws if a fraction is left. Seen live: 1282.0528 → 1282 |
| Same exponent assumption | USD, INR and GBP all have 2 decimal places, so minor units convert directly | JPY (0 decimals) would need a scale adjustment: known limitation |

### Service design
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Check first, write last | All lookups and validations (404 / 422) run before the first `save()` | Seen live: 8 rejected attempts wrote nothing, so the first real conversion still got transaction id 2 |
| Client sends intent, server decides values | Request = `fromAccountId`, `toAccountId`, `amount`; rate, fee, currencies and result come from the server | Never accept prices from the client; don't accept fields that can be looked up (currency from the account) |
| Ownership check | Both accounts must have the same owner | Without it a "conversion" is a transfer to someone else. With no authentication yet, it's the only protection |
| Check-then-act race | The balance check and the writes are separate steps | Two parallel conversions can both pass the check and overdraw the account. Fixed in M4 with locking |
| One exception, many messages | `ConversionNotAllowedException(message)` covers every rule that needs the same 422 | A separate class only where clients may handle it differently (`InsufficientFundsException`) |
| Several exceptions, one handler | `@ExceptionHandler({A.class, B.class})` with a `RuntimeException` parameter | An exception with no handler becomes a 500 (`FeeAccountMissingException` had none at first) |
| `@OneToOne` vs `@ManyToOne` | Match the table: `UNIQUE` foreign key → `@OneToOne` | `@ManyToOne` would work but describes the relationship wrongly |
| Package by feature | `conversion` depends on `ledger` and `exchange`; they don't depend on it | Dependencies point toward the core and never form a cycle |
| YAGNI repository methods | Add `findBy…` only when code calls it; `findById`, `save` etc. come free | Unused derived queries are clutter and break silently on renames |

### Schema changes
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Changing a CHECK | `ALTER TABLE … DROP CONSTRAINT x, ADD CONSTRAINT x CHECK (...)`; the column and data stay | Postgres DDL is transactional, so there's no moment without a check. Widening can't fail; narrowing fails if rows break the new rule |
| Auto-named constraints | An inline `CHECK` gets a name like `accounts_type_check` | Always name constraints yourself so later migrations don't depend on Postgres' naming |
| Production schema changes | `ADD CONSTRAINT … NOT VALID` then `VALIDATE CONSTRAINT`; lookup tables instead of CHECK lists; expand → migrate → contract for column changes | Avoids long locks and breaking the running app |
| Editing an unshared migration | OK while it's local only, but reset the DB (`docker compose down -v`) | Once pushed or applied elsewhere, add a new migration instead |
| Identity gaps | A failed insert still uses up an id | Gaps in ids are normal; never rely on ids being consecutive |
| Javadoc | `/** … */` comments that the IDE shows on hover and `javadoc` turns into HTML | Matters most for public APIs and libraries; line breaks are ignored in the HTML |

### Testing from PowerShell
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| `Invoke-RestMethod` | Sends the request and turns the JSON response into an object (`$usd.id`) | Throws on 4xx/5xx; in PowerShell 5.1 `ErrorDetails.Message` is often empty, so read the response stream for the ProblemDetail body |
| Check each step's result | A failed step returned the string `"409 "`, so `$inr.id` was `$null` and the next requests failed with 400 / 404 | The later errors had nothing to do with the code under test |
| Compose service name | `docker compose exec <service>` uses the name under `services:` (`database`), not the container name | `service "db" is not running` meant the wrong name, not a stopped DB |

## M3: Transfers and the state machine

### Transfer states
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| State machine | A fixed set of states and the moves allowed between them: PENDING → COMPLETED or FAILED; COMPLETED → REVERSED | FAILED and REVERSED are final. To retry a failed transfer, create a new one |
| `canMoveTo()` + `moveTo()` | The enum knows the rules; the entity's `moveTo()` checks them and is the only way to change the status | No `setStatus()`, so no code can skip the rules |
| Invalid move → 409 | `InvalidTransferStateException` is mapped to 409 Conflict | 409 = the request conflicts with the current state; 422 = a business rule was broken. Completing twice gives a 409, so the money moves once (parallel requests: M4) |
| Fail vs reverse | Fail: the receiver never got the money (HOLD → sender). Reverse: the receiver did (receiver → sender) | A pending transfer can't be reversed, and a completed one can't fail |
| Reversal vs refund | Reversal = the payment shouldn't stand, so it's undone. Refund = the payment was fine and the receiver gives money back | A refund would be a new transfer linked to the original. Only full reversals are supported: known limitation |

### Transfers in the ledger
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| HOLD account | Pending money sits in HOLD: sender → HOLD at creation, HOLD → receiver on completion | The sender can't spend it again while it's pending (DECISIONS #9) |
| `transfers` vs `transfer_events` | `transfers` = the status **now** (one row, updated); `transfer_events` = the **history** (one new row per change) | Each event points to the ledger transaction that moved the money (DECISIONS #10) |
| Corrections add entries | A reversal adds opposite entries; the original ones stay | The ledger is append-only: it shows that the transfer happened and that it was undone |
| Sum 0 doesn't prove the direction | Swapping debit and credit still adds up to 0 | Check each account's balance too (caught in the M3c review) |
| Balance check on reverse | The receiver may have spent the money, so check before taking it back | Complete and fail don't need it: HOLD has the money for every pending transfer |

### Service and API design
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Action endpoints | `POST /api/transfers/{id}/complete`, with no body | These actions move money, so they aren't a plain edit of a `status` field. Each can get its own permissions later |
| Shared helper | `recordStep()` saves the ledger transaction, two entries and the event for all four methods | Remember the status **before** `moveTo()`, or the event says COMPLETED → COMPLETED and the CHECK rejects it |
| No `save()` after `moveTo()` | The entity was loaded inside `@Transactional`, so Hibernate updates it at commit (dirty checking) | New rows still need `save()` |
| Rollback after `moveTo()` | If a later check throws, the status change is rolled back too | The order picks the error: status first (409), then balance (422) |
| `@Transactional(readOnly = true)` | For methods that only read | Changes to entities are silently not saved, so never put it on a method that calls `moveTo()` |
| `Long` vs `long` | `Long` can be null (request fields, ids before saving); `long` always has a value | Compare two `Long`s with `.equals()`: `==` compares objects and only works by luck for small numbers |
| `ResponseEntity` or plain return | Use `ResponseEntity` when the status isn't 200 or headers are needed | A plain return value sends 200 |
| NULL in a CHECK | `from_status <> to_status` with a NULL gives *unknown*, and a CHECK only rejects *false* | Here NULL is meant to pass (the first event has no previous status); compare BUGLOG #6 |

## M4a: Concurrency and locking

### The problem
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Check-then-act race | Two requests read the same balance, both pass the check, both write | 10 parallel transfers took an account from 10000 to -90000 (see CONCURRENCY.md) |
| `@Transactional` doesn't prevent it | It makes one request all-or-nothing; it doesn't make requests wait for each other | A transaction can't see another one's entries until that one commits |
| Pessimistic lock | Lock the row first; others who want it wait | No retries needed, but requests on the same account queue up |
| Optimistic lock | Don't wait; compare a `@Version` number at commit, and the loser fails | Needs retry code. Only notices changes to the versioned row itself |

### Lock modes (JPA `LockModeType`)
| Mode | What it does | Use it when |
|---|---|---|
| `NONE` | No lock | Default |
| `PESSIMISTIC_READ` | Shared lock (`FOR SHARE`): many can hold it, nobody can change the row | The row must stay the same while you read it. Doesn't fix the overdraw: all 10 requests could hold it |
| `PESSIMISTIC_WRITE` | Exclusive lock (`FOR UPDATE`): one holder at a time | You read, decide, then write |
| `PESSIMISTIC_FORCE_INCREMENT` | Exclusive lock + raises the version | Pessimistic and optimistic code share the same row |
| `OPTIMISTIC` | Checks at commit that the version is unchanged | You only read the row, and conflicts are rare |
| `OPTIMISTIC_FORCE_INCREMENT` | Always raises the version | You change related rows (e.g. entries), not the row itself |
| `READ` / `WRITE` | Old names for `OPTIMISTIC` / `OPTIMISTIC_FORCE_INCREMENT` | Avoid |

### How to choose
Ask in this order and stop at the first match:

| Question | Choose | Example |
|---|---|---|
| Is it only a read, with nothing written because of it? | No lock | `GET /api/accounts/{id}` |
| Can one SQL statement check and write together? | No explicit lock: `UPDATE ... SET x = x - 1 WHERE x >= 1` | Stock counter. Not possible here: the balance is a sum of entries, not a column |
| Does a person hold the data for a long time (open form)? | Optimistic | Editing a profile; a DB lock would block others for minutes |
| Are conflicts likely, or is a wrong result or a retry expensive? | `PESSIMISTIC_WRITE` | Spending from an account |
| Are conflicts rare, and is a retry cheap? | Optimistic | Admin updating an exchange rate |

### Using a pessimistic lock
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Lock before you read | Take the lock, then read the balance | Reading first means deciding on an old balance, and the race is back |
| Held until the transaction ends | The lock is released on commit or rollback | Needs `@Transactional`; keep the method short and never call another service while holding it |
| Normal reads don't wait | A plain `SELECT` still works on a locked row | Only a conflicting lock or a change to the row waits |
| Everyone must take the lock | It only protects against code that also asks for it | Every method that spends from an account needs it, not only transfers |
| Deadlock | A holds row 1 and waits for 2; B holds 2 and waits for 1 | Always lock rows in the same order (e.g. by id). Postgres detects it and aborts one of them |

## M4b: Idempotency

### The idea
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| Idempotent | Doing it twice has the same effect as doing it once | GET is; "create a transfer" isn't, so a retry after a lost reply would move the money twice |
| `Idempotency-Key` header | The client creates one random key (UUID) per intended action and sends the same key on every retry | A new key means a new transfer. Locks don't solve this: both requests are valid |
| Saved response | The first response is stored with the key and returned for every retry | The retry gets the original answer, even if the transfer has changed since (DECISIONS #12) |
| Request hash | A SHA-256 of the request, always 64 hex characters | Same key + different hash = the client reused a key by mistake, so reject it with 422 |
| Hash everything that identifies the request | A deposit's account id is in the URL, not in the body, so it's added to the operation name | Without it, a key reused for another account returns the first deposit's response: a `201`, but no money arrives |
| Same transaction as the work | The key row and the transfer commit or roll back together | If the transfer fails, the key disappears too, so the client can try again |

### Writing it with Spring Data
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| `ON CONFLICT (col) DO NOTHING` | Inserts the row, or skips it if that value already exists; needs a `UNIQUE` on the column | Returns 1 (inserted) or 0 (already there). If another transaction is inserting the same key, Postgres waits for it to finish |
| Why not `save()` + catch | A failed statement breaks the whole Postgres transaction | Every query after it fails until rollback; `DO NOTHING` isn't an error, so the method can go on |
| `nativeQuery = true` | Sends the SQL to the database as written | Uses table and column names, not entity and field names. Ties the query to Postgres |
| `@Modifying` | Marks a `@Query` that changes data | Needed for INSERT / UPDATE / DELETE; returns the number of rows. It must run inside a transaction |
| Text block (`"""`) | A string over several lines | Easier to read than joining strings with `+` |
| No public constructor | `IdempotencyKey` has only the `protected` one that JPA needs, because rows are created by the native `INSERT` | Other code can't call `new IdempotencyKey()` and `save()` it, which would skip the `ON CONFLICT` check. The class only offers what is allowed, like `Transfer` having no `setStatus()` |
| `Integer` for a nullable column | `responseStatus` is empty until the response is saved | An `int` can't hold NULL, so loading such a row would fail |

## Habits
Small working habits that keep preventing the bugs in BUGLOG.md.

| Habit | Prevents |
|---|---|
| Rename on **both sides** (Java and SQL) in the same step | `validate` failures (BUGLOG #9) |
| Follow a type change everywhere: fields, constructor, getters, callers | Compile errors (#7) |
| Save before building | Building the old file (#4) |
| Read the **last** `Caused by:` first | Chasing consequences instead of the cause (#1, #8) |
| Check that something happened, not only that nothing crashed (`flyway_schema_history`, `psql`) | Silent failures (#3) |
| Never edit an applied migration once it's shared, not even a comment | Checksum mismatches (#5) |
| Always pair `CHECK` with `NOT NULL` | NULLs slipping past constraints (#6) |
| Start Docker Desktop (and `docker compose up -d`) before running the app | Connection refused (#8) |
| Edit the existing block, don't paste a second copy | Duplicate config (#2) |
| Add up each currency's entries before running a money-moving method | Unbalanced ledgers (the +200 USD caught in the M2b review) |
| Reset the DB before a clean test run, and confirm the ids start where expected | Old test data causing false failures (the 409 in M2b testing) |

## ✍️ Found myself
| Concept | In one line | Why it matters / gotcha |
|---|---|---|
| SYSTEM account is invariant | Negative is expected on the system side; the invariant is that the whole ledger sums to zero | Real systems have the same thing under names like settlement, clearing or suspense accounts. Their balances are expected to be negative or positive by design |
| super() | All statements below super() only | cannot reference this before supertype constructor has been called, statements before super() is a preview feature and is disabled by default. |
| Request & Response | Request has only the params which the user chooses, Response has all the params which the server worked out | Important for writing the records correctly |
| One event, one timestamp | Call `Instant.now()` once and reuse the value: `this.updatedAt = this.createdAt;` | Two calls can return slightly different times, so a brand-new transfer looks as if it was already updated. `createdAt.equals(updatedAt)` then can't be used to mean "never changed" |