package com.lexia.pqr.service;

import com.lexia.pqr.dto.CreatePqrRequest;
import com.lexia.pqr.dto.PqrResponse;
import com.lexia.pqr.dto.UpdatePqrStatusRequest;

import java.util.List;

public interface PqrService {
    PqrResponse createPqr(CreatePqrRequest request);
    List<PqrResponse> getAllPqrs();
    PqrResponse getPqrByRadicado(String radicado);
    List<PqrResponse> getPqrsByCitizenId(String citizenId);
    PqrResponse updatePqrStatus(Long id, UpdatePqrStatusRequest request);
}
