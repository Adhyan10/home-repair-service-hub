package edu.sst.homerepairservicehub.dto;

import java.util.Set;

public record CustomerProfileReplaceRequest(
        String name,
        String email,
        String description,
        Set<String> tags
) {
}
