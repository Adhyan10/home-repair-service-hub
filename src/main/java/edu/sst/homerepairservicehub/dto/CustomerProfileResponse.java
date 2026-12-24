package edu.sst.homerepairservicehub.dto;

import java.util.Set;

public record CustomerProfileResponse(
        Long id,
        String name,
        String email,
        String description,
        Set<String> tags
) {
}
