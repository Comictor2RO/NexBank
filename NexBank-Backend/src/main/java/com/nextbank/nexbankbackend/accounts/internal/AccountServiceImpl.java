package com.nextbank.nexbankbackend.accounts.internal;

import com.nextbank.nexbankbackend.accounts.AccountDto;
import com.nextbank.nexbankbackend.accounts.AccountService;
import com.nextbank.nexbankbackend.shared.error.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional// cosi ogni metodo gira in una transazione = se lancia un'eccezione il DB torna indietro

class AccountServiceImpl implements AccountService {

	private final AccountRepository accountRepository;
	private final AccountMapper accountMapper;

	@Override
	public AccountDto createAccountFor(UUID ownerUserId) {
		if (accountRepository.existsByOwnerUserId(ownerUserId)) {
			throw new ConflictException("User already has an account");
		}
		try {
			Account account = accountRepository.saveAndFlush(new Account(ownerUserId));
			return accountMapper.toDto(account);
		} catch (DataIntegrityViolationException e) {
			// Due richieste simultanee hanno superato il controllo di esistenza: il vincolo UNIQUE ha intercettato la seconda.
			throw new ConflictException("User already has an account");
		}
	}

	@Override
	@Transactional(readOnly = true)// Hibernate salta il controllo delle modifiche = più veloce
	public Optional<AccountDto> findByOwnerUserId(UUID ownerUserId) {
		return accountRepository.findByOwnerUserId(ownerUserId).map(accountMapper::toDto);
	}
}