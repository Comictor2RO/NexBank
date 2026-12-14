package com.nextbank.nexbankbackend.users.internal;

import com.nextbank.nexbankbackend.users.UserDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
interface UserMapper {

    @Mapping(source = "userRole", target = "role")
    @Mapping(source = "userStatus", target = "status")
    UserDto toDto(User user);

    User toEntity(UserDto user);
}
