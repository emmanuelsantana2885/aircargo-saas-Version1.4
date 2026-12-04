package com.aircargo.authservice.application.query;

import com.aircargo.authservice.application.dto.AppUserDTO;
import com.aircargo.authservice.domain.model.AppUser;
import com.aircargo.authservice.domain.repository.AppUserRepository;
import org.springframework.cache.annotation.Cacheable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Lado QUERY de usuarios (paso 2.1 CQRS): lecturas cacheadas, sin mutaciones.
 * Las escrituras viven en {@code application.command.AppUserCommandHandler}.
 */
public class UserQueryService {

    private final AppUserRepository userRepository;

    public UserQueryService(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Cacheable(value = "users", key = "'all:' + (#airlineId == null ? 'all' : #airlineId.toString())")
    public List<AppUserDTO> getAll(UUID airlineId) {
        List<AppUser> users = airlineId != null
                ? userRepository.findByAirlineId(airlineId)
                : userRepository.findAll();
        return users.stream().map(AppUserDTO::fromEntity).toList();
    }

    @Cacheable(value = "users", key = "'id:' + #id")
    public Optional<AppUserDTO> getById(UUID id) {
        return userRepository.findById(id).map(AppUserDTO::fromEntity);
    }
}
