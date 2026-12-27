package com.yogastudio.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private Cors cors = new Cors();
    private Jwt jwt = new Jwt();
    private Payment payment = new Payment();
    private Video video = new Video();
    private Security security = new Security();
    private Mail mail = new Mail();
    private Seed seed = new Seed();
    private Chatbot chatbot = new Chatbot();

    public static class Cors {
        private String allowedOrigins = "*";
        public String getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(String allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class Jwt {
        private String secret = "zenflow-yoga-super-secret-jwt-key-2026-change-in-production";
        private long expirationMs = 86400000L;
        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getExpirationMs() { return expirationMs; }
        public void setExpirationMs(long expirationMs) { this.expirationMs = expirationMs; }
    }

    public static class Payment {
        private String gatewaySecret = "yoga-gateway-hmac-secret-2026";
        private String baseUrl = "http://localhost:8080";
        private String bankName = "Vietcombank - CN TP.HCM";
        private String bankAccountNo = "1029384756";
        private String bankAccountHolder = "CONG TY TNHH YOGA DAILY";
        public String getGatewaySecret() { return gatewaySecret; }
        public void setGatewaySecret(String gatewaySecret) { this.gatewaySecret = gatewaySecret; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public String getBankName() { return bankName; }
        public void setBankName(String bankName) { this.bankName = bankName; }
        public String getBankAccountNo() { return bankAccountNo; }
        public void setBankAccountNo(String bankAccountNo) { this.bankAccountNo = bankAccountNo; }
        public String getBankAccountHolder() { return bankAccountHolder; }
        public void setBankAccountHolder(String bankAccountHolder) { this.bankAccountHolder = bankAccountHolder; }
    }

    public static class Video {
        private String signingSecret = "yoga-video-token-signing-secret-2026";
        private long tokenTtlSeconds = 1800L;
        public String getSigningSecret() { return signingSecret; }
        public void setSigningSecret(String signingSecret) { this.signingSecret = signingSecret; }
        public long getTokenTtlSeconds() { return tokenTtlSeconds; }
        public void setTokenTtlSeconds(long tokenTtlSeconds) { this.tokenTtlSeconds = tokenTtlSeconds; }
    }

    public static class Security {
        private int maxFailedLoginAttempts = 5;
        private int lockDurationMinutes = 15;
        private int leadCooldownSeconds = 60;
        public int getMaxFailedLoginAttempts() { return maxFailedLoginAttempts; }
        public void setMaxFailedLoginAttempts(int maxFailedLoginAttempts) { this.maxFailedLoginAttempts = maxFailedLoginAttempts; }
        public int getLockDurationMinutes() { return lockDurationMinutes; }
        public void setLockDurationMinutes(int lockDurationMinutes) { this.lockDurationMinutes = lockDurationMinutes; }
        public int getLeadCooldownSeconds() { return leadCooldownSeconds; }
        public void setLeadCooldownSeconds(int leadCooldownSeconds) { this.leadCooldownSeconds = leadCooldownSeconds; }
    }

    public static class Mail {
        private String from = "no-reply@yogadaily.vn";
        public String getFrom() { return from; }
        public void setFrom(String from) { this.from = from; }
    }

    public static class Seed {
        private boolean enabled = true;
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }

    public static class Chatbot {
        private boolean enabled = true;
        private String geminiApiKey = "";
        private String geminiModel = "gemini-3.5-flash-lite";
        private String geminiApiUrl = "https://generativelanguage.googleapis.com/v1beta/interactions";
        private int timeoutSeconds = 12;
        private int rateLimitPerMinute = 20;
        private int maxHistoryTurns = 6;
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getGeminiApiKey() { return geminiApiKey; }
        public void setGeminiApiKey(String geminiApiKey) { this.geminiApiKey = geminiApiKey; }
        public String getGeminiModel() { return geminiModel; }
        public void setGeminiModel(String geminiModel) { this.geminiModel = geminiModel; }
        public String getGeminiApiUrl() { return geminiApiUrl; }
        public void setGeminiApiUrl(String geminiApiUrl) { this.geminiApiUrl = geminiApiUrl; }
        public int getTimeoutSeconds() { return timeoutSeconds; }
        public void setTimeoutSeconds(int timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }
        public int getRateLimitPerMinute() { return rateLimitPerMinute; }
        public void setRateLimitPerMinute(int rateLimitPerMinute) { this.rateLimitPerMinute = rateLimitPerMinute; }
        public int getMaxHistoryTurns() { return maxHistoryTurns; }
        public void setMaxHistoryTurns(int maxHistoryTurns) { this.maxHistoryTurns = maxHistoryTurns; }
    }

    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }
    public Jwt getJwt() { return jwt; }
    public void setJwt(Jwt jwt) { this.jwt = jwt; }
    public Payment getPayment() { return payment; }
    public void setPayment(Payment payment) { this.payment = payment; }
    public Video getVideo() { return video; }
    public void setVideo(Video video) { this.video = video; }
    public Security getSecurity() { return security; }
    public void setSecurity(Security security) { this.security = security; }
    public Mail getMail() { return mail; }
    public void setMail(Mail mail) { this.mail = mail; }
    public Seed getSeed() { return seed; }
    public void setSeed(Seed seed) { this.seed = seed; }
    public Chatbot getChatbot() { return chatbot; }
    public void setChatbot(Chatbot chatbot) { this.chatbot = chatbot; }
}
