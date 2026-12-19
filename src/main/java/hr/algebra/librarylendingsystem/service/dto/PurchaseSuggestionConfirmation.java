package hr.algebra.librarylendingsystem.service.dto;

import java.util.List;
import java.util.Map;

public record PurchaseSuggestionConfirmation(
        Long reviewedAiResultId,
        List<Map<String, Object>> confirmedCategories,
        List<Map<String, Object>> confirmedDuplicates
) {

    public PurchaseSuggestionConfirmation {
        confirmedCategories = immutableSnapshots(
                confirmedCategories
        );

        confirmedDuplicates = immutableSnapshots(
                confirmedDuplicates
        );
    }

    private static List<Map<String, Object>> immutableSnapshots(
            List<Map<String, Object>> snapshots
    ) {
        return snapshots.stream()
                .map(Map::copyOf)
                .toList();
    }
}