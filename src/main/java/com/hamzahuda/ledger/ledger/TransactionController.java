package com.hamzahuda.ledger.ledger;

import com.hamzahuda.ledger.ledger.LedgerCommand.Deposit;
import com.hamzahuda.ledger.ledger.LedgerCommand.Transfer;
import com.hamzahuda.ledger.ledger.LedgerCommand.Withdrawal;
import com.hamzahuda.ledger.ledger.TransactionRequests.DepositRequest;
import com.hamzahuda.ledger.ledger.TransactionRequests.TransferRequest;
import com.hamzahuda.ledger.ledger.TransactionRequests.WithdrawalRequest;
import com.hamzahuda.ledger.user.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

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

    private TransactionResponse post(LedgerCommand command) {
        return TransactionResponse.from(ledgerService.post(command, currentUser.id()));
    }
}