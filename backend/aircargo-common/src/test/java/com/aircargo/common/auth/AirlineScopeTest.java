package com.aircargo.common.auth;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Guard de regresión del aislamiento multi-aerolínea: el {@code airlineId} que
 * envía el cliente no puede ampliar los datos visibles de un usuario normal.
 */
class AirlineScopeTest {

    private static final UUID AIRLINE_A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID AIRLINE_B = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    private static UserPrincipal user(UUID airline) {
        return new UserPrincipal("11111111-1111-1111-1111-111111111111", "OPERATIONS",
                airline != null ? airline.toString() : null, "op@airline.com", "Operador");
    }

    @Test
    void resolve_ignoresRequestedAirlineOfAnotherTenant() {
        UUID effective = AirlineScope.resolveAirlineId(user(AIRLINE_A), AIRLINE_B);
        assertEquals(AIRLINE_A, effective, "el query param no debe ampliar el scope del usuario");
    }

    @Test
    void resolve_usesOwnAirlineWhenClientSendsNothing() {
        assertEquals(AIRLINE_A, AirlineScope.resolveAirlineId(user(AIRLINE_A), null));
    }

    @Test
    void resolve_superUserKeepsGlobalVisibility() {
        UserPrincipal superUser = new UserPrincipal("22222222-2222-2222-2222-222222222222",
                "SUPER_USER", AIRLINE_A.toString(), "su@aircargo.com", "Super");
        assertEquals(AIRLINE_B, AirlineScope.resolveAirlineId(superUser, AIRLINE_B));
        assertNull(AirlineScope.resolveAirlineId(superUser, null));
    }

    @Test
    void resolve_serviceTokenIsSystem() {
        UserPrincipal service = new UserPrincipal("service:load-planning", "SUPER_USER",
                null, "service@load-planning", "load-planning");
        assertTrue(AirlineScope.isSystem(service));
        assertNull(AirlineScope.resolveAirlineId(service, null));
    }

    @Test
    void resolve_userWithoutAirlineIsDenied() {
        assertThrows(AccessDeniedException.class,
                () -> AirlineScope.resolveAirlineId(user(null), null));
    }

    @Test
    void canAccess_blocksCrossTenantResources() {
        assertFalse(AirlineScope.canAccess(user(AIRLINE_A), AIRLINE_B));
        assertTrue(AirlineScope.canAccess(user(AIRLINE_A), AIRLINE_A));
        assertFalse(AirlineScope.canAccess(user(null), AIRLINE_A));
    }

    @Test
    void canAccess_systemSeesEverything() {
        UserPrincipal superUser = new UserPrincipal("22222222-2222-2222-2222-222222222222",
                "SUPER_USER", AIRLINE_A.toString(), "su@aircargo.com", "Super");
        assertTrue(AirlineScope.canAccess(superUser, AIRLINE_B));
        assertTrue(AirlineScope.canAccess(null, AIRLINE_B));
    }
}
