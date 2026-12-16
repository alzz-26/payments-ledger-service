package com.alzz26.payments_ledger_service.transfer;

/**
 * States of a transfer and the moves allowed between them.
 * PENDING   - created; the money has left the sender and is in the HOLD account. Next: COMPLETED or FAILED.
 * COMPLETED - the money has reached the receiver. Next: REVERSED.
 * FAILED    - the money went back from HOLD to the sender. Final state.
 * REVERSED  - a completed transfer was undone; the money went back from the receiver to the sender. Final state.
 */
public enum TransferStatus {
    PENDING,
    COMPLETED,
    FAILED,
    REVERSED;

    // Returns true if a transfer in this status may move to the next one
    public boolean canMoveTo(TransferStatus next) {
        return switch (this) {
            case PENDING -> next == COMPLETED || next == FAILED;
            case COMPLETED -> next == REVERSED;
            case FAILED, REVERSED -> false;
        };
    }
}
