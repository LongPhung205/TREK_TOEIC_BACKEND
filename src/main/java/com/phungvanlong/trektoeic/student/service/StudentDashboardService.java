package com.phungvanlong.trektoeic.student.service;

import lombok.*;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptDiagnosticResponse;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.exam.entity.ExamAttempt;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;
import com.phungvanlong.trektoeic.exam.enums.AttemptStatus;
import com.phungvanlong.trektoeic.exam.repository.ExamAttemptRepository;
import com.phungvanlong.trektoeic.exam.service.StudentExamService;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlan;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDay;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDayStatus;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanStatus;
import com.phungvanlong.trektoeic.learning.repository.RemediationPlanRepository;
import com.phungvanlong.trektoeic.student.dto.StudentDashboardResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentDashboardService {
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private final AccountRepository accountRepository;
    private final ExamAttemptRepository attemptRepository;
    private final RemediationPlanRepository planRepository;
    private final StudentExamService examService;

    @Transactional(readOnly = true)
    public StudentDashboardResponse getDashboard() {
        Long accountId = SecurityUtils.getCurrentUserId();
        var account = accountRepository.findStudentDashboardAccount(accountId)
                .orElseThrow(() -> new IllegalStateException("Student account not found"));
        var profile = account.getStudentProfile();
        var latestFull = attemptRepository.findFirstByAccount_IdAndModeAndStatusAndSubmittedAtIsNotNullOrderBySubmittedAtDesc(
                accountId, AttemptMode.FULL_TEST, AttemptStatus.COMPLETED).orElse(null);
        Integer score = latestFull != null && latestFull.getTotalScore() != null
                ? latestFull.getTotalScore() : profile != null ? profile.getPlacementScore() : null;
        long timeSeconds = attemptRepository.sumCompletedTimeByAccountId(accountId, AttemptStatus.COMPLETED);
        long completedPractices = attemptRepository.countByAccount_IdAndStatusAndModeIn(accountId, AttemptStatus.COMPLETED,
                List.of(AttemptMode.PRACTICE_WRONG, AttemptMode.PRACTICE_PART, AttemptMode.PRACTICE_REMEDIATION));
        List<LocalDate> activityDates = attemptRepository.findCompletedAttemptDatesSince(accountId,
                LocalDateTime.now(VIETNAM).minusDays(45));
        int streak = calculateStreak(activityDates);

        RemediationPlan plan = planRepository.findFirstByAccount_IdAndStatusAndIsDeletedFalseOrderByCreatedAtDesc(
                accountId, RemediationPlanStatus.ACTIVE).orElse(null);
        int completedDays = plan == null ? 0 : (int) plan.getDays().stream()
                .filter(day -> day.getStatus() == RemediationPlanDayStatus.COMPLETED).count();
        int planPercent = plan == null || plan.getTargetDays() == null || plan.getTargetDays() == 0 ? 0
                : Math.min(100, completedDays * 100 / plan.getTargetDays());

        String recommendation = null;
        if (latestFull != null) {
            try {
                AttemptDiagnosticResponse diagnostic = examService.getAttemptDiagnostic(latestFull.getId());
                if (diagnostic != null && diagnostic.getWrongGroups() != null) {
                    recommendation = diagnostic.getWrongGroups().stream()
                            .filter(group -> group.getWrongCount() != null && group.getWrongCount() > 0)
                            .max(Comparator.comparingInt(group -> group.getWrongCount()))
                            .map(group -> "Ưu tiên ôn " + group.getLabel() + " dựa trên kết quả bài thi gần nhất.")
                            .orElse(null);
                }
            } catch (RuntimeException ignored) { /* Dashboard remains available when diagnostics are unavailable. */ }
        }

        var tasks = new ArrayList<StudentDashboardResponse.Task>();
        ExamAttempt inProgress = attemptRepository.findFirstByAccount_IdAndStatusOrderByStartedAtDesc(accountId, AttemptStatus.IN_PROGRESS).orElse(null);
        if (inProgress != null) tasks.add(StudentDashboardResponse.Task.builder()
                .title("Tiếp tục bài đang làm").detail(inProgress.getTest().getTitle()).status("IN_PROGRESS")
                .route("/exam/take/" + inProgress.getId()).build());
        if (plan != null) {
            RemediationPlanDay nextDay = plan.getDays().stream()
                    .filter(day -> day.getStatus() != RemediationPlanDayStatus.COMPLETED)
                    .min(Comparator.comparing(RemediationPlanDay::getDayNumber)).orElse(null);
            if (nextDay != null) tasks.add(StudentDashboardResponse.Task.builder()
                    .title("Kế hoạch học tập · Ngày " + nextDay.getDayNumber()).detail(nextDay.getFocusLabel())
                    .status(nextDay.getStatus().name()).route("/exam/learning-plan/" + plan.getId()).build());
        }
        if (tasks.isEmpty()) tasks.add(StudentDashboardResponse.Task.builder()
                .title("Chọn một đề để bắt đầu luyện tập").detail("Thư viện đề TOEIC").status("NEXT")
                .route("/exam").build());

        return StudentDashboardResponse.builder()
                .studentName(account.getUserProfile() == null ? "" : account.getUserProfile().getFullName())
                .avatarUrl(account.getUserProfile() == null ? null : account.getUserProfile().getAvatarUrl())
                .targetScore(profile == null ? null : profile.getTargetScore())
                .currentScore(score)
                .latestFullTestAttemptId(latestFull == null ? null : latestFull.getId())
                .latestFullTestTitle(latestFull == null ? null : latestFull.getTest().getTitle())
                .streakDays(streak).practiceMinutes(timeSeconds / 60).completedPracticeCount(completedPractices)
                .planProgressPercent(planPercent).planCompletedDays(completedDays)
                .planTargetDays(plan == null ? null : plan.getTargetDays()).activePlanId(plan == null ? null : plan.getId())
                .recommendation(recommendation).tasks(tasks).build();
    }

    private int calculateStreak(List<LocalDate> dates) {
        if (dates == null || dates.isEmpty()) return 0;
        var unique = dates.stream().distinct().sorted(Comparator.reverseOrder()).toList();
        LocalDate today = LocalDate.now(VIETNAM);
        LocalDate expected = unique.get(0).equals(today) ? today : today.minusDays(1);
        if (!unique.get(0).equals(expected)) return 0;
        int count = 0;
        for (LocalDate date : unique) {
            if (!date.equals(expected)) break;
            count++;
            expected = expected.minusDays(1);
        }
        return count;
    }
}
