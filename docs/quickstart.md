# atom-tx 五分钟快速上手

atom-tx 是一个零外部依赖的轻量级 **Agent 状态事务库**。核心能力只有一项：**保护 Agent 执行期间的状态变更，失败时自动回滚。**

> 不依赖任何 AI 框架 —— 同时兼容 AgentScope、Spring AI、LangChain4j，以及纯 Java 项目。

---

## 第一步：引入依赖

### Maven

```xml
<dependency>
    <groupId>org.atomtx</groupId>
    <artifactId>atom-tx</artifactId>
    <version>0.1.0</version>
</dependency>
```

### Gradle

```groovy
implementation 'org.atomtx:atom-tx:0.1.0'
```

---

## 第二步：写一行代码

### 场景 A —— 在 AgentScope 中使用

```java
TxTemplate tx = new TxTemplate();

HarnessAgent agent = HarnessAgent.builder()
    .name("demo")
    .model("dashscope:qwen-max")
    .middleware((context, next) ->
        tx.execute("agent-tx", providers, () -> next.execute(context))
    )
    .build();
```

### 场景 B —— 在 Spring AI 中使用

```java
TxTemplate tx = new TxTemplate();

ChatClient client = ChatClient.builder(model)
    .defaultAdvisors((Advisor) (request, chain) ->
        tx.execute("chat-tx", providers, () -> chain.nextAroundCall(request))
    )
    .build();
```

### 场景 C —— 在 LangChain4j 中使用

```java
TxTemplate tx = new TxTemplate();

ChatLanguageModel txModel = new ChatLanguageModel() {
    public Response<AiMessage> generate(List<ChatMessage> messages) {
        return tx.execute("lc4j-tx", providers, () -> delegate.generate(messages));
    }
};
```

### 场景 D —— 纯 Java，不依赖任何 AI 框架

```java
TxTemplate tx = new TxTemplate();

String reply = tx.execute("plain-tx", providers, () -> agent.chat(input));
```

**以上所有场景 —— 都只是 1 个 TxTemplate 对象 + 1 行 lambda。不需要学习任何框架适配器的 API。**

---

## 第三步：配置需要保护的状态

providers 是一个 Map<String, MemoryProvider<?>>，每个 key 对应一段受事务保护的状态：

```java
InMemoryMapMemoryProvider userState = new InMemoryMapMemoryProvider();
InMemoryMapMemoryProvider sessionState = new InMemoryMapMemoryProvider();

Map<String, MemoryProvider<?>> providers = Map.of(
    "user",    userState,
    "session", sessionState
);
```

在事务执行期间，通过 ProxyFactory 代理的 Map/List 做出的所有修改，都会自动记录在 ChangeLog 中。提交时生效，失败时回滚。

---

## 验证它真的在工作

不依赖任何外部服务，也不需要 LLM API Key：

```java
TxTemplate tx = new TxTemplate();
InMemoryMapMemoryProvider provider = new InMemoryMapMemoryProvider();
Map<String, MemoryProvider<?>> providers = Map.of("state", provider);

// 成功时 —— 状态持久化
tx.execute("test", providers, () -> {
    Map<String, Object> state = ProxyFactory.wrap(provider.getState(), new DefaultChangeLog());
    state.put("key", "value");
    return null;
});
System.out.println(provider.getState().get("key")); // "value"

// 失败时 —— 状态自动回滚
try {
    tx.execute("test", providers, () -> {
        Map<String, Object> state = ProxyFactory.wrap(provider.getState(), new DefaultChangeLog());
        state.put("dirty", "should not persist");
        throw new RuntimeException("boom");
    });
} catch (Exception ignored) {}
System.out.println(provider.getState().containsKey("dirty")); // false
```

---

## 可选：Spring Boot Starter

如果项目使用 Spring Boot，可以额外引入注解模块省掉 lambda：

```xml
<dependency>
    <groupId>org.atomtx</groupId>
    <artifactId>atom-tx-spring-boot-starter</artifactId>
    <version>0.1.0</version>
</dependency>
```

```yaml
# application.yaml
atom:
  tx:
    enabled: true
```

```java
@Service
public class MyService {

    @TransactionalAgent(name = "chat-tx", providers = MyStateProvider.class)
    public String handle(String input) {
        return agent.chat(input);
    }
}
```

---

## 核心概念一览

| 概念 | 说明 |
|------|------|
| **TxTemplate** | 唯一面向用户的入口。提供 execute() 方法包裹事务 |
| **UnitOfWork** | 事务单元。egin | (commit | rollback) 的状态机 |
| **MemoryProvider** | 状态提供者 SPI。定义 snapshot / applyChanges / revertChanges |
| **ProxyFactory** | 代理 Map/List 对象，自动记录所有修改到 ChangeLog |
| **ChangeLog** | 变更记录。commit 时写入，rollback 时逆向回滚 |

---

## 架构决策

- **不依赖任何 AI 框架** —— 通过 lambda 方式集成，框架升级不影响 atom-tx
- **不依赖任何第三方库** —— 零外部依赖，JDK 17+ 即可运行
- **不提供 POJO 代理** —— 仅 Map/List 代理，省去 CGLIB 和 --add-opens 的麻烦
- **无 JSON Patch 序列化** —— 回滚直接在内存中操作 ChangeLog，不经过序列化