package edu.sst.homerepairservicehub.dto;

import java.util.Set;

public record RepairRequestReplaceRequest(
        String title,
        String description,
        Set<String> tags,
        Long customerId
) {
}
