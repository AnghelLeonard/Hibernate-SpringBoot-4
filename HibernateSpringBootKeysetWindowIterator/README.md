# Item 109: How to Use `WindowIterator`

## Overview
`WindowIterator<T>` wraps Spring Data's `Window<T>` scrolling API behind a standard `java.util.Iterator<T>`. It transparently fetches chunks of data and advances the `ScrollPosition` (`KeysetScrollPosition` or `OffsetScrollPosition`) under the hood so you can stream millions of rows with a constant, small memory footprint.

## When to Use vs. When to Avoid
* **Best For:** Server-side batch jobs, scheduled CSV/XML/JSON exports, ETL pipelines, and data migrations.
* **Do Not Use For Frontend REST APIs:** `WindowIterator` iterates through the *entire* result set on the server; frontend infinite scroll should return one `Window<T>` or `Slice<T>` per HTTP request.
* **Do Not Use For Reactive Stacks (WebFlux):** `WindowIterator` is synchronous and blocking; use reactive `Flux<T>` streams with R2DBC instead.

## Scheduled CSV Export Example
```java
@Scheduled(cron = "0 0 2 * * *")
public void exportHighValueTransactions() {
    String csvFile = "exports/high_value_transactions_" + System.currentTimeMillis() + ".csv";

    try (BufferedWriter writer = new BufferedWriter(new FileWriter(csvFile))) {
        writer.write("TransactionID,Amount,UserID,ProcessedAt\n");

        WindowIterator<Transaction> iterator = WindowIterator.of(
                position -> transactionRepository
                        .findFirst100ByStatusAndAmountGreaterThanOrderByProcessedAtDescIdDesc(
                                "COMPLETED", 1000.0, position)
        ).startingAt(ScrollPosition.keyset());

        while (iterator.hasNext()) {
            Transaction tx = iterator.next();
            writer.write(String.format("%d,%.2f,%d,%s\n",
                    tx.getId(), tx.getAmount(), tx.getUserId(), tx.getProcessedAt()));
        }
    } catch (IOException e) {
        System.err.println("Failed to write CSV file: " + e.getMessage());
    }
}
```
