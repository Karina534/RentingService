package org.renting.user.mapper;

import org.mapstruct.Mapper;
import org.renting.user.domain.entity.UserEntity;
import org.renting.user.dto.auth.RegisterResponse;
import org.renting.user.dto.user.UserMeResponse;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserMeResponse toMeResponse(UserEntity user);

    RegisterResponse toRegisterResponse(UserEntity user);
}
