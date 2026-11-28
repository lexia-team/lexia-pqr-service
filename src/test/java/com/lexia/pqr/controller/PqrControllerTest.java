package com.lexia.pqr.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lexia.pqr.dto.CreatePqrRequest;
import com.lexia.pqr.dto.PqrResponse;
import com.lexia.pqr.dto.UpdatePqrStatusRequest;
import com.lexia.pqr.exception.GlobalExceptionHandler;
import com.lexia.pqr.exception.InvalidPqrStateException;
import com.lexia.pqr.exception.ResourceNotFoundException;
import com.lexia.pqr.model.PqrStatus;
import com.lexia.pqr.model.PqrType;
import com.lexia.pqr.service.PqrService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PqrControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private PqrService pqrService;

    @InjectMocks
    private PqrController pqrController;

    private PqrResponse sample;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(pqrController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        sample = PqrResponse.builder()
                .id(1L)
                .radicado("PQR-2026-3565")
                .citizenId("citizen-1")
                .type(PqrType.PETITION)
                .title("Child support advisory")
                .description("Request for legal guidance")
                .status(PqrStatus.SUBMITTED)
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/pqrs returns 201 with the generated filing number")
    void shouldCreate() throws Exception {
        CreatePqrRequest request = CreatePqrRequest.builder()
                .citizenId("citizen-1")
                .type(PqrType.PETITION)
                .title("Child support advisory")
                .description("Request for legal guidance")
                .build();
        when(pqrService.createPqr(any(CreatePqrRequest.class))).thenReturn(sample);

        mockMvc.perform(post("/api/v1/pqrs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.radicado").value("PQR-2026-3565"))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    @DisplayName("POST /api/v1/pqrs with an empty payload returns 400 with field errors")
    void shouldReturn400OnEmptyPayload() throws Exception {
        mockMvc.perform(post("/api/v1/pqrs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.validationErrors.citizenId").exists())
                .andExpect(jsonPath("$.validationErrors.type").exists())
                .andExpect(jsonPath("$.validationErrors.title").exists())
                .andExpect(jsonPath("$.validationErrors.description").exists());
    }

    @Test
    @DisplayName("POST /api/v1/pqrs with malformed JSON returns 400")
    void shouldReturn400OnMalformedJson() throws Exception {
        mockMvc.perform(post("/api/v1/pqrs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("GET /api/v1/pqrs returns the list")
    void shouldListAll() throws Exception {
        when(pqrService.getAllPqrs()).thenReturn(List.of(sample));

        mockMvc.perform(get("/api/v1/pqrs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("GET /api/v1/pqrs/radicado/{radicado} returns 200, or 404 with standardized error")
    void shouldGetByRadicado() throws Exception {
        when(pqrService.getPqrByRadicado("PQR-2026-3565")).thenReturn(sample);
        when(pqrService.getPqrByRadicado("PQR-0000"))
                .thenThrow(new ResourceNotFoundException("No PQR found with filing number: PQR-0000"));

        mockMvc.perform(get("/api/v1/pqrs/radicado/PQR-2026-3565"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.radicado").value("PQR-2026-3565"));

        mockMvc.perform(get("/api/v1/pqrs/radicado/PQR-0000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("No PQR found with filing number: PQR-0000"));
    }

    @Test
    @DisplayName("GET /api/v1/pqrs/citizen/{citizenId} returns the citizen history")
    void shouldGetByCitizen() throws Exception {
        when(pqrService.getPqrsByCitizenId("citizen-1")).thenReturn(List.of(sample));

        mockMvc.perform(get("/api/v1/pqrs/citizen/citizen-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].citizenId").value("citizen-1"));
    }

    @Test
    @DisplayName("PATCH /api/v1/pqrs/{id}/status returns 200 on valid transition")
    void shouldUpdateStatus() throws Exception {
        PqrResponse updated = PqrResponse.builder().id(1L).status(PqrStatus.UNDER_REVIEW).build();
        when(pqrService.updatePqrStatus(eq(1L), any(UpdatePqrStatusRequest.class))).thenReturn(updated);

        mockMvc.perform(patch("/api/v1/pqrs/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"UNDER_REVIEW\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));
    }

    @Test
    @DisplayName("PATCH /api/v1/pqrs/{id}/status returns 400 on invalid transition and when status is missing")
    void shouldReturn400OnInvalidTransition() throws Exception {
        when(pqrService.updatePqrStatus(eq(1L), any(UpdatePqrStatusRequest.class)))
                .thenThrow(new InvalidPqrStateException("Invalid status transition from CLOSED to SUBMITTED"));

        mockMvc.perform(patch("/api/v1/pqrs/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SUBMITTED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid status transition from CLOSED to SUBMITTED"));

        mockMvc.perform(patch("/api/v1/pqrs/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.status").exists());
    }
}
