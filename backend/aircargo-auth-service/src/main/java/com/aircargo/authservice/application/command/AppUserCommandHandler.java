package com.aircargo.authservice.application.command;

import com.aircargo.authservice.application.dto.AppUserDTO;
import com.aircargo.authservice.domain.model.AppUser;
import com.aircargo.authservice.domain.model.Site;
import com.aircargo.authservice.domain.repository.AppUserRepository;
import com.aircargo.authservice.domain.repository.SiteRepository;
import com.aircargo.authservice.infrastructure.integration.UserStateRedisService;
import com.aircargo.common.event.DomainEvent;
import com.aircargo.common.event.EventStore;
import org.springframework.cache.annotation.CacheEvict;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Optional;
import java.util.UUID;

/**
 * Command handler for user writes (CQRS write side).
 */
public class AppUserCommandHandler {

    private final AppUserRepository repository;
    private final SiteRepository siteRepository;
    private final UserStateRedisService statePublisher;
    private final EventStore eventStore;

    public AppUserCommandHandler(AppUserRepository repository, SiteRepository siteRepository,
                                UserStateRedisService statePublisher, EventStore eventStore) {
        this.repository = repository;
        this.siteRepository = siteRepository;
        this.statePublisher = statePublisher;
        this.eventStore = eventStore;
    }

    @CacheEvict(value = "users", allEntries = true)
    public AppUserDTO create(AppUserDTO dto) {
        AppUser e = AppUserDTO.toEntity(dto);
        e.setPasswordHash(null);
        e.setMustChangePassword(true);
        if (dto.getSiteIds() != null) {
            e.setSiteIds(new HashSet<>(dto.getSiteIds()));
        }
        AppUser saved = repository.save(e);
        statePublisher.publish(saved.getId(), saved.getTokensValidFrom(), saved.getBlocked(), saved.getIsActive());
        eventStore.append(new DomainEvent(
                UUID.randomUUID(), "AppUser", saved.getId().toString(), "AppUserCreated",
                "{\"email\":\"" + (saved.getEmail() == null ? "" : saved.getEmail()) + "\",\"role\":\"" + saved.getRole() + "\"}",
                1, null, null, OffsetDateTime.now()));
        return AppUserDTO.fromEntity(saved);
    }

    @CacheEvict(value = "users", allEntries = true)
    public Optional<AppUserDTO> update(UUID id, AppUserDTO dto) {
        return repository.findById(id)
                .map(existing -> {
                    if (dto.getEmail() != null) existing.setEmail(dto.getEmail());
                    if (dto.getFullName() != null) existing.setFullName(dto.getFullName());
                    if (dto.getRole() != null) existing.setRole(dto.getRole());
                    existing.setIsActive(dto.getIsActive() != null ? dto.getIsActive() : existing.getIsActive());
                    if (dto.getAirlineId() != null) {
                        existing.setAirlineId(dto.getAirlineId());
                    }
                    if (dto.getSiteIds() != null) {
                        existing.setSiteIds(new HashSet<>(dto.getSiteIds()));
                    }
                    AppUser updated = repository.save(existing);
                    statePublisher.publish(updated.getId(), updated.getTokensValidFrom(),
                            updated.getBlocked(), updated.getIsActive());
                    int nextVersion = eventStore.currentVersion("AppUser", updated.getId().toString()) + 1;
                    eventStore.append(new DomainEvent(
                            UUID.randomUUID(), "AppUser", updated.getId().toString(), "AppUserUpdated",
                            "{\"email\":\"" + (updated.getEmail() == null ? "" : updated.getEmail()) + "\",\"role\":\"" + updated.getRole() + "\"}",
                            nextVersion, null, null, OffsetDateTime.now()));
                    return updated;
                })
                .map(AppUserDTO::fromEntity);
    }

    @CacheEvict(value = "users", allEntries = true)
    public boolean delete(UUID id) {
        if (repository.findById(id).isEmpty()) return false;
        int nextVersion = eventStore.currentVersion("AppUser", id.toString()) + 1;
        eventStore.append(new DomainEvent(
                UUID.randomUUID(), "AppUser", id.toString(), "AppUserDeleted",
                "{\"id\":\"" + id + "\"}",
                nextVersion, null, null, OffsetDateTime.now()));
        repository.deleteById(id);
        statePublisher.evict(id);
        return true;
    }

    @CacheEvict(value = "users", allEntries = true)
    public void resetPassword(UUID id) {
        repository.findById(id).ifPresent(user -> {
            user.setPasswordHash(null);
            user.setMustChangePassword(true);
            repository.save(user);
        });
    }
}
