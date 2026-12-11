package br.com.ottimizza.pluggysync.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DeleteItemsResult {

    private final int requested;
    private final int deleted;
    private final int alreadyGone;
    private final int failed;
    private final List<FailedItem> failures;

    @Getter
    @AllArgsConstructor
    public static class FailedItem {

        private final String itemId;
        private final int status;
        private final String message;
    }
}
