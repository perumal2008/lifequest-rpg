package com.perumal.lifequest.ai;

public interface AiProvider {
    record AiResult(String content, String providerUsed, boolean fallbackUsed) {}
    AiResult generate(String systemPrompt, String userPrompt);
}
