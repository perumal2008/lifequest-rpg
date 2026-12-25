package com.perumal.lifequest.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Cors cors = new Cors();
    private Rpg rpg = new Rpg();
    private Ai ai = new Ai();
    private Security security = new Security();
    private WebPush webpush = new WebPush();

    public Jwt getJwt() { return jwt; }
    public void setJwt(Jwt jwt) { this.jwt = jwt; }
    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }
    public Rpg getRpg() { return rpg; }
    public void setRpg(Rpg rpg) { this.rpg = rpg; }
    public Ai getAi() { return ai; }
    public void setAi(Ai ai) { this.ai = ai; }
    public Security getSecurity() { return security; }
    public void setSecurity(Security security) { this.security = security; }
    public WebPush getWebpush() { return webpush; }
    public void setWebpush(WebPush webpush) { this.webpush = webpush; }

    public static class Jwt {
        private String secret;
        private long accessExpirationMs = 900_000L;
        private long refreshExpirationMs = 604_800_000L;

        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getAccessExpirationMs() { return accessExpirationMs; }
        public void setAccessExpirationMs(long accessExpirationMs) { this.accessExpirationMs = accessExpirationMs; }
        public long getRefreshExpirationMs() { return refreshExpirationMs; }
        public void setRefreshExpirationMs(long refreshExpirationMs) { this.refreshExpirationMs = refreshExpirationMs; }
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173");

        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class Rpg {
        private long baseXpPerLevel = 500L;
        private long levelStepIncrement = 0L;

        public long getBaseXpPerLevel() { return baseXpPerLevel; }
        public void setBaseXpPerLevel(long baseXpPerLevel) { this.baseXpPerLevel = baseXpPerLevel; }
        public long getLevelStepIncrement() { return levelStepIncrement; }
        public void setLevelStepIncrement(long levelStepIncrement) { this.levelStepIncrement = levelStepIncrement; }
    }

    public static class Ai {
        private String provider = "rule-based";
        private String apiKey = "";
        private String model = "gemini-2.0-flash";
        private String baseUrl = "";
        private int timeoutMs = 20000;

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public int getTimeoutMs() { return timeoutMs; }
        public void setTimeoutMs(int timeoutMs) { this.timeoutMs = timeoutMs; }
    }

    public static class Security {
        private boolean devReturnResetToken = true;
        private int authRateLimitPerMinute = 30;
        private int aiRateLimitPerMinute = 20;
        private int apiRateLimitPerMinute = 180;

        public boolean isDevReturnResetToken() { return devReturnResetToken; }
        public void setDevReturnResetToken(boolean devReturnResetToken) { this.devReturnResetToken = devReturnResetToken; }
        public int getAuthRateLimitPerMinute() { return authRateLimitPerMinute; }
        public void setAuthRateLimitPerMinute(int authRateLimitPerMinute) { this.authRateLimitPerMinute = authRateLimitPerMinute; }
        public int getAiRateLimitPerMinute() { return aiRateLimitPerMinute; }
        public void setAiRateLimitPerMinute(int aiRateLimitPerMinute) { this.aiRateLimitPerMinute = aiRateLimitPerMinute; }
        public int getApiRateLimitPerMinute() { return apiRateLimitPerMinute; }
        public void setApiRateLimitPerMinute(int apiRateLimitPerMinute) { this.apiRateLimitPerMinute = apiRateLimitPerMinute; }
    }

    public static class WebPush {
        private boolean enabled = true;
        private String publicKey = "";
        private String privateKey = "";
        private String subject = "mailto:notifications@lifequest-rpg.app";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getPublicKey() { return publicKey; }
        public void setPublicKey(String publicKey) { this.publicKey = publicKey; }
        public String getPrivateKey() { return privateKey; }
        public void setPrivateKey(String privateKey) { this.privateKey = privateKey; }
        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }
    }
}
