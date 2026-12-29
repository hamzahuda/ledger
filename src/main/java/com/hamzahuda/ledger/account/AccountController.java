package com.hamzahuda.ledger.account;

import com.hamzahuda.ledger.user.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class AccountController {

    private final AccountService accountService;
    private final CurrentUser currentUser;

    AccountController(AccountService accountService, CurrentUser currentUser) {
        this.accountService = accountService;
        this.currentUser = currentUser;
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    AccountResponse create() {
        return AccountResponse.from(accountService.createWallet(currentUser.id()));
    }

    @GetMapping("/accounts/{id}")
    AccountResponse get(@PathVariable UUID id) {
        return AccountResponse.from(accountService.getOwned(id, currentUser.id()));
    }
}