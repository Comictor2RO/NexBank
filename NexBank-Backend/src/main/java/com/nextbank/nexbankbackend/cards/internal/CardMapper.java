
package com.nextbank.nexbankbackend.cards.internal;

import com.nextbank.nexbankbackend.cards.CardDto;
import org.mapstruct.Mapper;
// Il mapper serve a convertire automaticamente:
// - Card: Entity JPA interna, utilizzata per interagire con PostgreSQL
// - CardDto: oggetto pubblico che si puo' restituire attraverso Service e successivamente tramite REST
@Mapper(componentModel = "spring")
interface CardMapper {
	CardDto toDto(Card card);
}
