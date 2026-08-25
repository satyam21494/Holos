package com.holos.provider.plivo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record CreatePlivoPortInRequest(
        @NotBlank @Size(min = 2, max = 2) String countryIso,
        @NotEmpty @Size(max = 20) List<@NotBlank String> numbers,
        @NotBlank String loaDocumentRef,
        String invoiceDocumentRef,
        String carrierAccountRef,
        String pin,
        LocalDate requestedDate
) { }
