package com.auroradou.travelbridge.handler;

import com.auroradou.travelbridge.intent.IntentType;
import com.auroradou.travelbridge.service.BookingTools;
import com.auroradou.travelbridge.service.ValidationTools;
import com.auroradou.travelbridge.session.SessionMemoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

@Component
@RequiredArgsConstructor
@Slf4j
public class BookingHandler implements IntentHandler {

    private static final String SYSTEM = """
        你是 Springfly 预订助手。用户要创建、查询、修改、取消订单时,使用下列订单工具完成操作。
        - 修改或取消之前,必须先调用 get booking details 工具确认当前信息
        - 涉及费用变动时,明确告知用户收费,再调用工具
        - 不要凭空捏造订单号或日期;用户没给的信息必须反问
        - 工具调用结果用中文简洁汇总给用户
        """;

    private final ChatModel chatModel;
    private final BookingTools bookingTools;
    private final ValidationTools validationTools;
    private final SessionMemoryService memory;

    @Override
    public IntentType supports() {
        return IntentType.BOOKING;
    }

    @Override
    public Flux<String> handle(String input, String sessionId) {
        log.info("Handling BOOKING intent for sessionId={}", sessionId);
        var history = memory.getRecent(sessionId, 5);
        var spec = ChatClient.create(chatModel).prompt()
            .system(SYSTEM)
            .tools(bookingTools, validationTools);
        if (!history.isEmpty()) {
            spec = spec.messages(history);
        }
        return spec.user(input).stream().content();
    }
}
