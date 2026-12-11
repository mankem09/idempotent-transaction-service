
package com.fde.transaction.repository;

import com.fde.transaction.model.Account;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class AccountRepository {

    private final Map<String, Account> accounts =
            new ConcurrentHashMap<>();

    public void save(Account account) {
        accounts.put(account.getAccountId(), account);
    }

    public Optional<Account> findById(String accountId) {
        return Optional.ofNullable(accounts.get(accountId));
    }

    public boolean existsById(String accountId) {
        return accounts.containsKey(accountId);
    }
}
