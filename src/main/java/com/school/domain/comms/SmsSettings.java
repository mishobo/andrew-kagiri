package com.school.domain.comms;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

import java.time.LocalDateTime;

@Entity
@Table(name = "sms_settings")
@Filter(name = TenantEntity.TENANT_FILTER)
public class SmsSettings extends TenantEntity {

    @Column(nullable = false, length = 40)
    private String provider = "LEMBUR (Airtouch)";

    @Column(name = "sender_id", length = 20)
    private String senderId;

    @Column(name = "api_url")
    private String apiUrl;

    @Column(name = "api_key")
    private String apiKey;

    private String password;

    @Column(name = "balance_cache", nullable = false)
    private int balanceCache;

    @Column(name = "balance_checked_at")
    private LocalDateTime balanceCheckedAt;

    public boolean isConfigured() {
        return apiUrl != null && !apiUrl.isBlank() && apiKey != null && !apiKey.isBlank();
    }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public String getApiUrl() { return apiUrl; }
    public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public int getBalanceCache() { return balanceCache; }
    public void setBalanceCache(int balanceCache) { this.balanceCache = balanceCache; }
    public LocalDateTime getBalanceCheckedAt() { return balanceCheckedAt; }
    public void setBalanceCheckedAt(LocalDateTime balanceCheckedAt) { this.balanceCheckedAt = balanceCheckedAt; }
}
