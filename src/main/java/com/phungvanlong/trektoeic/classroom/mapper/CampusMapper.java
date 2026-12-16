package com.phungvanlong.trektoeic.classroom.mapper;

import com.phungvanlong.trektoeic.classroom.dto.response.CampusResponse;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper for CampusEntity to CampusResponse.
 */
@Component
public class CampusMapper {

    public CampusResponse toCampusResponse(CampusEntity campus, long classroomCount) {
        if (campus == null) {
            return null;
        }

        return CampusResponse.builder()
                .id(campus.getId())
                .code(campus.getCode())
                .name(campus.getName())
                .address(campus.getAddress())
                .phone(campus.getPhone())
                .imageUrl(campus.getImageUrl())
                .status(campus.getStatus())
                .classroomCount(classroomCount)
                .latitude(campus.getLatitude())
                .longitude(campus.getLongitude())
                .geofenceRadiusMeters(campus.getGeofenceRadiusMeters())
                .allowedIpRanges(campus.getAllowedIpRanges())
                .allowedWifiSsid(campus.getAllowedWifiSsid())
                .isNetworkEnforced(campus.getIsNetworkEnforced())
                .createdAt(campus.getCreatedAt())
                .updatedAt(campus.getUpdatedAt())
                .build();
    }
}
