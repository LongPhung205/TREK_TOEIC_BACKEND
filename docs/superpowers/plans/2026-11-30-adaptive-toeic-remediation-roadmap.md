# Lộ trình TOEIC thích ứng Implementation Plan

> **For agentic workers:** Implement natively in this session; do not delegate subtasks. Follow the approved spec and complete each task in order.

**Goal:** Tạo chẩn đoán lỗi dựa trên đáp án thật và lộ trình ôn tập theo dạng câu, có checkpoint 70% mỗi buổi và full test mỗi ngày thứ bảy.

**Architecture:** Backend là nguồn dữ liệu chuẩn cho thống kê, lựa chọn câu, tiến độ và quyền sở hữu kế hoạch. Thêm API chẩn đoán/kế hoạch/lượt luyện; lưu plan cùng các ngày học; dùng bộ câu đã xuất bản. Frontend kết quả thi hiển thị số liệu và khởi tạo plan; màn hình plan dẫn học viên qua từng buổi và full test.

**Tech Stack:** Spring Boot, Spring Data JPA, Flyway, PostgreSQL; Angular standalone components, TypeScript, RxJS.

**Spec:** `Backend/docs/superpowers/specs/2026-11-30-adaptive-toeic-remediation-roadmap-design.md`

## Delivery Phases and Git Flow

Deliver each phase on a short-lived feature branch created from the latest `origin/develop`; open one PR targeting `develop` per phase; wait for CI and at least one review approval; squash-merge before creating the next phase branch. Do not stack a phase on an unmerged feature branch.

| Phase | Repository | Branch | Tasks | Merge gate |
|---|---|---|---|---|
| 1. Diagnostic and plan foundation | Backend | `feature/remediation-phase-1-diagnostics` | Tasks 1–2 | Backend CI green, approved PR, squash-merge to `develop` |
| 2. Adaptive practice and progression | Backend | `feature/remediation-phase-2-adaptive-practice` | Tasks 3–4 | Backend CI green, approved PR, squash-merge to updated `develop` |
| 3. Result and learning UI | Frontend | `feature/remediation-phase-3-learning-ui` | Tasks 5–6 | Frontend CI green, approved PR, squash-merge to `develop` |
| Acceptance | Both | No new branch | Task 7 | Verify merged Backend + Frontend flow in local dev stack |

Before phase 1, preserve unrelated dirty worktree changes and stage only this feature. Before each later phase, fetch `develop` again and create its branch from the newly merged `origin/develop`.

## Global Constraints

- Số liệu chẩn đoán phải bắt nguồn từ attempt đã hoàn tất và câu trả lời đã lưu.
- Tỉ lệ sai Part/dạng là `wrong / answered`; câu bỏ trống được báo riêng.
- Bài checkpoint mỗi buổi có tối đa 10 câu cùng dạng; đạt `>= 70%` thì đánh dấu dạng đạt.
- Ngày thứ bảy là full test lấy từ test đã xuất bản.
- Chỉ học viên sở hữu attempt được tạo baseline và chỉ chủ kế hoạch được xem/cập nhật plan.
- Câu hỏi/đáp án lấy từ thư viện; AI không sinh câu hoặc quyết định số liệu.
- Thiếu metadata thì gán nhóm “Chưa phân loại” theo Part.

## Review Focus

- Attempt đang làm hoặc của tài khoản khác bị chặn khi đọc diagnostics/tạo baseline — xác minh owner và trạng thái completed.
- Câu bỏ trống không bị tính là lỗi và không làm lệch mẫu số — xác minh đủ/thiếu đáp án ở từng Part.
- Metadata trống hoặc nhiều giá trị không tạo nhóm trùng/không có thật — xác minh null `questionType`/`topicTag` và chuẩn hóa khóa dạng.
- Practice question ở nhiều test vẫn resume/submit/review đúng câu và thứ tự — xác minh attempt remediation qua toàn bộ vòng đời.
- Bộ câu hoặc đề full test không đủ phải báo số câu/đề thực có, không tráo dạng — xác minh khi nguồn thư viện cạn.

---

### Task 1: API chẩn đoán theo attempt

**Files:**
- Create: `Backend/src/main/java/com/phungvanlong/trektoeic/exam/dto/response/AttemptDiagnosticResponse.java`
- Create: `Backend/src/main/java/com/phungvanlong/trektoeic/exam/dto/response/DiagnosticGroupDto.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/exam/controller/StudentExamController.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/exam/service/StudentExamService.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/exam/service/impl/StudentExamServiceImpl.java`
- Use: `Backend/src/main/java/com/phungvanlong/trektoeic/exam/repository/ExamAnswerRepository.java`

**Interfaces:**
- Produces: `AttemptDiagnosticResponse getAttemptDiagnostic(Long attemptId)` on `StudentExamService`.
- Endpoint: `GET /exam/attempts/{attemptId}/diagnostic` (all existing route prefixes remain supported).
- Response has `attemptId`, `partStats`, `wrongGroups`; each wrong group has `partNumber`, `questionType`, `topicTag`, `label`, `answeredCount`, `wrongCount`, and `wrongRate` as 0–100 percentage points. `partStats` carries Part-level unanswered counts.

- [x] Implement `getAttemptDiagnostic` from the persisted attempt answers after `getAttemptAndVerifyOwnership`; reject non-completed attempts.
- [x] Aggregate each Part and group answered questions by `partNumber + normalized questionType + normalized topicTag`; use “Chưa phân loại” when both labels are blank; return only groups with at least one wrong answer.
- [x] Keep omitted answers in `unattemptedCount`, exclude them from `answeredCount`/wrong-rate denominator, and order groups by wrong rate descending, then wrong count descending, then Part.
- [x] Add the authenticated GET endpoint and return the project `ApiResponse` wrapper.
- [ ] Manually verify a complete result, an attempt with omitted answers, an in-progress attempt, and another user's attempt against persisted answers.

### Task 2: Plan persistence and owner-scoped API

**Files:**
- Create: `Backend/src/main/resources/db/migration/V32__create_toeic_remediation_plans.sql`
- Create: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/entity/RemediationPlan.java`
- Create: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/entity/RemediationPlanDay.java`
- Create: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/repository/RemediationPlanRepository.java`
- Create: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/repository/RemediationPlanDayRepository.java`
- Create: request/response DTOs under `Backend/src/main/java/com/phungvanlong/trektoeic/learning/dto/`
- Create: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/service/RemediationPlanService.java`
- Create: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/service/impl/RemediationPlanServiceImpl.java`
- Create: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/controller/RemediationPlanController.java`

**Interfaces:**
- `POST /exam/learning-plans` body `{ "baselineAttemptId": number, "targetDays": number }`; response is the saved plan with scheduled days/focuses.
- `GET /exam/learning-plans/{planId}` returns owner-scoped plan detail and day progress.
- Plan row stores owner, completed baseline attempt, target day count, status and audit timestamps.
- Day row stores unique `(plan_id, day_number)`, `dayType` (`STUDY`/`FULL_TEST`), focus Part/type/topic/label, practice attempt link, full-test attempt link and progress status.

- [x] Add V32 constraints and foreign keys to accounts, baseline attempt, plan and linked attempts; unique plan/day; indexes for owner/status and plan/day.
- [x] Map plan entities using existing JPA/audit conventions; store enum values as strings.
- [x] Implement create/get service methods. Validate target days is `1..90`, baseline belongs to current user and is completed, and deny reads/updates for another owner.
- [x] Create initial day rows: days 1–6 `STUDY`; every seventh day `FULL_TEST`; use diagnostic groups ordered by wrong rate then wrong count as the study focus sequence.
- [x] Add controller routes beneath `/exam/learning-plans`; unmatched routes already require authentication in `SecurityConfig`.
- [ ] Manually verify migration V32, invalid duration/baseline handling, and cross-account access denial.

### Task 3: Select practice questions from the published library

**Files:**
- Create: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/dto/response/PlanSessionStartResponse.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/question/repository/TestQuestionRepository.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/exam/enums/AttemptMode.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/exam/service/StudentExamService.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/exam/service/impl/StudentExamServiceImpl.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/service/RemediationPlanService.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/service/impl/RemediationPlanServiceImpl.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/controller/RemediationPlanController.java`

**Interfaces:**
- `POST /exam/learning-plans/{planId}/days/{dayNumber}/start` starts the day's practice attempt or full-test attempt and returns `{ "planId": number, "dayNumber": number, "attempt": AttemptStartResponse }`.
- Extend `StudentExamService` with `AttemptStartResponse startRemediationPractice(Long planId, Long dayId, List<Long> questionIds)`; validate current owner and that each selected question matches the day's Part/type/topic and belongs to a published test.
- Add `PRACTICE_REMEDIATION` to `AttemptMode`; retain the baseline test FK for compatibility and store actual selected IDs in `practice_question_ids`.

- [x] Add repository query selecting eligible questions joined to a published test, filtered by Part/type/topic, ordered by question ID for deterministic fallback.
- [x] For study days choose up to 10 matching questions, excluding baseline and recent plan IDs when enough eligible questions remain; return the actual available count if fewer than 10 exist.
- [x] For day 7 select an unseen published `FULL_TEST`; if none remains, choose the least recently used published full test. If none is published, return a clear domain error without linking a fake attempt.
- [x] Start a remediation attempt with day question IDs and baseline test FK; link its attempt ID to the day only after successful creation.
- [x] Update resume, submit and review handling for `PRACTICE_REMEDIATION` so IDs resolve directly from selected library questions and preserve stored order, even across tests. Keep existing `PRACTICE_WRONG` and `PRACTICE_PART` behavior unchanged.
- [ ] Manually walk one mixed-source practice attempt through start, resume, autosave, submit, result and review; confirm every response has the selected questions in order.

### Task 4: Adaptive progression and full-test refresh

**Files:**
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/service/RemediationPlanService.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/service/impl/RemediationPlanServiceImpl.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/learning/repository/RemediationPlanDayRepository.java`
- Modify: `Backend/src/main/java/com/phungvanlong/trektoeic/exam/repository/ExamAnswerRepository.java`

**Interfaces:**
- `getPlan` derives session state from linked completed attempt answers; it never trusts a client-supplied score.
- Study checkpoint passes when `correctCount * 100 >= totalAnswered * 70`; if no question was answered, it remains incomplete.

- [x] When a linked study attempt is completed, persist correct/answered counts and mark the focus mastered at `>=70%`; otherwise keep that focus current for the next study day.
- [x] After passing, focus the next study day on the next unmastered diagnostic group in baseline priority order.
- [x] If all groups pass before the plan ends, make remaining study days mixed review weighted by the latest diagnostic; do not create synthetic weakness labels.
- [x] On a completed day-7 full test, recalculate groups from that attempt and reorder only future study days; retain every seventh day as a full test.
- [x] Mark plan completed after the final day is completed; unsubmitted attempts do not advance it.
- [ ] Manually verify pass/fail transitions, day-7 refresh, final-day full test, all-domains-mastered review and an abandoned attempt.

### Task 5: Result-page diagnostics and create-plan flow

**Files:**
- Modify: `Frontend/trektoeic/src/app/core/models/exam-attempt.model.ts`
- Modify: `Frontend/trektoeic/src/app/core/services/exam-attempt.service.ts`
- Create: `Frontend/trektoeic/src/app/core/models/remediation-plan.model.ts`
- Create: `Frontend/trektoeic/src/app/core/services/remediation-plan.service.ts`
- Modify: `Frontend/trektoeic/src/app/features/exam/tt04-exam-result/tt04-exam-result.component.ts`
- Modify: `Frontend/trektoeic/src/app/features/exam/tt04-exam-result/tt04-exam-result.component.html`
- Modify: `Frontend/trektoeic/src/app/features/exam/tt04-exam-result/tt04-exam-result.component.scss`

**Interfaces:**
- `ExamAttemptService.getAttemptDiagnostic(attemptId)` calls `GET /exam/attempts/{id}/diagnostic`.
- `RemediationPlanService.createPlan(baselineAttemptId, targetDays)` calls `POST /exam/learning-plans`.

- [ ] Replace `aiDiagnostics` static strings/fallback fake values with backend diagnostic response; display answered count, wrong count and wrong rate for each Part/type, plus unanswered count per Part.
- [ ] Preserve existing page styling and loading/error/empty states; never substitute fabricated categories when metadata is absent.
- [ ] Add “Dùng đề này làm điểm hiện tại của bạn” action; open day-count form, validate 1–90, prevent duplicate submission and show API validation errors.
- [ ] On success navigate to `/exam/learning-plan/:planId` and show a loading state during creation.
- [ ] Manually verify rendered values against API response, missing metadata, input boundaries 1/90 and API failure handling.

### Task 6: Plan schedule and daily learning flow

**Files:**
- Create: `Frontend/trektoeic/src/app/features/learning/remediation-plan/remediation-plan.component.ts`
- Create: `Frontend/trektoeic/src/app/features/learning/remediation-plan/remediation-plan.component.html`
- Create: `Frontend/trektoeic/src/app/features/learning/remediation-plan/remediation-plan.component.scss`
- Modify: `Frontend/trektoeic/src/app/features/exam/exam.routes.ts`
- Modify: `Frontend/trektoeic/src/app/core/models/remediation-plan.model.ts`
- Modify: `Frontend/trektoeic/src/app/core/services/remediation-plan.service.ts`
- Modify: `Frontend/trektoeic/src/app/features/exam/tt03-exam-room/tt03-exam-room.component.ts`
- Modify: `Frontend/trektoeic/src/app/features/exam/tt04-exam-result/tt04-exam-result.component.ts`
- Modify: `Frontend/trektoeic/src/app/features/exam/tt04-exam-result/tt04-exam-result.component.html`

**Interfaces:**
- Route: `/exam/learning-plan/:planId`, guarded with the existing `authGuard`.
- `RemediationPlanService.getPlan(planId)` returns plan detail; `.startDay(planId, dayNumber)` returns `PlanSessionStartResponse`.

- [ ] Render day cards with day index, focus Part/type, selected question count, completion state and checkpoint percentage; day 7 is visibly a full test.
- [ ] Start the day through the plan API and navigate to `/exam/take/:attemptId?planId=:planId&day=:dayNumber`; preserve this context across refresh.
- [ ] After submitting `PRACTICE_REMEDIATION`, return directly to plan detail with updated pass/fail state and next available day. After a day-7 `FULL_TEST`, show the normal result and provide a “Tiếp tục lộ trình” action using the `planId` query parameter.
- [ ] Show backend shortage/error messages without silently changing focus; show completed-plan state and mixed-review days when all weaknesses are mastered.
- [ ] Manually verify route guard, refresh/reopen persistence, study pass/fail navigation, day-7 full test and plan completion in the browser.

### Task 7: Local end-to-end acceptance

**Files:**
- No code changes.

- [x] Start the approved local dev stack and confirm migration V32 completes against the intended local PostgreSQL database (V32 and V33 are successful in `trek_toeic_db`; the local JDBC backend has active connections to that database).
- [ ] Use an owned completed attempt to inspect diagnostic numbers and create a plan; confirm another account cannot read that plan or baseline.
- [ ] Complete a failing then passing study checkpoint; verify the focus repeats then advances at 70%.
- [ ] Complete day 7 full test and verify future study priorities refresh from its persisted answers.
- [ ] Confirm selected questions come from published library tests and verify sparse/empty-library messages.
