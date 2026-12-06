package com.icl.codelabs_c.domain.port;

import com.icl.codelabs_c.domain.model.CompletionItem;

import java.util.List;

public interface AutoCompleteEngine {
    List<CompletionItem> suggest(String source, int cursorPosition);
    int findTokenStart(String source, int cursorPosition);
}
