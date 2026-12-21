package com.phungvanlong.trektoeic.classroom.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassroomStatsResponse {

    private long totalRooms;
    private long availableRooms;
    private long maintenanceRooms;
    private long totalCapacity;
}
