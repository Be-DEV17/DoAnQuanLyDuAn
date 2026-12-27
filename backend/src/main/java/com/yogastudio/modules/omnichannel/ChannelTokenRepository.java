package com.yogastudio.modules.omnichannel;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ChannelTokenRepository extends JpaRepository<ChannelToken, Long> {
    Optional<ChannelToken> findByChannelIgnoreCase(String channel);
}
