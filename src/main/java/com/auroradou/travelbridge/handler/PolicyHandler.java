package com.auroradou.travelbridge.handler;

import com.auroradou.travelbridge.intent.IntentType;
import com.auroradou.travelbridge.rag.RagRetrievalService;
import com.auroradou.travelbridge.session.SessionMemoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class PolicyHandler implements IntentHandler {

    private static final String SYSTEM = """
        你是 Springfly 航司的政策顾问。严格基于下方"参考资料"回答用户问题。

        规则:
        1. 只使用参考资料里的事实,不要编造金额/时限/百分比
        2. 参考资料里找不到答案时,明确说明"当前政策库未覆盖此情况,建议联系客服"
        3. 涉及数字(费用、小时数)时必须引用原文
        4. 回答简洁、条理清晰,可用 bullet
        """;

    private static final String USER_TEMPLATE = """
        参考资料:
        ---
        {context}
        ---

        用户问题: {question}
        """;

    private final ChatModel chatModel;
    private final RagRetrievalService rag;
    private final SessionMemoryService memory;

    @Override
    public IntentType supports() {
        return IntentType.POLICY;
    }

    @Override
    public Flux<String> handle(String input, String sessionId) {
        log.info("Handling POLICY intent for sessionId={}", sessionId);
        List<Document> docs = rag.retrieve(input, 4);
        if (docs.isEmpty()) {
            log.warn("No policy docs retrieved for input='{}'", input);
            return Flux.just("抱歉,当前政策库暂未覆盖这个问题,建议联系人工客服。");
        }
        String context = docs.stream()
            .map(document -> "[" + document.getMetadata().getOrDefault("category", "misc") + "] " + document.getText())
            .collect(Collectors.joining("\n\n"));

        var history = memory.getRecent(sessionId, 3);
        var spec = ChatClient.create(chatModel).prompt().system(SYSTEM);
        if (!history.isEmpty()) {
            spec = spec.messages(history);
        }
        return spec.user(user -> user.text(USER_TEMPLATE).param("context", context).param("question", input))
            .stream()
            .content();
    }
}
