package com.aircargo.authservice.application.query;

import com.aircargo.authservice.application.dto.AppUserDTO;
import com.aircargo.authservice.domain.model.AppUser;
import com.aircargo.authservice.domain.model.UserRole;
import com.aircargo.authservice.domain.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserQueryServiceTest {

    private AppUserRepository repository;
    private UserQueryService service;

    @BeforeEach
    void setUp() {
        repository = mock(AppUserRepository.class);
        service = new UserQueryService(repository);
    }

    private AppUser sampleUser() {
        AppUser user = new AppUser();
        user.setId(UUID.randomUUID());
        user.setEmail("user@aircargo.com");
        user.setFullName("Test User");
        user.setRole(UserRole.OPERATIONS);
        user.setAirlineId(UUID.randomUUID());
        return user;
    }

    @Test
    void getAll_filtersByAirlineId_whenProvided() {
        UUID airlineId = UUID.randomUUID();
        when(repository.findByAirlineId(airlineId)).thenReturn(List.of(sampleUser()));

        List<AppUserDTO> result = service.getAll(airlineId);

        assertEquals(1, result.size());
        verify(repository).findByAirlineId(airlineId);
        verify(repository, never()).findAll();
    }

    @Test
    void getAll_returnsAll_whenNoFilter() {
        when(repository.findAll()).thenReturn(List.of(sampleUser(), sampleUser()));

        List<AppUserDTO> result = service.getAll(null);

        assertEquals(2, result.size());
        verify(repository, never()).findByAirlineId(any());
    }

    @Test
    void getById_mapsEntity() {
        AppUser user = sampleUser();
        when(repository.findById(user.getId())).thenReturn(Optional.of(user));

        Optional<AppUserDTO> result = service.getById(user.getId());

        assertTrue(result.isPresent());
        assertEquals(user.getEmail(), result.get().getEmail());
        assertEquals(user.getRole(), result.get().getRole());
    }
}
