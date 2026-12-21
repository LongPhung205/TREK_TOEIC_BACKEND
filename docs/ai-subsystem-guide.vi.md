# Tài liệu phân hệ AI TREK TOEIC

Tài liệu này mô tả cấu trúc, luồng chạy và các công thức của phân hệ AI/RAG theo code backend hiện tại. Các đường dẫn mã nguồn tính từ `Backend/`.

## 1. Phạm vi và khái niệm

Phân hệ AI chính là chatbot RAG hỗ trợ học TOEIC. RAG kết hợp tìm đoạn tài liệu liên quan (Retrieval) với LLM sinh câu trả lời (Generation). Chatbot có thể trả lời từ tài liệu đã nạp, dùng lại nguồn của lượt trước khi người học hỏi tiếp, hoặc chọn general chat khi câu hỏi không cần nguồn TOEIC.

Trong code có ba khái niệm riêng:

- **Intent retrieval**: Muse phân loại câu hỏi phục vụ quyết định tìm tài liệu hay trò chuyện chung.
- **Request route**: router quyết định lấy nguồn mới, dùng nguồn cũ, yêu cầu làm rõ, hay xử lý câu trả lời làm rõ.
- **Conversation intent / response mode**: luật trong backend phân loại tác vụ cụ thể để chọn dạng trả lời như tra đáp án, giải thích, dịch, phân loại dạng câu, so sánh.

Không nên đồng nhất ba khái niệm này. `ConversationRequestRouter` chọn route và intent trả lời; `QueryRewriter` chọn intent retrieval cho lượt cần truy xuất.

## 2. Cấu trúc thư mục

```text
src/main/java/com/phungvanlong/trektoeic/ai/
├── api/                 REST endpoints cho chatbot và quản lý tài liệu
│   └── dto/             DTO request/response
├── service/             Interface dịch vụ
│   └── impl/            ConversationServiceImpl, RagServiceImpl
├── orchestration/       Điều phối route hội thoại và bước trả lời
├── retrieval/           Query rewrite/classify, lọc metadata, tìm kiếm, fusion
├── reranking/           Cohere rerank kết quả tìm kiếm
├── context/             Chọn context và xây citation
├── memory/              Lịch sử hội thoại, request còn thiếu, trạng thái ngữ cảnh
├── ingestion/           Đọc PDF/DOCX/MD/TXT, chia đoạn, lập chỉ mục
├── embedding/           Cohere embeddings
├── infrastructure/
│   └── vectorstore/     VectorStore và adapter PostgreSQL/pgvector
├── generation/          Muse AI Services, prompt, JSON Schema, response mode
├── entity/              Conversation, ConversationMessage
├── repository/          Truy cập conversation/message
├── config/              Muse, RAG và retrieval configuration
└── exception/           Lỗi provider, RAG, phản hồi LLM không hợp lệ
```

Các điểm vào quan trọng:

| Vai trò | File |
|---|---|
| REST API | [`ai/api/RagController.java`](../src/main/java/com/phungvanlong/trektoeic/ai/api/RagController.java) |
| Dịch vụ hội thoại | [`ai/service/impl/ConversationServiceImpl.java`](../src/main/java/com/phungvanlong/trektoeic/ai/service/impl/ConversationServiceImpl.java) |
| Điều phối chatbot | [`ai/orchestration/ConversationAssistant.java`](../src/main/java/com/phungvanlong/trektoeic/ai/orchestration/ConversationAssistant.java) |
| Chọn route | [`ai/orchestration/ConversationRequestRouter.java`](../src/main/java/com/phungvanlong/trektoeic/ai/orchestration/ConversationRequestRouter.java) |
| Truy xuất | [`ai/retrieval/RetrievalService.java`](../src/main/java/com/phungvanlong/trektoeic/ai/retrieval/RetrievalService.java) |
| Nạp tài liệu | [`ai/ingestion/DocumentIndexer.java`](../src/main/java/com/phungvanlong/trektoeic/ai/ingestion/DocumentIndexer.java) |
| Sinh câu trả lời | [`ai/generation/AnswerGenerator.java`](../src/main/java/com/phungvanlong/trektoeic/ai/generation/AnswerGenerator.java) |

## 3. Luồng nạp tài liệu

```mermaid
flowchart LR
  A[Admin upload] --> B[RagController]
  B --> C[DocumentIndexer]
  C --> D{Định dạng tệp}
  D -->|DOCX TOEIC| E[ToeicWordChunker]
  D -->|PDF, MD, TXT| F[DocumentParser]
  E --> G[DocumentChunker]
  F --> G
  G --> H[CohereEmbeddings]
  H --> I[PgVectorStore]
  I --> J[(rag_document)]
  I --> K[(rag_chunk + vector)]
```

1. `RagController` chỉ cho ADMIN upload, xem danh sách, sửa metadata và xóa tài liệu. Upload nhận tệp không rỗng tối đa 10 MiB.
2. `DocumentIndexer` tính SHA-256. Nếu nội dung đã tồn tại và embedding model/dimension đang dùng khớp, bỏ qua nạp trùng.
3. PDF được tách theo trang; TXT/Markdown đọc UTF-8. DOCX TOEIC có parser riêng: nhận diện style Heading2/Heading3, nhóm Part/nhóm câu hỏi và nhận diện các block câu hỏi. Đây là bước gom ngữ nghĩa trước khi chia chunk cuối.
4. Tài liệu thường được chia theo câu với tối đa 1.800 ký tự và overlap tối đa 180 ký tự. Với DOCX TOEIC, `ToeicWordChunker` gom nhóm trước; nội dung sau đó vẫn được chạy qua `DocumentChunker`.
5. Cohere tạo embedding cho từng chunk, sau đó `PgVectorStore` ghi tài liệu, metadata và vector vào PostgreSQL/pgvector.

Giới hạn liên quan: `DocumentParser.MAX_BYTES = 10 MiB`, tổng văn bản đọc tối đa 250.000 ký tự; PDF tối đa 200 trang. DOCX TOEIC có giới hạn riêng 12.000 ký tự cho nhóm nội bộ trước lần chia chunk 1.800 ký tự.

## 4. Luồng câu hỏi chatbot

```mermaid
flowchart TD
  A[POST /api/v1/rag/query] --> B[Kiểm tra role và owner]
  B --> C[Load 6 lượt gần nhất]
  C --> D[ConversationRequestRouter]
  D -->|Follow-up/comparison| E[Dùng lại nguồn đã lưu]
  D -->|Clarify| F[Hỏi lại, chưa retrieval]
  D -->|New/contextualized/resolved| G[RetrievalService]
  G --> H[QueryRewriter: intent + query]
  H --> I{General OTHER và không có mã đề?}
  I -->|Có| J[General chat]
  I -->|Không| K[Vector hoặc Hybrid search]
  K --> L[ContextBuilder]
  E --> L
  L --> M[AnswerGenerator + Strict JSON Schema]
  M --> N[Kiểm tra claims/evidence/citations]
  N --> O[Lưu message và context]
  O --> P[Trả answer, citations, conversationId]
```

### API và quyền

- `POST /api/v1/rag/query`: role STUDENT, TEACHER hoặc ADMIN; USER thông thường không nằm trong danh sách role được phép.
- `DELETE /api/v1/rag/conversations/{id}`: chủ sở hữu hội thoại mới được xóa.
- `/api/v1/admin/rag/documents...`: ADMIN quản lý kho tài liệu.
- Các bean RAG được bật khi `rag.enabled=true`; giá trị gốc trong `application.properties` mặc định tắt, profile dev bật theo `RAG_ENABLED`.

### Ba tầng phân loại

**A. Query intent từ Muse** (`QueryRewriter` + `QueryClassifier`):

- `TOEIC_EXPLANATION`: câu hỏi TOEIC/tài liệu.
- `COMPLEX_QUESTION`: yêu cầu TOEIC nhiều phần.
- `OTHER`: trò chuyện chung, kiến thức ngoài tài liệu TOEIC.

Muse còn trả `categoryHint` và `retrievalQuery`. Query rewrite phải bảo toàn mã đề, câu tiếng Anh/trích dẫn và option A-D được bảo vệ. Nếu rewrite/classification lỗi, code dùng câu gốc và bật fallback; fallback không bị nhầm thành general chat để bỏ qua RAG.

`categoryHint` hiện được ghi vào metrics; bộ lọc truy vấn thực tế đến từ `filters` của request, không tự áp `categoryHint`.

**B. Request route** (`ConversationRequestRouter.Type`):

- `NEW_REQUEST`: câu hỏi mới; gọi intent-aware retrieval.
- `CONTEXT_FOLLOW_UP`: dùng source chunks của ngữ cảnh đang hoạt động, không vector search lại.
- `CONTEXT_COMPARISON`: ghép source chunks cho các câu đã hỏi để so sánh.
- `CONTEXTUALIZED_REQUEST`: ghép exam/year/test/part đã biết vào câu hỏi rồi retrieval lại.
- `CLARIFY_TEST` / `CLARIFY_CONTEXT`: thiếu mã đề hoặc không xác định được ngữ cảnh; hỏi thêm, chưa retrieval.
- `RESOLVED_CLARIFICATION`: người học đã cung cấp thông tin còn thiếu; retrieval lại bằng câu đã hoàn chỉnh.

**C. Conversation intent** quyết định kiểu trả lời: `ANSWER_LOOKUP`, `ANSWER_EXPLANATION`, `OPTION_EXPLANATION`, `OPTION_TRANSLATION`, `QUESTION_CLASSIFICATION`, `QUESTION_COMPARISON`, `QUESTION_TRANSLATION`, `QUESTION_SUMMARY`, `GRAMMAR_EXPLANATION`, `VOCABULARY_EXPLANATION`, v.v. Phần lớn được xác định bằng regex sau chuẩn hóa bỏ dấu; một số cách hỏi option được phân tích bởi `OptionReferenceResolver`.

## 5. Memory hội thoại

Memory là **bộ nhớ theo conversation**, không phải hồ sơ trí nhớ vĩnh viễn của người dùng.

- Mỗi lần load lấy tối đa 6 message gần nhất từ DB; mỗi turn gồm câu hỏi, đáp án, source context, pending request và position.
- Lịch sử hội thoại được lưu cùng owner account; conversation hết hạn sau 30 ngày kể từ lần lưu turn gần nhất. Job chạy hàng ngày để xóa conversation hết hạn và messages tương ứng.
- Active context (câu hỏi/source cụ thể đang được theo dõi) hết hạn sau 30 phút.
- Context state lưu exam, series, year, test, part, tối đa 20 số câu gần nhất, active question, option và source chunk IDs/hash.
- Với câu hỏi follow-up, `ConversationAssistant` xác thực lại source IDs, số câu tham chiếu và content hash trước khi dùng source cũ. Nếu context không còn hợp lệ, chatbot hỏi lại thay vì dùng nhầm nguồn.
- Lịch sử gửi cho Muse được cắt mỗi question/answer tối đa 650 ký tự và tổng JSON tối đa 4.000 ký tự. Các câu cần bằng chứng TOEIC cụ thể không gửi history tự do cho LLM; routing/context có cấu trúc vẫn dùng được.
- Khi lưu turn, source context chỉ được lưu để tái sử dụng nếu grounded generation thành công và không phải general chat.
- Nếu conversation bị cập nhật đồng thời, version không khớp thì trả HTTP 409 để client tải/trả lời lại.

## 6. Khi nào Vector Search, khi nào Hybrid Search?

Quyết định có tìm tài liệu hay không xảy ra trước: route follow-up có thể dùng nguồn cũ; clarify thì chưa tìm; câu general `OTHER` không có mã đề sẽ bỏ qua RAG. Nếu đã gọi `RetrievalService`, cờ `rag.retrieval.advanced-enabled` chọn chiến lược:

| Cấu hình | Nhánh chạy | Kết quả |
|---|---|---|
| `false` | Vector search bằng embedding câu hỏi đã rewrite | Tối đa 5 hit; nếu rewrite không có kết quả thì thử câu hỏi gốc |
| `true` | Vector + keyword + identifier search | Fusion bằng RRF, tối đa 20 candidate, Cohere rerank, lấy tối đa 5 hit |

Advanced retrieval hiện bật mặc định trong profile dev; profile prod mặc định tắt nếu không override `RAG_ADVANCED_RETRIEVAL_ENABLED`.

### Vector similarity

Embedding dùng Cohere, dimension 1.024. Với vector truy vấn `q` và vector chunk `x`, cosine similarity về mặt toán học là:

```text
cosine_similarity(q, x) = (q · x) / (||q|| × ||x||)
cosine_distance(q, x)   = 1 - cosine_similarity(q, x)
```

Pgvector toán tử `<=>` trả cosine distance `d`; do đó similarity tương ứng là `1 - d`. Code lọc:

```text
d <= 1 - minSimilarity
cosine_similarity >= minSimilarity
```

Ví dụ `minSimilarity = 0.45` thì chỉ nhận hit có `d <= 0.55`, tương đương similarity ít nhất `0.45`. Đây là ngưỡng lọc trước khi xếp hạng, không phải điểm reranker. Query vectors được tạo với `input_type=search_query`; document vectors với `input_type=search_document`. Tài liệu có embedding model/dimension khác hiện tại bị loại khỏi tìm vector/keyword nếu metadata đã được ghi.

### Hybrid fusion (Reciprocal Rank Fusion)

Mỗi nhánh đóng góp điểm theo vị trí rank, sau đó cộng lại theo ID chunk:

\[
RRF(chunk) = \sum_{b \in branches,\ chunk \in b} \frac{1}{60 + rank_b(chunk)}
\]

`rank_b` bắt đầu từ 1. Implementation dùng chỉ số `i` bắt đầu từ 0 nên tính `1 / (61 + i)`: hạng 1 được `1/61`, hạng 2 `1/62`. Ví dụ chunk đứng hạng 1 ở vector và hạng 2 ở keyword có điểm `1/61 + 1/62 ≈ 0.03252`. Chunk xuất hiện tốt ở nhiều nhánh sẽ được cộng điểm. Mã hiện có tối đa ba nhánh: vector, full-text keyword theo câu hỏi gốc, và full-text keyword theo chuỗi mã định danh được trích xuất (nếu khác câu hỏi gốc).

Sau fusion, giữ tối đa 20 candidate. Cohere reranker chấm từng cặp câu hỏi–chunk, sắp xếp điểm giảm dần và trả tối đa 5 hit thỏa ngưỡng `min-rerank-score`. Đây là điểm rerank, không cộng trực tiếp vào điểm RRF. Nếu gọi reranker lỗi, code fallback về tối đa 8 candidate theo thứ tự fusion. Keyword branch dùng PostgreSQL `websearch_to_tsquery('simple', ...)` và sắp theo `ts_rank_cd`; đây là hàm xếp hạng của PostgreSQL, không phải công thức RRF.

Vector-only không dùng RRF hay reranker trong luồng hiện tại: lấy tối đa 5 hit theo cosine distance. Nếu vector tìm bằng query đã rewrite không có kết quả và query khác câu gốc, thử embedding và tìm lại bằng câu gốc.

## 7. Context gửi LLM và output

- Context thông thường: chunk tốt nhất.
- Context cho multi-question/comparison: tối đa 8 chunks, tổng tối đa 8.000 ký tự, loại chunk trùng ID.
- Muse được gọi qua LangChain4j `MuseAiService`, model tương thích OpenAI chat.
- `MuseConfig` bật `RESPONSE_FORMAT_JSON_SCHEMA` và `strictJsonSchema(true)`.
- `StructuredOutputSchema` tạo contract riêng: `query_rewrite`, `general_chat`, `grounded_answer`. Schema yêu cầu đủ keys và `additionalProperties=false`; trường optional biểu diễn nullable.
- DTO Java typed như `MuseGroundedResponse`, `MuseGeneralChatResponse`, `MuseQueryRewriteResponse` nhận output.
- Backend kiểm tra output có đủ nội dung theo intent/response mode không; citations phải trỏ chunk đã truy xuất và quote phải xuất hiện chính xác trong source. Claim/evidence sai bị loại hoặc câu trả lời grounded bị từ chối/fallback.
- `completeText()` là đường gọi trả String dùng cho tác vụ phụ như phân loại category metadata; tác vụ này dựa prompt và whitelist sau đó, không có structured JSON schema như grounded/query rewrite.

## 8. Công thức chia chunk

### 8.1 Tham số và kích thước

Chunker chung nằm ở [`DocumentChunker.java`](../src/main/java/com/phungvanlong/trektoeic/ai/ingestion/DocumentChunker.java), dùng cho PDF/MD/TXT và làm bước cuối cho DOCX:

```text
MAX_CHARS          = 1,800 ký tự/chunk
OVERLAP_CHARS      = 180 ký tự mục tiêu giữa hai chunk kề nhau
MAX_FRAGMENT_CHARS = MAX_CHARS - OVERLAP_CHARS - 1 = 1,619 ký tự
```

`MAX_FRAGMENT_CHARS` dành sẵn chỗ cho phần overlap và một dấu cách phân tách. Giới hạn là số ký tự Java (`String.length()`, UTF-16 code unit), không phải số token của LLM. Kích thước token thực tế thay đổi theo ngôn ngữ và nội dung.

### 8.2 Thuật toán chunker chung

1. Parser tạo các `Passage`; chunker xử lý độc lập từng passage và giữ lại page number. Nội dung của hai passage/trang không được nối qua nhau.
2. Tách passage thành câu bằng `BreakIterator.getSentenceInstance(Locale.ROOT)`, bỏ khoảng trắng đầu/cuối và bỏ câu rỗng.
3. Câu không dài quá 1.619 ký tự được giữ nguyên làm fragment.
4. Câu dài hơn được cắt thành các fragment tối đa 1.619 ký tự. Nếu điểm cắt rơi giữa từ, lùi về whitespace gần nhất; tránh cắt đôi surrogate pair Unicode.
5. Ghép fragment vào chunk hiện tại bằng một dấu cách. Nếu thêm fragment vượt 1.800 ký tự, chốt chunk hiện tại trước.
6. Tạo overlap bằng suffix ở cuối chunk vừa chốt, mục tiêu tối đa 180 ký tự và căn về ranh giới từ. Bắt đầu chunk mới bằng overlap + dấu cách + fragment tiếp theo nếu tổng vẫn không vượt 1.800; nếu không vừa thì fragment được bắt đầu chunk mới mà không chèn overlap.
7. Chốt chunk cuối nếu còn nội dung.

Điều kiện ghép cốt lõi:

```text
current.length + separator(0 hoặc 1) + fragment.length <= 1,800
next.length = overlap.length + 1 + nextFragment.length <= 1,800
```

Overlap “tối đa khoảng 180” chứ không đảm bảo đúng 180: căn lề từ có thể làm ngắn hơn; trường hợp fragment kế tiếp không vừa thì overlap bị bỏ. Vì vậy số ký tự tài liệu sau chunking lớn hơn văn bản nguồn do lặp overlap, nhưng số ký tự nguồn không bị mất do cắt theo ranh giới từ khi có thể.

### 8.3 Ví dụ chia

Giả sử passage có các câu lần lượt dài 900, 800 và 500 ký tự (chỉ minh họa, không tính dấu câu):

```text
Chunk 1: câu 1 (900) + khoảng trắng + câu 2 (800) = 1,701 ký tự
Chunk 2: suffix tối đa 180 ký tự của chunk 1 + câu 3 (500) ≈ 681 ký tự
```

Nếu câu thứ hai khiến tổng vượt 1.800, chunker chốt chunk trước khi thêm câu đó; chunk sau bắt đầu bằng suffix overlap của chunk đã chốt rồi mới thêm fragment/câu mới, nếu giới hạn cho phép.

### 8.4 Xử lý DOCX bài TOEIC

[`ToeicWordChunker.java`](../src/main/java/com/phungvanlong/trektoeic/ai/ingestion/ToeicWordChunker.java) chạy trước chunker chung cho DOCX theo cấu trúc bài:

- `Heading2` mở Part mới, `Heading3` mở nhóm/ngữ cảnh mới; marker `--- CHUNK_END ---` buộc kết thúc nhóm hiện tại.
- Dòng khớp `Câu <số>:` bắt đầu câu hỏi. Các dòng tiếp theo được giữ cùng khối câu hỏi (gồm lựa chọn/giải thích trong tài liệu) cho tới câu hỏi kế tiếp hoặc metadata.
- Nội dung chung của nhóm được gắn cùng Part/Heading vào passage câu hỏi, giúp câu trả lời giữ được ngữ cảnh đoạn văn.
- `[METADATA]` được tạo thành passage riêng. Marker `[PASSAGE_CONTEXT_COMPLETE]` được thêm khi có nhóm ngữ cảnh và khối câu hỏi phù hợp, tổng ngữ cảnh không quá 7.000 ký tự.
- DOCX bị từ chối nếu một khối context + question vượt 12.000 ký tự (`MAX_CHUNK`); parser cũng giới hạn dữ liệu giải nén/XML để tránh DOCX bất thường.
- Các passage TOEIC sau đó vẫn đi qua `DocumentChunker` với giới hạn 1.800 ký tự và overlap nói trên. Do vậy heading/câu hỏi là ranh giới cấu trúc ban đầu, còn giới hạn cuối cùng vẫn là chunker chung.

### 8.5 Công thức liên quan tới chunk và context

```text
overlap_ratio xấp xỉ = 180 / 1,800 = 10%
số chunk thực tế = phụ thuộc ranh giới câu, độ dài passage, fragment và overlap
context gửi LLM thông thường = 1 chunk tốt nhất
context multi-question/comparison <= 8 chunks và tổng <= 8,000 ký tự
```

Không thể tính chính xác tổng chunk chỉ từ tổng ký tự tài liệu vì chunker ưu tiên ranh giới câu/từ, xử lý passage riêng và lặp overlap. Không nên diễn giải 1.800 ký tự thành 1.800 token.

## 9. Công thức điểm TOEIC liên quan

`ToeicScoreCalculator` nằm ngoài `ai/`, trong `exam/service/`. Mỗi section có tối đa 100 câu; đầu vào được chặn trong `[0, 100]`. Điểm chuẩn được tra bảng `ToeicScoreTable` theo section và số câu đúng. Chỉ khi thiếu dòng bảng mới dùng công thức fallback:

```text
correctCount' = min(100, max(0, correctCount))
fallbackScore(section, correctCount') =
    5                                  nếu correctCount' = 0
    495                                nếu correctCount' >= 100
    round(5 + 4.9 × correctCount')    trường hợp còn lại
totalScore = listeningScore + readingScore
```

Ví dụ fallback với 50 câu đúng: `round(5 + 4.9 × 50) = 250`. Tuy nhiên kết quả chính thức có thể khác vì bảng TOEIC là dữ liệu quy đổi không tuyến tính; fallback chỉ dùng khi không có dòng tương ứng trong DB. Không áp dụng phép tuyến tính này thay thế bảng điểm.

## 10. Bảng file theo mục đích

| Thay đổi | Đọc trước |
|---|---|
| API/quyền chatbot | `ai/api/RagController.java`, `security/config/SecurityConfig.java` |
| Hành vi hỏi tiếp | `ai/orchestration/ConversationRequestRouter.java`, `ai/orchestration/ConversationAssistant.java` |
| Số turn, expiry, persistence | `ai/memory/ConversationMemoryService.java`, `ai/memory/ConversationContextStateTracker.java` |
| Vector/hybrid | `ai/retrieval/RetrievalService.java`, `ai/retrieval/HybridRetriever.java`, `ai/reranking/RerankingService.java`, `ai/infrastructure/vectorstore/PgVectorStore.java` |
| Embedding/model dimension | `ai/embedding/CohereEmbeddings.java`, migration V29 |
| Nạp/chunk tài liệu | `ai/ingestion/DocumentIndexer.java`, `DocumentParser.java`, `DocumentChunker.java`, `ToeicWordChunker.java` |
| Kiểu output/prompt | `ai/generation/StructuredOutputSchema.java`, `PromptManager.java`, `AnswerGenerator.java`, `MuseConfig.java` |
| Schema DB RAG/memory | Flyway V26–V34 |

## 11. Cấu hình liên quan

| Property/env | Ý nghĩa | Mặc định ở code/config |
|---|---|---|
| `RAG_ENABLED` / `rag.enabled` | Bật các bean RAG | `false` ở base; dev profile có thể bật |
| `RAG_MIN_SIMILARITY` / `rag.retrieval.min-similarity` | Ngưỡng similarity tối thiểu | `0.45` |
| `RAG_ADVANCED_RETRIEVAL_ENABLED` / `rag.retrieval.advanced-enabled` | Chọn hybrid hay vector-only | dev `true`, prod `false` |
| `COHERE_EMBEDDING_MODEL` | Model embedding tài liệu/query | `embed-v4.0` |
| `COHERE_RERANK_MODEL` | Model reranker | `rerank-v5.0-fast` |
| `MUSE_API_MODEL`, `MUSE_API_TIMEOUT_SECONDS` | Model và timeout dùng chung cho trả lời, QueryRewriter, clarification, ingestion | `muse-spark-1.3`, `90` giây |

Đổi Cohere embedding model/dimension cần re-embed corpus tương ứng; chỉ đổi tên model không chuyển đổi vectors cũ.

## 12. Lưu ý vận hành/đánh giá

- RAG cần PostgreSQL với pgvector và migration V26–V34 phù hợp.
- API chatbot cần xác thực; upload/quản lý tài liệu chỉ dành cho ADMIN.
- Hybrid tạo thêm nhánh truy vấn và gọi reranker nên có latency/cost lớn hơn vector-only.
- `minSimilarity`, `min-rerank-score` và hybrid nên được hiệu chỉnh trên tập query có nhãn. `docs/rag-core.md` và `docs/rag-evaluation-template.csv` là tài liệu vận hành/đánh giá bổ sung.
- Structured output ép định dạng; nó không tự đảm bảo LLM nói đúng. Grounding validation phía backend vẫn là bước bắt buộc.
