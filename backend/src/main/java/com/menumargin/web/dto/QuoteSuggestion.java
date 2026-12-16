package com.menumargin.web.dto;

import java.util.List;

public record QuoteSuggestion(Long quoteId, String parser, List<SuggestedLine> lines) {
}
