package com.auroradou.travelbridge.handler;

import com.auroradou.travelbridge.intent.IntentType;
import com.auroradou.travelbridge.rag.RagRetrievalService;
import com.auroradou.travelbridge.service.BookingTools;
import com.auroradou.travelbridge.service.ValidationTools;
import com.auroradou.travelbridge.session.SessionMemoryService;
import com.auroradou.travelbridge.tools.FlightDelayTool;
import com.auroradou.travelbridge.tools.TripRecommendationTool;
import com.auroradou.travelbridge.tools.WeatherTool;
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
public class HybridHandler implements IntentHandler {

    private static final String SYSTEM = """
        你是 Springfly 综合助手,需要同时处理政策咨询、实时信息查询、订单操作。
        可用参考资料(来自政策知识库)已经附在用户消息下方,请结合参考资料回答政策相关部分;
        如果还需要实时信息(天气、航班延误、行程推荐)或订单操作,请调用对应工具。
        按以下原则回答:
        1. 先拆解用户请求包含哪些子问题
        2. 政策类子问题用参考资料回答,不编造数字
        3. 实时/订单类子问题调用工具
        4. 最后用中文给出综合答复,条理清晰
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
    private final BookingTools bookingTools;
    private final ValidationTools validationTools;
    private final WeatherTool weatherTool;
    private final FlightDelayTool delayTool;
    private final TripRecommendationTool tripTool;
    private final SessionMemoryService memory;

    @Override
    public IntentType supports() {
        return IntentType.HYBRID;
    }

    @Override
    public Flux<String> handle(String input, String sessionId) {
        log.info("Handling HYBRID intent for sessionId={}", sessionId);
        List<Document> docs = rag.retrieve(input, 3);
        String context = docs.isEmpty()
            ? "(无相关政策文档,纯靠工具完成)"
            : docs.stream()
                .map(document -> "[" + document.getMetadata().getOrDefault("category", "misc") + "] " + document.getText())
                .collect(Collectors.joining("\n\n"));

        var history = memory.getRecent(sessionId, 3);
        var spec = ChatClient.create(chatModel).prompt()
            .system(SYSTEM)
            .tools(bookingTools, validationTools, weatherTool, delayTool, tripTool);
        if (!history.isEmpty()) {
            spec = spec.messages(history);
        }
        return spec.user(user -> user.text(USER_TEMPLATE).param("context", context).param("question", input))
            .stream()
            .content();
    }
}
