package com.lexia.pqr.service.impl;

import com.lexia.pqr.dto.CreatePqrRequest;
import com.lexia.pqr.dto.PqrResponse;
import com.lexia.pqr.dto.UpdatePqrStatusRequest;
import com.lexia.pqr.exception.InvalidPqrStateException;
import com.lexia.pqr.exception.ResourceNotFoundException;
import com.lexia.pqr.model.Pqr;
import com.lexia.pqr.model.PqrStatus;
import com.lexia.pqr.repository.PqrRepository;
import com.lexia.pqr.service.PqrService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
@Slf4j
public class PqrServiceImpl implements PqrService {

    private final PqrRepository pqrRepository;

    @Override
    @Transactional
    public PqrResponse createPqr(CreatePqrRequest request) {
        String generatedRadicado = generateUniqueRadicado();

        Pqr pqr = Pqr.builder()
                .radicado(generatedRadicado)
                .citizenId(request.getCitizenId())
                .type(request.getType())
                .title(request.getTitle())
                .description(request.getDescription())
                .category(request.getCategory())
                .status(PqrStatus.SUBMITTED)
                .build();

        Pqr savedPqr = pqrRepository.save(pqr);
        log.info("PQR created with filing number {}", savedPqr.getRadicado());
        return PqrResponse.fromEntity(savedPqr);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PqrResponse> getAllPqrs() {
        return pqrRepository.findAll().stream()
                .map(PqrResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PqrResponse getPqrByRadicado(String radicado) {
        Pqr pqr = pqrRepository.findByRadicado(radicado)
                .orElseThrow(() -> new ResourceNotFoundException("No PQR found with filing number: " + radicado));
        return PqrResponse.fromEntity(pqr);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PqrResponse> getPqrsByCitizenId(String citizenId) {
        return pqrRepository.findByCitizenId(citizenId).stream()
                .map(PqrResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public PqrResponse updatePqrStatus(Long id, UpdatePqrStatusRequest request) {
        Pqr pqr = pqrRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No PQR found with ID: " + id));

        PqrStatus current = pqr.getStatus();
        PqrStatus target = request.getStatus();

        if (!current.canTransitionTo(target)) {
            throw new InvalidPqrStateException(String.format(
                    "Invalid status transition from %s to %s. Allowed: %s",
                    current, target, current.allowedTransitions()));
        }

        boolean hasResponse = request.getResponse() != null && !request.getResponse().isBlank();
        if (target == PqrStatus.RESOLVED && !hasResponse) {
            throw new InvalidPqrStateException("A response is required to resolve a PQR");
        }

        if (hasResponse) {
            pqr.setResponse(request.getResponse().trim());
            pqr.setRespondedAt(LocalDateTime.now());
        }
        pqr.setStatus(target);

        log.info("PQR {} moved from {} to {}", pqr.getRadicado(), current, target);
        return PqrResponse.fromEntity(pqrRepository.save(pqr));
    }

    private String generateUniqueRadicado() {
        int currentYear = Year.now().getValue();
        String radicado;
        do {
            int randomSeq = ThreadLocalRandom.current().nextInt(1000, 9999);
            radicado = String.format("PQR-%d-%04d", currentYear, randomSeq);
        } while (pqrRepository.existsByRadicado(radicado));
        return radicado;
    }
}
