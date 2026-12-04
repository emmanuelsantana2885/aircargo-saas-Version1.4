package com.aircargo.authservice.infrastructure.persistence;

import com.aircargo.authservice.domain.model.AppUser;
import com.aircargo.authservice.domain.repository.AppUserRepository;
import com.aircargo.authservice.infrastructure.persistence.entity.AppUserJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.entity.SiteJpaEntity;
import com.aircargo.authservice.infrastructure.persistence.repository.AirlineJpaRepository;
import com.aircargo.authservice.infrastructure.persistence.repository.AppUserJpaRepository;
import com.aircargo.authservice.infrastructure.persistence.repository.SiteJpaRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Adaptador JPA del puerto {@link AppUserRepository}.
 *
 * <p>El dominio solo conoce identificadores ({@code airlineId}, {@code siteIds});
 * las asociaciones JPA se resuelven aquí con referencias por id.</p>
 */
@Component
public class AppUserJpaAdapter implements AppUserRepository {

    private final AppUserJpaRepository repository;
    private final AirlineJpaRepository airlineRepository;
    private final SiteJpaRepository siteRepository;

    public AppUserJpaAdapter(AppUserJpaRepository repository,
                             AirlineJpaRepository airlineRepository,
                             SiteJpaRepository siteRepository) {
        this.repository = repository;
        this.airlineRepository = airlineRepository;
        this.siteRepository = siteRepository;
    }

    @Override
    public AppUser save(AppUser user) {
        return toDomain(repository.save(toEntity(user)));
    }

    @Override
    public Optional<AppUser> findById(UUID id) {
        return repository.findById(id).map(AppUserJpaAdapter::toDomain);
    }

    @Override
    public Optional<AppUser> findByEmail(String email) {
        return repository.findByEmail(email).map(AppUserJpaAdapter::toDomain);
    }

    @Override
    public List<AppUser> findAll() {
        return repository.findAll().stream().map(AppUserJpaAdapter::toDomain).toList();
    }

    @Override
    public List<AppUser> findAllByIds(List<UUID> ids) {
        return repository.findAllById(ids).stream().map(AppUserJpaAdapter::toDomain).toList();
    }

    @Override
    public List<AppUser> findByAirlineId(UUID airlineId) {
        return repository.findByAirlineId(airlineId).stream().map(AppUserJpaAdapter::toDomain).toList();
    }

    @Override
    public List<AppUser> findByRole(String role) {
        return repository.findByRole(com.aircargo.authservice.domain.model.UserRole.valueOf(role)).stream().map(AppUserJpaAdapter::toDomain).toList();
    }

    @Override
    public List<AppUser> findBySiteId(UUID siteId) {
        return repository.findBySitesId(siteId).stream().map(AppUserJpaAdapter::toDomain).toList();
    }

    @Override
    public int revokeSessionsForMfaUsers(OffsetDateTime validFrom) {
        return repository.revokeSessionsForMfaUsers(validFrom);
    }

    @Override
    public boolean existsByEmail(String email) {
        return repository.existsByEmail(email);
    }

    @Override
    public void deleteById(UUID id) {
        repository.deleteById(id);
    }

    @Override
    public long count() {
        return repository.count();
    }

    static AppUser toDomain(AppUserJpaEntity entity) {
        if (entity == null) return null;
        AppUser domain = new AppUser();
        BeanUtils.copyProperties(entity, domain, "airline", "sites");
        if (entity.getAirline() != null) {
            domain.setAirlineId(entity.getAirline().getId());
        }
        Set<UUID> siteIds = new HashSet<>();
        if (entity.getSites() != null) {
            entity.getSites().stream().map(SiteJpaEntity::getId).forEach(siteIds::add);
        }
        domain.setSiteIds(siteIds);
        return domain;
    }

    AppUserJpaEntity toEntity(AppUser domain) {
        if (domain == null) return null;
        AppUserJpaEntity entity = new AppUserJpaEntity();
        BeanUtils.copyProperties(domain, entity, "airline", "sites", "siteIds");
        if (domain.getAirlineId() != null) {
            entity.setAirline(airlineRepository.getReferenceById(domain.getAirlineId()));
        }
        if (domain.getSiteIds() != null && !domain.getSiteIds().isEmpty()) {
            entity.setSites(new HashSet<>(siteRepository.findAllById(domain.getSiteIds())));
        }
        return entity;
    }
}
