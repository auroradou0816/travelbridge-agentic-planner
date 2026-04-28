package com.auroradou.travelbridge.session;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SessionMemoryService {

    private final Map<String, Deque<Message>> store = new ConcurrentHashMap<>();
    private final int maxRounds;

    public SessionMemoryService(@Value("${travel.session.max-history-rounds:10}") int maxRounds) {
        this.maxRounds = maxRounds;
    }

    public List<Message> getRecent(String sessionId, int n) {
        Deque<Message> queue = store.get(sessionId);
        if (queue == null) {
            return List.of();
        }
        List<Message> all = new ArrayList<>(queue);
        int from = Math.max(0, all.size() - n * 2);
        return all.subList(from, all.size());
    }

    public void append(String sessionId, String userMsg, String assistantMsg) {
        Deque<Message> queue = store.computeIfAbsent(sessionId, key -> new ArrayDeque<>());
        synchronized (queue) {
            queue.addLast(new UserMessage(userMsg));
            queue.addLast(new AssistantMessage(assistantMsg));
            int limit = maxRounds * 2;
            while (queue.size() > limit) {
                queue.pollFirst();
            }
        }
    }
}
