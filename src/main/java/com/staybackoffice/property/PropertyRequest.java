package com.staybackoffice.property;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PropertyRequest(@NotBlank @Size(max = 100) String name) {
}
