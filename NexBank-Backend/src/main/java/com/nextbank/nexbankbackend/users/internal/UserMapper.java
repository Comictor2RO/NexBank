package com.nextbank.nexbankbackend.users.internal;

import com.nextbank.nexbankbackend.users.PublicUserDto;
import com.nextbank.nexbankbackend.users.UserDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
interface UserMapper {

    @Mapping(source = "userRole", target = "role")
    @Mapping(source = "userStatus", target = "status")
    UserDto toDto(User user);
    PublicUserDto toPublicDto(User user);
}
