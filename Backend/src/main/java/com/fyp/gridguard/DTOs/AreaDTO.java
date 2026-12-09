package com.fyp.gridguard.DTOs;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AreaDTO {
    private Long id;
    private String name;
    private String code;
    private String type;
    private Double currentLoadKw;
    private LocalDateTime updatedAt;
    private Long substationId;
}
