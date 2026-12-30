package com.alive.backend.dto.admin;

import java.util.List;

public record AdminEventPage(List<AdminEventSummaryResponse> items, long total) {}
