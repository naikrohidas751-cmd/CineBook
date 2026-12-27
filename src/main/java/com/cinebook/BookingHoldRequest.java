package com.cinebook;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BookingHoldRequest(@NotBlank @Size(max = 180) String showtimeId,
                                @NotEmpty @Size(max = 10) List<@NotBlank @Size(max = 8) String> seats) { }
