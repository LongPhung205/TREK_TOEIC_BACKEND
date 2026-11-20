package com.phungvanlong.trektoeic.classroom.service;

import com.phungvanlong.trektoeic.classroom.dto.request.CreateCampusRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.UpdateCampusGeofenceRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.UpdateCampusRequest;
import com.phungvanlong.trektoeic.classroom.dto.response.CampusResponse;

import java.util.List;

public interface CampusService {

    List<CampusResponse> getAllCampuses(String keyword, String status);

    CampusResponse getCampusById(Long id);

    CampusResponse createCampus(CreateCampusRequest request);

    CampusResponse updateCampus(Long id, UpdateCampusRequest request);

    CampusResponse updateCampusGeofence(Long id, UpdateCampusGeofenceRequest request);

    void deleteCampus(Long id);
}

