package com.aircargo.authservice.application.command;

import com.aircargo.authservice.application.command.AppUserCommandHandler;
import com.aircargo.authservice.infrastructure.integration.UserStateRedisService;

import com.aircargo.authservice.application.dto.AppUserDTO;
import com.aircargo.authservice.domain.model.AppUser;
import com.aircargo.authservice.domain.model.Site;
import com.aircargo.authservice.domain.model.UserRole;
import com.aircargo.authservice.domain.repository.AppUserRepository;
import com.aircargo.authservice.domain.repository.SiteRepository;
import com.aircargo.common.entity.Airline;
import com.aircargo.common.event.EventStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppUserCommandHandlerTest {

    @Mock
    private AppUserRepository repository;

    @Mock
    private SiteRepository siteRepository;

    @Mock
    private UserStateRedisService statePublisher;

    @Mock
    private EventStore eventStore;

    @InjectMocks
    private AppUserCommandHandler service;

    private AppUser sampleUser() {
        AppUser user = new AppUser();
        user.setId(UUID.randomUUID());
        user.setEmail("user@aircargo.com");
        user.setFullName("Test User");
        user.setRole(UserRole.OPERATIONS);
        user.setAirlineId(UUID.randomUUID());
        user.setSiteIds(new HashSet<>());
        return user;
    }

    @Test
    void create_forcesPasswordChangeAndClearsHash() {
        AppUserDTO dto = new AppUserDTO();
        dto.setEmail("new@aircargo.com");
        dto.setFullName("New User");
        dto.setRole(UserRole.WAREHOUSE_ASSISTANT);
        dto.setAirlineId(UUID.randomUUID());

        AppUser saved = sampleUser();
        saved.setId(UUID.randomUUID());
        when(repository.save(any(AppUser.class))).thenReturn(saved);

        AppUserDTO result = service.create(dto);

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(repository).save(captor.capture());
        assertNull(captor.getValue().getPasswordHash());
        assertTrue(captor.getValue().getMustChangePassword());
        assertNotNull(result);
        assertEquals(saved.getEmail(), result.getEmail());
    }

    @Test
    void update_preservesExistingFieldsWhenDtoPartial() {
        AppUser existing = sampleUser();
        existing.setEmail("keep@aircargo.com");
        when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(repository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));

        AppUserDTO dto = new AppUserDTO();
        dto.setEmail("changed@aircargo.com");
        Optional<AppUserDTO> result = service.update(existing.getId(), dto);

        assertTrue(result.isPresent());
        assertEquals("changed@aircargo.com", result.get().getEmail());
        assertEquals(UserRole.OPERATIONS, result.get().getRole());
    }

    @Test
    void delete_returnsFalse_whenNotExists() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertFalse(service.delete(id));
        verify(repository, never()).deleteById(any());
    }

    @Test
    void delete_returnsTrue_andDeletes_whenExists() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.of(sampleUser()));

        assertTrue(service.delete(id));
        verify(repository).deleteById(id);
    }

    @Test
    void resetPassword_clearsHash_andForcesChange() {
        AppUser user = sampleUser();
        user.setPasswordHash("$2a$10$hashed");
        user.setMustChangePassword(false);
        when(repository.findById(user.getId())).thenReturn(Optional.of(user));
        when(repository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));

        service.resetPassword(user.getId());

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(repository).save(captor.capture());
        assertNull(captor.getValue().getPasswordHash());
        assertTrue(captor.getValue().getMustChangePassword());
    }
}
