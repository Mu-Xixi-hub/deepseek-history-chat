# DeepSeek 多轮历史消息流式项目

本项目不使用向量数据库，只实现 H2 消息存储、最近 K 条历史查询、Spring AI 历史注入、DeepSeek SSE 流式回答和完整回答入库。

## 环境和启动

- JDK 17+、Maven 3.9+
- DeepSeek API Key

```powershell
$env:DEEPSEEK_API_KEY="你的DeepSeek API Key"
mvn spring-boot:run
```

项目使用 H2 内存数据库，不需要安装 MySQL。启动时自动创建表，应用停止后数据清空。启动后可以访问 `http://localhost:8080/` 使用简单前端页面测试。

H2 控制台地址：`http://localhost:8080/h2-console`

```text
JDBC URL: jdbc:h2:mem:deepseek_history_chat
User Name: sa
Password: 留空
```

## H2 数据表

- `chat_session`：对话会话。
- `chat_message`：USER、ASSISTANT 消息。
- 只有 `status=COMPLETED` 的消息会被加载为历史。

`max-messages: 10` 指 10 条消息，不是 10 轮；正常情况下相当于最近 5 轮。

## Postman 测试

### 1. 创建会话

`POST http://localhost:8080/api/chat/sessions`

```json
{"title":"Java 基础对话"}
```

记住返回的 `sessionId`。

### 2. 第一轮流式提问

`POST http://localhost:8080/api/chat/sessions/1/messages/stream`

Headers：

```text
Accept: text/event-stream
Content-Type: application/json
```

Body：

```json
{"message":"Java 有哪些基本数据类型？"}
```

Postman 会持续显示：

```text
event:content
data:{"type":"content","content":"Java","loadedHistoryMessages":null}

event:content
data:{"type":"content","content":" 有 8 种...","loadedHistoryMessages":null}

event:done
data:{"type":"done","content":"","loadedHistoryMessages":0}
```

`content` 是模型片段；`done` 表示流结束且完整 AI 回答已入库。

### 3. 第二轮追问

继续使用同一个 sessionId：

```json
{"message":"那它们各自占用多少内存？"}
```

这次最后的 `done` 事件中 `loadedHistoryMessages` 为 2，表示注入了上一轮 USER 和 ASSISTANT 消息。

### 4. 查看完整消息

`GET http://localhost:8080/api/chat/sessions/1/messages`

## 完整数据流

```text
前端提交 sessionId + question
→ 检查会话
→ 数据库倒序限制查询最近 K 条 COMPLETED 消息
→ 反转为时间正序并转换为 UserMessage / AssistantMessage
→ 保存当前 USER 消息
→ ChatClient.messages(history).user(question).stream()
→ 每个模型片段立即通过 SSE content 事件返回
→ 流正常完成后拼接并保存一条完整 ASSISTANT 消息
→ 发送 done 事件
```

当前问题是在历史查询之后保存的，因此不会被重复注入。流式调用失败时发送 `error` 事件，并写入一条 `FAILED` 记录，不把不完整内容当作成功回答。

等价的历史查询：

```sql
SELECT * FROM chat_message
WHERE session_id = ? AND status = 'COMPLETED'
ORDER BY id DESC
LIMIT 10;
```
