package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class CustomerProfileService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final CustomerProfileRepository profileRepository;

    public CustomerProfileService(CustomerProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        String name = requireNonBlank(request.name(), "name");
        String email = validateEmail(request.email());
        ensureEmailAvailable(email, null);

        CustomerProfile profile = new CustomerProfile(
                name,
                email,
                normalizeOptionalText(request.description()),
                cleanTags(request.tags())
        );
        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> findAll() {
        return profileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        CustomerProfile profile = getOrThrow(id);
        String name = requireNonBlank(request.name(), "name");
        String email = validateEmail(request.email());
        ensureEmailAvailable(email, id);

        profile.setName(name);
        profile.setEmail(email);
        profile.setDescription(normalizeOptionalText(request.description()));
        profile.setTags(cleanTags(request.tags()));
        return toResponse(profileRepository.save(profile));
    }

    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        CustomerProfile profile = getOrThrow(id);

        if (request.name() != null) {
            profile.setName(requireNonBlank(request.name(), "name"));
        }
        if (request.email() != null) {
            String email = validateEmail(request.email());
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.description() != null) {
            profile.setDescription(normalizeOptionalText(request.description()));
        }
        if (request.tags() != null) {
            profile.setTags(cleanTags(request.tags()));
        }

        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> searchByTag(String tag) {
        String cleaned = requireNonBlank(tag, "tag");
        return profileRepository.findDistinctByTag(cleaned).stream()
                .map(this::toResponse)
                .toList();
    }

    private CustomerProfile getOrThrow(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer profile not found: " + id));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        profileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (currentProfileId == null || !existing.getId().equals(currentProfileId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Contact email is already in use: " + email);
            }
        });
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, fieldName + " must not be blank");
        }
        return value.trim();
    }

    private String validateEmail(String rawEmail) {
        String email = requireNonBlank(rawEmail, "email").toLowerCase();
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid email format: " + rawEmail);
        }
        return email;
    }

    private String normalizeOptionalText(String value) {
        return value == null ? null : value.trim();
    }

    private Set<String> cleanTags(Set<String> rawTags) {
        Set<String> cleaned = new LinkedHashSet<>();
        if (rawTags == null) {
            return cleaned;
        }
        for (String tag : rawTags) {
            if (tag != null && !tag.isBlank()) {
                cleaned.add(tag.trim());
            }
        }
        return cleaned;
    }

    private CustomerProfileResponse toResponse(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getDescription(),
                new LinkedHashSet<>(profile.getTags())
        );
    }
}
