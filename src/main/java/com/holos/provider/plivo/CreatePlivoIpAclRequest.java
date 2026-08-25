package com.holos.provider.plivo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record CreatePlivoIpAclRequest(@NotBlank String name, @NotEmpty List<@NotBlank String> ipAddresses) { }
