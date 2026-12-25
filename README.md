# batch-job-task

고객 문의(지원 티켓) CSV를 **Spring Batch**로 한 줄씩 읽고, 로컬 LLM(**Ollama**)으로 분류해서 DB에 저장하는 간단한 배치 앱이에요.

AI 앱을 만들면서 컨텍스트, 하니스, 에이전트, 오케스트레이션을 하나씩 붙여 나가는 프로젝트의 첫 단계예요.

## 무엇을 하나요

**입력** `src/main/resources/data/tickets.csv`

```
id,customer,message
1,김민수,주문한 지 5일 지났는데 아직 배송이 안 왔어요
2,Sarah,I was charged twice for my order
3,이지은,앱이 로그인할 때마다 꺼져요
```

**처리** 티켓마다 message를 LLM에 보내서 세 가지를 받아요.

- `category`: DELIVERY(배송), BILLING(결제), TECHNICAL(기술 문제), OTHER(기타)
- `sentiment`: POSITIVE(긍정), NEUTRAL(중립), NEGATIVE(부정)
- `summary`: 티켓과 같은 언어로 쓴 한 줄 요약

**출력** `ticket_result` 테이블

```
ticket_id | customer | category  | sentiment | summary
1         | 김민수    | DELIVERY  | NEGATIVE  | 5일째 배송 지연 문의
2         | Sarah    | BILLING   | NEGATIVE  | Double charge on order
3         | 이지은    | TECHNICAL | NEGATIVE  | 로그인 시 앱 종료
```

DB에는 검색하기 쉽게 영문 코드로 저장해요. 그래서 "오늘 결제 문의가 몇 건이었나" 같은 질문은 `SELECT COUNT(*) FROM ticket_result WHERE category = 'BILLING'` 한 줄로 답할 수 있어요.

## 설계

```
 tickets.csv
     │
     ▼
┌──────────────────────── ticketTriageJob ────────────────────────┐
│  classifyTicketsStep (chunk = 5)                                 │
│                                                                  │
│  FlatFileItemReader ─► TicketClassificationProcessor ─► JdbcBatchItemWriter
│      (Ticket)                │      (TicketResult)          (ticket_result)
│                              ▼                                   │
│                       TicketClassifier (port)                    │
│                        ├─ OllamaTicketClassifier  ← Spring AI ChatClient
│                        └─ KeywordTicketClassifier ← 규칙 기반, 테스트용
└──────────────────────────────────────────────────────────────────┘
     │
     ▼
 TicketSummaryListener: 끝나면 결과와 카테고리별 건수를 로그로 출력
```

- **Chunk 지향 처리:** 5건씩 읽고, 분류하고, 한 트랜잭션으로 씁니다. 중간에 실패하면 Spring Batch가 어디까지 했는지 job repository에 남겨요.
- **분류기는 인터페이스(port)로 분리:** 배치 스텝은 `TicketClassifier`만 알아요. 그래서 Ollama, 클라우드 모델, 규칙 기반 분류기를 설정 한 줄로 바꿀 수 있어요.
- **구조화된 출력:** `ChatClient...call().entity(Classification.class)`로 LLM이 JSON을 돌려주게 하고 바로 record로 매핑해요.
- **DB:** 지금은 인메모리 H2라서 실행할 때마다 깨끗하게 시작해요. 나중에 PostgreSQL로 바꿀 예정이에요.

## 기술 스택

- Java 21, Spring Boot 4.2, Spring Batch 6.1
- Spring AI 2.1 (Ollama starter)
- H2 (인메모리), Maven Wrapper

## 실행 방법

### 1. Ollama로 분류하기 (기본)

```bash
ollama pull llama3.2
ollama serve            # 이미 앱으로 떠 있으면 생략
./mvnw spring-boot:run
```

다른 모델을 쓰려면:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--spring.ai.ollama.chat.model=qwen2.5:7b
```

### 2. Ollama 없이 규칙 기반으로 돌려보기

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--app.classifier=keyword
```

### 3. 테스트

```bash
./mvnw test
```

테스트는 규칙 기반 분류기로 잡 전체를 돌리고, 8건이 모두 저장됐는지와 몇 건의 분류 결과를 확인해요. Ollama 없이도 통과해요.

### 4. GitHub Actions에서 돌리기

`.github/workflows/run-batch.yml`은 손으로 시작하는 워크플로예요. 러너에 Ollama 컨테이너를 띄우고 모델을 받은 뒤, 배치를 한 번 돌리고 끝나요.

- **시작:** Actions 탭 > Run ticket batch > Run workflow. 모델 이름을 바꿔서 돌릴 수 있어요(기본값 `llama3.2`).
- **CLI로 시작:** `gh workflow run run-batch.yml -f model=llama3.2`
- **결과:** 실행 화면의 요약에 분류 결과 표가 나오고, `ticket-batch-result` 아티팩트에 H2 DB 파일, `ticket_result.csv`, 실행 로그가 들어 있어요.
- 배치가 실패하면(잡 상태 FAILED) 프로세스가 0이 아닌 코드로 끝나서 워크플로도 실패로 표시돼요.

## 설정

`src/main/resources/application.yml`

| 키 | 기본값 | 설명 |
|---|---|---|
| `app.classifier` | `ollama` | `ollama` 또는 `keyword` |
| `app.input` | `classpath:data/tickets.csv` | 입력 CSV 위치 (`file:./my.csv`도 가능) |
| `app.chunk-size` | `5` | 한 트랜잭션에서 처리할 건수 |
| `spring.ai.ollama.chat.model` | `llama3.2` | 사용할 Ollama 모델 |

## 다음 단계 아이디어

- [ ] LLM 호출 실패 시 재시도와 건너뛰기(`faultTolerant().retry().skip()`)
- [ ] 결과를 PostgreSQL에 저장 (`podman compose`로 로컬 DB 띄우기)
- [ ] 분류 정확도 평가: 정답 라벨 CSV와 비교하는 평가 스텝
- [ ] 프롬프트와 카테고리 정의를 파일로 빼서 컨텍스트 관리
- [ ] 부정 + 결제 티켓에 답장 초안을 만드는 두 번째 스텝(에이전트)
