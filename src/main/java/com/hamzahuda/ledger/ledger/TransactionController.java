package com.hamzahuda.ledger.ledger;

import com.hamzahuda.ledger.common.PageResponse;
import com.hamzahuda.ledger.ledger.LedgerCommand.Deposit;
import com.hamzahuda.ledger.ledger.LedgerCommand.Transfer;
import com.hamzahuda.ledger.ledger.LedgerCommand.Withdrawal;
import com.hamzahuda.ledger.ledger.TransactionRequests.DepositRequest;
import com.hamzahuda.ledger.ledger.TransactionRequests.TransferRequest;
import com.hamzahuda.ledger.ledger.TransactionRequests.WithdrawalRequest;
import com.hamzahuda.ledger.user.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
class TransactionController {

    private final LedgerService ledgerService;
    private final CurrentUser currentUser;

    TransactionController(LedgerService ledgerService, CurrentUser currentUser) {
        this.ledgerService = ledgerService;
        this.currentUser = currentUser;
    }

    @PostMapping("/deposits")
    @ResponseStatus(HttpStatus.CREATED)
    TransactionResponse deposit(@Valid @RequestBody DepositRequest request) {
        return post(new Deposit(
                request.accountId(), request.amountMinor(), request.description()));
    }

    @PostMapping("/withdrawals")
    @ResponseStatus(HttpStatus.CREATED)
    TransactionResponse withdraw(@Valid @RequestBody WithdrawalRequest request) {
        return post(new Withdrawal(
                request.accountId(), request.amountMinor(), request.description()));
    }

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    TransactionResponse transfer(@Valid @RequestBody TransferRequest request) {
        return post(new Transfer(
                request.fromAccountId(), request.toAccountId(),
                request.amountMinor(), request.description()));
    }

    @GetMapping("/accounts/{id}/entries")
    PageResponse<EntryResponse> entries(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") @PositiveOrZero int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.from(
                ledgerService.entryHistory(id, currentUser.id(), page, size)
                        .map(EntryResponse::from));
    }

    private TransactionResponse post(LedgerCommand command) {
        return TransactionResponse.from(ledgerService.post(command, currentUser.id()));
    }
}