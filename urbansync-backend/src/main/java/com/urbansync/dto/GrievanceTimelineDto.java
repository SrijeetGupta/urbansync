package com.urbansync.dto;

import com.urbansync.entity.GrievanceTimeline;

public record GrievanceTimelineDto(
        String phase,
        String remark,
        String timestamp
) {
    public static GrievanceTimelineDto from(GrievanceTimeline entry) {
        return new GrievanceTimelineDto(
                entry.getPhase(),
                entry.getRemark(),
                entry.getTimestampLabel()
        );
    }
}
