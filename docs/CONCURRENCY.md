# Concurrency test

What happens when many requests spend from one account at the same moment.

## The test
- The sender has a balance of 10000, enough for exactly **one** transfer of 10000.
- 10 identical `POST /api/transfers` requests are sent in parallel.
- Correct result: one `201`, nine `422`, final balance 0.

```powershell
# $sender and $receiver are two new INR accounts with different owners; deposit 10000 into $sender first
$body = "{\`"fromAccountId\`":$($sender.id),\`"toAccountId\`":$($receiver.id),\`"amount\`":10000}"
curl.exe -s -Z --parallel-immediate -o NUL -w "%{http_code}\n" -H "Content-Type: application/json" -d $body "http://localhost:8080/api/transfers?n=[1-10]"
```

## Results
| | Before: no locking (2026-12-30) | After: sender's row locked (2026-12-30) |
|---|---|---|
| `201 Created` | **10** | **1** |
| `422` insufficient funds | 0 | **9** |
| Sender's final balance | **-90000** | **0** |
| Transfers created | 10, all within 2.5 ms | 1 |
| Sum of entries per currency | 0 | 0 |

## What the "before" run shows
- All 10 requests read the balance as 10000 before any of them committed, so all 10 passed the check.
- Sending the same 10 requests again returned ten `422`s: the check itself works, but only for requests that arrive after the others have committed.
- The ledger still sums to 0 per currency. Double entry proves that no money appeared or vanished, not that an account stayed within its balance.

## The fix
`createTransfer` loads the sender with `findByIdForUpdate` (`PESSIMISTIC_WRITE`) before reading the balance. The first request holds the row until it commits; each of the others then reads the new balance and is refused. See DECISIONS #11.

## Other races, tested with locking (2026-12-30)
| Test | Row locked | Result |
|---|---|---|
| 10 parallel `complete` calls on one PENDING transfer of 10000 | The transfer | One `200`, nine `409`; the receiver got 10000 once |
| 10 parallel conversions of the full balance | The source account | One `201`, nine `422`; final balance 0 |
| `reverse` and a new transfer by the receiver at the same time, both needing the full balance | The transfer, then the receiver's account | One `201`, one `422`; final balance 0 |

Rule: lock the row the decision is based on. That is the account when the check is on a balance, and the transfer when the check is on a status. Accounts that only receive money are not locked.

These three were not run without the locks, so there is no "before" result for them. The third test uses only two requests, so it shows a correct outcome but doesn't prove that they overlapped.

## Idempotency tests on `POST /api/transfers` (2026-12-30)
| Test | Result |
|---|---|
| 10 parallel requests with the **same** `Idempotency-Key` (balance 20000, amount 10000) | Ten `201` with one transfer created; balance 10000 |
| Retry with the same key after the transfer was completed | Same transfer id and the original response (`PENDING`); no money moved |
| Same key, different amount | `422` |
| No key | `400` |
| Request refused for insufficient funds, then retried with the same key after a deposit | `422`, then the transfer is created: a failed request doesn't use up its key |

## Idempotency tests on deposits and conversions (2026-12-30)
| Test | Result |
|---|---|
| Same deposit sent twice with one key | Same `transactionId`; the money arrived once |
| Same key and amount, but another account | `422` |
| Deposit without a key | `400` |
| 10 parallel conversions with one key (balance 30000, amount 10000) | Ten `201` with one conversion created; balance 20000 |

The overdraw test at the top was run before the header became required. To repeat it, each of the 10 requests needs its own key; with one shared key only one transfer is created.
