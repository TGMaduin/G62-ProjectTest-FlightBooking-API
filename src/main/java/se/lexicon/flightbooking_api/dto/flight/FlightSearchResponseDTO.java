package se.lexicon.flightbooking_api.dto.flight;

import java.util.List;

public record FlightSearchResponseDTO(
        List<FlightSearchResultDTO> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}