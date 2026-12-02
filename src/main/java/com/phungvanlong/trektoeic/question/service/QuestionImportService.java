package com.phungvanlong.trektoeic.question.service;

import com.phungvanlong.trektoeic.question.dto.response.QuestionImportBatchResponse;
import org.springframework.web.multipart.MultipartFile;

public interface QuestionImportService {

    QuestionImportBatchResponse importQuestionsFromJson(
            MultipartFile file,
            String series,
            Short testNumber,
            String title,
            Boolean skipExisting,
            Boolean createTest,
            Long accountId
    );

    QuestionImportBatchResponse importQuestionsFromExcelToTest(
            Long testId,
            MultipartFile file,
            Long accountId
    );

    byte[] generateExcelTemplate();
}
