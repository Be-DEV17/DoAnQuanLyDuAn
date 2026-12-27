package com.yogastudio.modules.omnichannel;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "social_channel_links")
public class SocialChannelLink {

    public static final String DEFAULT_KEY = "DEFAULT";
    public static final String DEFAULT_FACEBOOK_URL = "https://www.facebook.com/thanh.phuc.930603";
    public static final String DEFAULT_ZALO_URL = "https://zalo.me/02838996868";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "config_key", nullable = false, unique = true, length = 40)
    private String configKey = DEFAULT_KEY;

    @Column(name = "facebook_url", length = 500)
    private String facebookUrl = DEFAULT_FACEBOOK_URL;

    @Column(name = "zalo_url", length = 500)
    private String zaloUrl = DEFAULT_ZALO_URL;

    @Column(name = "facebook_label", length = 120)
    private String facebookLabel = "Facebook ZenflowYOGA";

    @Column(name = "zalo_label", length = 120)
    private String zaloLabel = "Zalo ZenflowYOGA";

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PrePersist
    @PreUpdate
    public void onTouch() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getConfigKey() { return configKey; }
    public void setConfigKey(String configKey) { this.configKey = configKey; }
    public String getFacebookUrl() { return facebookUrl; }
    public void setFacebookUrl(String facebookUrl) { this.facebookUrl = facebookUrl; }
    public String getZaloUrl() { return zaloUrl; }
    public void setZaloUrl(String zaloUrl) { this.zaloUrl = zaloUrl; }
    public String getFacebookLabel() { return facebookLabel; }
    public void setFacebookLabel(String facebookLabel) { this.facebookLabel = facebookLabel; }
    public String getZaloLabel() { return zaloLabel; }
    public void setZaloLabel(String zaloLabel) { this.zaloLabel = zaloLabel; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
