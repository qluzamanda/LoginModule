package org.onionArch.login.infraestructure.mapper;

import org.onionArch.login.domain.model.User;
import org.onionArch.login.infraestructure.entity.UserEntity;

public class UserMapper {

    public static UserEntity toEntity(User domain) {
        return new UserEntity(
                domain.getId(),
                domain.getUsername(),
                domain.getPasswordHash(),
                domain.getRoles()
        );
    }

    public static User toDomain(UserEntity entity) {
        return new User(
                entity.getId(),
                entity.getUsername(),
                entity.getPassword(),
                entity.getRoles()
        );
    }
}
