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
| | Before: no locking (2026-12-30) | After: with locking |
|---|---|---|
| `201 Created` | **10** | |
| `422` insufficient funds | 0 | |
| Sender's final balance | **-90000** | |
| Transfers created | 10, all within 2.5 ms | |
| Sum of entries per currency | 0 | |

## What the "before" run shows
- All 10 requests read the balance as 10000 before any of them committed, so all 10 passed the check.
- Sending the same 10 requests again returned ten `422`s: the check itself works, but only for requests that arrive after the others have committed.
- The ledger still sums to 0 per currency. Double entry proves that no money appeared or vanished, not that an account stayed within its balance.
