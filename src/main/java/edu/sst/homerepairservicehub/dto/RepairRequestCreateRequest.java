package edu.sst.homerepairservicehub.dto;

import java.util.Set;

public record RepairRequestCreateRequest(
        String title,
        String description,
        Set<String> tags,
        Long customerId
) {
}
