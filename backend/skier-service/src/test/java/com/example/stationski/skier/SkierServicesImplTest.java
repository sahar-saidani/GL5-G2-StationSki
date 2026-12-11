package com.example.stationski.skier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.stationski.common.BusinessException;
import com.example.stationski.skier.clients.PaymentGateway;
import com.example.stationski.skier.clients.RegistrationGateway;
import com.example.stationski.skier.entities.Skier;
import com.example.stationski.skier.repositories.IPisteRepository;
import com.example.stationski.skier.repositories.ISkierRepository;
import com.example.stationski.skier.repositories.ISubscriptionRepository;
import com.example.stationski.skier.services.ISubscriptionServices;
import com.example.stationski.skier.services.SkierServicesImpl;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionTemplate;

class SkierServicesImplTest {

    private ISkierRepository skierRepository;
    private RegistrationGateway registrationGateway;
    private PaymentGateway paymentGateway;
    private SkierServicesImpl service;

    @BeforeEach
    void setUp() {
        skierRepository = mock(ISkierRepository.class);
        registrationGateway = mock(RegistrationGateway.class);
        paymentGateway = mock(PaymentGateway.class);
        service = new SkierServicesImpl(skierRepository, mock(IPisteRepository.class),
                mock(ISubscriptionRepository.class), mock(ISubscriptionServices.class), registrationGateway,
                paymentGateway, mock(TransactionTemplate.class));
    }

    private Skier skier() {
        Skier s = new Skier();
        s.setNumSkier(1L);
        s.setFirstName("Alice");
        s.setLastName("Martin");
        s.setCity("Tunis");
        s.setDateOfBirth(LocalDate.of(1990, 1, 1));
        return s;
    }

    @Test
    void removeIsRefusedWhenSkierHasRegistrations() {
        when(skierRepository.findById(1L)).thenReturn(Optional.of(skier()));
        when(registrationGateway.hasRegistrations(1L)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.removeSkier(1L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(skierRepository, never()).delete(any());
    }

    @Test
    void removeIsRefusedWhenSkierHasPayments() {
        when(skierRepository.findById(1L)).thenReturn(Optional.of(skier()));
        when(registrationGateway.hasRegistrations(1L)).thenReturn(false);
        when(paymentGateway.hasPaymentsForSkier(1L)).thenReturn(true);

        assertThrows(BusinessException.class, () -> service.removeSkier(1L));
    }

    @Test
    void removeSucceedsWithoutHistory() {
        Skier s = skier();
        when(skierRepository.findById(1L)).thenReturn(Optional.of(s));
        when(registrationGateway.hasRegistrations(1L)).thenReturn(false);
        when(paymentGateway.hasPaymentsForSkier(1L)).thenReturn(false);

        service.removeSkier(1L);

        verify(skierRepository).delete(s);
    }

    @Test
    void unknownSkierIs404() {
        when(skierRepository.findById(2L)).thenReturn(Optional.empty());
        BusinessException ex = assertThrows(BusinessException.class, () -> service.retrieveSkier(2L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void addSkierRequiresPastBirthDate() {
        Skier s = skier();
        s.setNumSkier(null);
        s.setDateOfBirth(LocalDate.now().plusDays(1));
        assertThrows(BusinessException.class, () -> service.addSkier(s));
    }
}
