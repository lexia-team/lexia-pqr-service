package com.lexia.pqr.service;

import com.lexia.pqr.dto.CreatePqrRequest;
import com.lexia.pqr.dto.PqrResponse;
import com.lexia.pqr.dto.UpdatePqrStatusRequest;
import com.lexia.pqr.exception.InvalidPqrStateException;
import com.lexia.pqr.exception.ResourceNotFoundException;
import com.lexia.pqr.model.Pqr;
import com.lexia.pqr.model.PqrStatus;
import com.lexia.pqr.model.PqrType;
import com.lexia.pqr.repository.PqrRepository;
import com.lexia.pqr.service.impl.PqrServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PqrServiceImplTest {

    @Mock
    private PqrRepository pqrRepository;

    @InjectMocks
    private PqrServiceImpl pqrService;

    private Pqr samplePqr;

    @BeforeEach
    void setUp() {
        samplePqr = Pqr.builder()
                .id(1L)
                .radicado("PQR-2026-1234")
                .citizenId("citizen-1")
                .type(PqrType.PETITION)
                .title("Child support advisory")
                .description("Request for legal guidance on child support")
                .category("FAMILY")
                .status(PqrStatus.SUBMITTED)
                .build();
    }

    private UpdatePqrStatusRequest request(PqrStatus status, String response) {
        return UpdatePqrStatusRequest.builder().status(status).response(response).build();
    }

    @Test
    @DisplayName("Should create a PQR with SUBMITTED status and a PQR-YYYY-NNNN filing number")
    void shouldCreatePqr() {
        CreatePqrRequest request = CreatePqrRequest.builder()
                .citizenId("citizen-1")
                .type(PqrType.COMPLAINT)
                .title("Poor service complaint")
                .description("The service was not provided on time")
                .category("CONSUMER")
                .build();
        when(pqrRepository.existsByRadicado(anyString())).thenReturn(false);
        when(pqrRepository.save(any(Pqr.class))).thenAnswer(inv -> inv.getArgument(0));

        PqrResponse response = pqrService.createPqr(request);

        assertThat(response.getRadicado()).matches("PQR-\\d{4}-\\d{4}");
        assertThat(response.getStatus()).isEqualTo(PqrStatus.SUBMITTED);
        assertThat(response.getType()).isEqualTo(PqrType.COMPLAINT);
    }

    @Test
    @DisplayName("Should find a PQR by filing number")
    void shouldFindByRadicado() {
        when(pqrRepository.findByRadicado("PQR-2026-1234")).thenReturn(Optional.of(samplePqr));

        assertThat(pqrService.getPqrByRadicado("PQR-2026-1234").getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when filing number does not exist")
    void shouldThrowWhenRadicadoMissing() {
        when(pqrRepository.findByRadicado("PQR-0000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pqrService.getPqrByRadicado("PQR-0000"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("PQR-0000");
    }

    @Test
    @DisplayName("Should list PQRs by citizen and list all")
    void shouldListPqrs() {
        when(pqrRepository.findByCitizenId("citizen-1")).thenReturn(List.of(samplePqr));
        when(pqrRepository.findAll()).thenReturn(List.of(samplePqr));

        assertThat(pqrService.getPqrsByCitizenId("citizen-1")).hasSize(1);
        assertThat(pqrService.getAllPqrs()).hasSize(1);
    }

    @Test
    @DisplayName("Should move SUBMITTED to UNDER_REVIEW")
    void shouldUpdateStatus() {
        when(pqrRepository.findById(1L)).thenReturn(Optional.of(samplePqr));
        when(pqrRepository.save(any(Pqr.class))).thenAnswer(inv -> inv.getArgument(0));

        PqrResponse response = pqrService.updatePqrStatus(1L, request(PqrStatus.UNDER_REVIEW, null));

        assertThat(response.getStatus()).isEqualTo(PqrStatus.UNDER_REVIEW);
        assertThat(response.getRespondedAt()).isNull();
    }

    @Test
    @DisplayName("Should reject an invalid transition")
    void shouldRejectInvalidTransition() {
        when(pqrRepository.findById(1L)).thenReturn(Optional.of(samplePqr));

        assertThatThrownBy(() -> pqrService.updatePqrStatus(1L, request(PqrStatus.RESOLVED, "done")))
                .isInstanceOf(InvalidPqrStateException.class)
                .hasMessageContaining("Invalid status transition from SUBMITTED to RESOLVED");
        verify(pqrRepository, never()).save(any(Pqr.class));
    }

    @Test
    @DisplayName("Should require a response to resolve a PQR")
    void shouldRequireResponseToResolve() {
        samplePqr.setStatus(PqrStatus.IN_PROGRESS);
        when(pqrRepository.findById(1L)).thenReturn(Optional.of(samplePqr));

        assertThatThrownBy(() -> pqrService.updatePqrStatus(1L, request(PqrStatus.RESOLVED, "  ")))
                .isInstanceOf(InvalidPqrStateException.class)
                .hasMessageContaining("response is required");
    }

    @Test
    @DisplayName("Should store the response and timestamp when resolving")
    void shouldStoreResponseWhenResolving() {
        samplePqr.setStatus(PqrStatus.IN_PROGRESS);
        when(pqrRepository.findById(1L)).thenReturn(Optional.of(samplePqr));
        when(pqrRepository.save(any(Pqr.class))).thenAnswer(inv -> inv.getArgument(0));

        PqrResponse response = pqrService.updatePqrStatus(1L, request(PqrStatus.RESOLVED, "Advisory scheduled"));

        assertThat(response.getStatus()).isEqualTo(PqrStatus.RESOLVED);
        assertThat(response.getResponse()).isEqualTo("Advisory scheduled");
        assertThat(response.getRespondedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when updating a missing PQR")
    void shouldThrowWhenUpdatingMissing() {
        when(pqrRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pqrService.updatePqrStatus(99L, request(PqrStatus.UNDER_REVIEW, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
