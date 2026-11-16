package com.phungvanlong.trektoeic.question.seeder;

import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.service.QuestionSeedService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Automatically seeds 76 TOEIC tests from DeThi_Toeic folder on startup if database is empty.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExamDataInitializer implements ApplicationRunner {

    private final ToeicTestRepository testRepository;
    private final QuestionSeedService seedService;

    @Override
    public void run(ApplicationArguments args) {
        long count = testRepository.count();
        if (count < 76) {
            log.info("Chưa đủ 76 đề thi TOEIC trong database (hiện có count={}). Bắt đầu tự động seed các bộ đề từ DeThi_Toeic...", count);
            CompletableFuture.runAsync(() -> {
                try {
                    var res = seedService.seedAllTests();
                    log.info("Hoàn tất tự động seed 76 bộ đề TOEIC vào database. Kết quả: totalSuccess={}, totalSkipped={}, totalErrors={}",
                            res.get("totalSuccess"), res.get("totalSkipped"), res.get("totalErrors"));
                } catch (Exception e) {
                    log.error("Lỗi trong quá trình tự động seed đề thi: {}", e.getMessage(), e);
                }
            });
        } else {
            log.info("Database đã có đủ {} đề thi TOEIC. Bỏ qua tự động seed.", count);
        }
    }
}
