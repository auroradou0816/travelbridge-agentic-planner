# Eval Report

Generated at 2026-04-28T11:17:01.193454Z

## RAG Retrieval Eval

|Total|Hits|Recall@3|
|---:|---:|---:|
|10|10|100.00%|

|ID|Query|Keywords Hit|Expected Doc Hit|Expected Doc|
|---:|---|---|---|---|
|1|How long does refund take|Y|Y|refund-policy|
|2|经济舱退票可以退款吗|Y|Y|refund-policy|
|3|Springfly cancels my flight, can I get money back?|Y|Y|refund-policy|
|4|经济舱改签费多少|Y|Y|change-policy|
|5|Business class change fee|Y|Y|change-policy|
|6|Can I transfer my ticket to another passenger?|Y|Y|change-policy|
|7|改签必须提前多久完成|Y|Y|change-policy|
|8|随身行李可以带几件|Y|Y|baggage-policy|
|9|How many checked bags in business class?|Y|Y|baggage-policy|
|10|What should I do if my checked bag is lost?|Y|Y|baggage-policy|

## Tool Calling Eval

|Total|Hits|Tool Hit Rate|
|---:|---:|---:|
|10|10|100.00%|

|ID|Input|Expected Tool|Hit|
|---:|---|---|---|
|1|明天北京天气怎么样|getWeather|Y|
|2|weather in Tokyo right now|getWeather|Y|
|3|上海现在风大吗|getWeather|Y|
|4|CA981 延误了吗|checkDelay|Y|
|5|Check delay for MU5100|checkDelay|Y|
|6|推荐京都三天行程|recommendTrip|Y|
|7|Plan a 2 day trip to Tokyo|recommendTrip|Y|
|8|帮我安排大阪 4 天怎么玩|recommendTrip|Y|
|9|查一下订单 1000 John Smith|getBookingDetails|Y|
|10|find booking 1001 Emily Johnson|getBookingDetails|Y|

## Intent Classification Eval

|Total|Correct|Accuracy|
|---:|---:|---:|
|20|19|95.00%|

|Intent|Total|Correct|Accuracy|
|---|---:|---:|---:|
|CHAT|4|4|100.00%|
|POLICY|4|4|100.00%|
|TOOL|4|4|100.00%|
|BOOKING|4|4|100.00%|
|HYBRID|4|3|75.00%|

|Failed ID|Input|Expected|Actual|
|---:|---|---|---|
|20|推荐东京三天行程，再说一下行李限制|HYBRID|TOOL|

