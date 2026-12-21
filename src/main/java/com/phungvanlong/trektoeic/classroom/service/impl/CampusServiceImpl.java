package com.phungvanlong.trektoeic.classroom.service.impl;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.classroom.dto.request.CreateCampusRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.UpdateCampusGeofenceRequest;
import com.phungvanlong.trektoeic.classroom.dto.request.UpdateCampusRequest;
import com.phungvanlong.trektoeic.classroom.dto.response.CampusResponse;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import com.phungvanlong.trektoeic.classroom.mapper.CampusMapper;
import com.phungvanlong.trektoeic.classroom.repository.CampusRepository;
import com.phungvanlong.trektoeic.classroom.repository.ClassroomRepository;
import com.phungvanlong.trektoeic.classroom.service.CampusService;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampusServiceImpl implements CampusService {

    private final CampusRepository campusRepository;
    private final ClassroomRepository classroomRepository;
    private final CampusMapper campusMapper;

    @Override
    @Transactional(readOnly = true)
    public List<CampusResponse> getAllCampuses(String keyword, String status) {
        List<CampusEntity> campuses = campusRepository.findByIsDeletedFalseOrderByNameAsc();

        String kw = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim().toLowerCase() : null;
        String st = (status != null && !status.trim().isEmpty() && !status.equalsIgnoreCase("ALL"))
                ? status.trim().toUpperCase() : null;

        return campuses.stream()
                .filter(c -> matchesKeyword(c, kw) && matchesStatus(c, st))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private boolean matchesKeyword(CampusEntity c, String kw) {
        if (kw == null) {
            return true;
        }
        boolean matchCode = c.getCode() != null && c.getCode().toLowerCase().contains(kw);
        boolean matchName = c.getName() != null && c.getName().toLowerCase().contains(kw);
        boolean matchAddress = c.getAddress() != null && c.getAddress().toLowerCase().contains(kw);
        return matchCode || matchName || matchAddress;
    }

    private boolean matchesStatus(CampusEntity c, String st) {
        if (st == null) {
            return true;
        }
        return st.equalsIgnoreCase(c.getStatus());
    }

    @Override
    @Transactional(readOnly = true)
    public CampusResponse getCampusById(Long id) {
        CampusEntity campus = campusRepository.findById(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.CAMPUS_NOT_FOUND));

        return mapToResponse(campus);
    }

    @Override
    @Transactional
    public CampusResponse createCampus(CreateCampusRequest request) {
        String code = request.getCode().trim().toUpperCase();
        if (campusRepository.existsByCodeAndIsDeletedFalse(code)) {
            throw new AppException(ErrorCode.CAMPUS_CODE_EXISTED);
        }

        String status = (request.getStatus() != null && !request.getStatus().trim().isEmpty())
                ? request.getStatus().trim().toUpperCase() : "ACTIVE";

        CampusEntity campus = CampusEntity.builder()
                .code(code)
                .name(request.getName().trim())
                .address(request.getAddress() != null ? request.getAddress().trim() : null)
                .phone(request.getPhone() != null ? request.getPhone().trim() : null)
                .imageUrl(request.getImageUrl() != null && !request.getImageUrl().isBlank() ? request.getImageUrl().trim() : null)
                .status(status)
                .build();

        CampusEntity saved = campusRepository.save(campus);
        log.info("Tạo mới cơ sở thành công: id={}, code={}, name={}", saved.getId(), saved.getCode(), saved.getName());

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public CampusResponse updateCampus(Long id, UpdateCampusRequest request) {
        CampusEntity campus = campusRepository.findById(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.CAMPUS_NOT_FOUND));

        campus.setName(request.getName().trim());
        campus.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);
        campus.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        if (request.getImageUrl() != null) {
            campus.setImageUrl(request.getImageUrl().isBlank() ? null : request.getImageUrl().trim());
        }
        if (request.getStatus() != null && !request.getStatus().trim().isEmpty()) {
            campus.setStatus(request.getStatus().trim().toUpperCase());
        }

        CampusEntity updated = campusRepository.save(campus);
        log.info("Cập nhật cơ sở thành công: id={}, code={}, name={}", updated.getId(), updated.getCode(), updated.getName());

        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public void deleteCampus(Long id) {
        CampusEntity campus = campusRepository.findById(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.CAMPUS_NOT_FOUND));

        long count = classroomRepository.countByCampusAndIsDeletedFalse(campus.getCode());
        if (count > 0) {
            log.warn("Không thể xóa cơ sở {} vì đang có {} phòng học trực thuộc", campus.getCode(), count);
            throw new AppException(ErrorCode.CAMPUS_HAS_CLASSROOMS);
        }

        campus.setDeleted(true);
        campusRepository.save(campus);
        log.info("Đã xóa mềm cơ sở: id={}, code={}", id, campus.getCode());
    }

    @Override
    @Transactional
    public CampusResponse updateCampusGeofence(Long id, UpdateCampusGeofenceRequest request) {
        CampusEntity campus = campusRepository.findById(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.CAMPUS_NOT_FOUND));

        campus.setLatitude(request.getLatitude());
        campus.setLongitude(request.getLongitude());
        campus.setGeofenceRadiusMeters(request.getGeofenceRadiusMeters());
        campus.setAllowedIpRanges(request.getAllowedIpRanges() != null ? request.getAllowedIpRanges().trim() : null);
        campus.setAllowedWifiSsid(request.getAllowedWifiSsid() != null ? request.getAllowedWifiSsid().trim() : null);
        if (request.getIsNetworkEnforced() != null) {
            campus.setIsNetworkEnforced(request.getIsNetworkEnforced());
        }

        CampusEntity updated = campusRepository.save(campus);
        log.info("Cập nhật Geofence & Network cơ sở thành công: id={}, code={}, lat={}, lng={}, radius={}",
                updated.getId(), updated.getCode(), updated.getLatitude(), updated.getLongitude(), updated.getGeofenceRadiusMeters());

        return mapToResponse(updated);
    }

    private CampusResponse mapToResponse(CampusEntity campus) {
        long roomCount = classroomRepository.countByCampusAndIsDeletedFalse(campus.getCode());
        return campusMapper.toCampusResponse(campus, roomCount);
    }
}

