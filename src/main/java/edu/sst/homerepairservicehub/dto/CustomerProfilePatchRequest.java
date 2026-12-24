package edu.sst.homerepairservicehub.dto;

import java.util.Set;

public record CustomerProfilePatchRequest(
        String name,
        String email,
        String description,
        Set<String> tags
) {
}
