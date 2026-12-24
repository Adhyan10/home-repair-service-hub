package edu.sst.homerepairservicehub.dto;

import java.util.Set;

public record RepairRequestPatchRequest(
        String title,
        String description,
        Set<String> tags,
        Long customerId
) {
}
