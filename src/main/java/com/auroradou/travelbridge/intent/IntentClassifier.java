package com.auroradou.travelbridge.intent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class IntentClassifier {

    private static final String SYSTEM_PROMPT = """
        你是旅游助手的意图分类器,严格从以下 5 个标签中选 1 个:

        - CHAT: 闲聊/打招呼/与旅游无关
          例: "你好"、"今天心情不错"

        - POLICY: 询问票务规则/改签/退票/行李政策等规则性问题
          例: "经济舱改签要手续费吗"、"行李超重怎么办"

        - TOOL: 询问实时信息,如天气/航班延误/行程推荐
          例: "明天北京天气如何"、"CA981 延误了吗"、"推荐三天京都行程"

        - BOOKING: 订单创建/查询/修改等操作性请求
          例: "帮我订明天去上海的机票"、"查询订单 BK12345"

        - HYBRID: 同时涉及多种意图,或需要多步推理
          例: "订一张去北京的机票,顺便告诉我改签规则"

        只输出一个标签词(CHAT/POLICY/TOOL/BOOKING/HYBRID),不要任何其他内容。
        """;

    private final ChatModel chatModel;

    public IntentType classify(String userInput, List<Message> recentHistory) {
        try {
            ChatOptions options = ChatOptions.builder().temperature(0.0).build();
            var spec = ChatClient.create(chatModel).prompt()
                .system(SYSTEM_PROMPT)
                .options(options);
            if (recentHistory != null && !recentHistory.isEmpty()) {
                spec = spec.messages(recentHistory);
            }
            String raw = spec.user(userInput).call().content();
            log.debug("Classifier raw output: {}", raw);
            IntentType result = IntentType.fromString(raw);
            MDC.put("intent", result.name());
            log.info("Classified intent={} for input='{}'", result, truncate(userInput));
            return result;
        } catch (Exception e) {
            log.warn("Intent classify failed, fallback to CHAT: {}", e.getMessage());
            MDC.put("intent", IntentType.CHAT.name());
            return IntentType.CHAT;
        }
    }

    private String truncate(String value) {
        if (value == null) {
            return "";
        }
        return value.length() > 60 ? value.substring(0, 60) + "..." : value;
    }
}
