package com.example.tasks.mapper;

import com.example.tasks.dto.request.UserRegisterRequestDto;
import com.example.tasks.dto.response.UserLoginResponseDto;
import com.example.tasks.dto.response.UserRegisterResponseDto;
import com.example.tasks.dto.response.UserResponseDto;
import com.example.tasks.entity.User;
import com.example.tasks.enums.Role;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "name", source = "dto.name")
    @Mapping(target = "email", source = "dto.email")
    @Mapping(target = "password", source = "encodedPassword")
    @Mapping(target = "role", source = "role")
    User toUser(UserRegisterRequestDto dto, String encodedPassword, Role role);

    UserRegisterResponseDto toUserRegisterResponseDto(User user, String message);

    UserLoginResponseDto toUserLoginResponseDto(User user, String token);

    UserResponseDto toUserResponseDto(User user);

    List<UserResponseDto> toDtos(List<User> users);
}
