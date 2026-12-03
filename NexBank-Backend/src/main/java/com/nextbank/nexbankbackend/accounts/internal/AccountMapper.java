package com.nextbank.nexbankbackend.accounts.internal;

import com.nextbank.nexbankbackend.accounts.AccountDto;
import org.mapstruct.Mapper;

// MapStruct abbina i campi per nome (id, ownerUserId, status, createdAt)

@Mapper(componentModel = "spring")// l'implementazione generata diventa un bean Spring iniettabile nel service
interface AccountMapper {
	AccountDto toDto(Account account);
}