package com.yogastudio.modules.chatbot;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatbotFaqRepository extends JpaRepository<ChatbotFaq, Long> {
    List<ChatbotFaq> findByActiveTrueOrderByPriorityAscIdAsc();
    List<ChatbotFaq> findAllByOrderByPriorityAscIdAsc();
    long countByActiveTrue();
}
