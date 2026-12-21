package com.phungvanlong.trektoeic.question;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.question.dto.response.TestSeriesResponse;
import com.phungvanlong.trektoeic.question.entity.TestSeries;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.dto.request.CreateTestSeriesRequest;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.TestSeriesRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.service.impl.TestSeriesServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TestSeriesServiceTest {

    @Mock
    private TestSeriesRepository seriesRepository;

    @Mock
    private ToeicTestRepository testRepository;

    @Spy
    private QuestionMapper questionMapper = org.mapstruct.factory.Mappers.getMapper(QuestionMapper.class);

    @InjectMocks
    private TestSeriesServiceImpl seriesService;

    private TestSeries sampleSeries;
    private ToeicTest sampleTest1;
    private ToeicTest sampleTest2;

    @BeforeEach
    void setUp() {
        sampleSeries = TestSeries.builder()
                .id(1L)
                .seriesCode("ETS_2024")
                .seriesName("ETS 2024")
                .category("ETS")
                .imageUrl("https://example.com/ets2024.png")
                .description("Bộ đề thi TOEIC ETS 2024 mới nhất")
                .targetYear(2024)
                .build();
        sampleSeries.setDeleted(false);

        sampleTest1 = ToeicTest.builder()
                .id(101L)
                .testCode("ETS2024-T1")
                .title("ETS 2024 Test 1")
                .testType(TestType.FULL_TEST)
                .status(TestStatus.PUBLISHED)
                .series("ETS 2024")
                .testSeries(sampleSeries)
                .imageUrl("https://example.com/ets2024.png")
                .build();

        sampleTest2 = ToeicTest.builder()
                .id(102L)
                .testCode("ETS2024-T2")
                .title("ETS 2024 Test 2")
                .testType(TestType.FULL_TEST)
                .status(TestStatus.DRAFT)
                .series("ETS 2024")
                .testSeries(sampleSeries)
                .imageUrl("https://example.com/ets2024.png")
                .build();
    }

    @Test
    @DisplayName("getAllSeries - tra ve danh sach bo de thi kem tong so test va cau hoi")
    void getAllSeries_success() {
        sampleSeries.setTests(List.of(sampleTest1, sampleTest2));
        when(seriesRepository.findAllByIsDeletedFalseOrderByTargetYearDescSeriesNameAsc())
                .thenReturn(List.of(sampleSeries));

        List<TestSeriesResponse> responses = seriesService.getAllSeries();

        assertThat(responses).hasSize(1);
        TestSeriesResponse res = responses.get(0);
        assertThat(res.getSeriesName()).isEqualTo("ETS 2024");
        assertThat(res.getImageUrl()).isEqualTo("https://example.com/ets2024.png");
        assertThat(res.getTotalTests()).isEqualTo(2);
        assertThat(res.getPublishedTests()).isEqualTo(1);
    }

    @Test
    @DisplayName("getSeriesById - thanh cong")
    void getSeriesById_success() {
        when(seriesRepository.findById(1L)).thenReturn(Optional.of(sampleSeries));

        TestSeriesResponse res = seriesService.getSeriesById(1L);

        assertThat(res.getId()).isEqualTo(1L);
        assertThat(res.getSeriesCode()).isEqualTo("ETS_2024");
    }

    @Test
    @DisplayName("getSeriesById - khong tim thay nem AppException TEST_NOT_FOUND")
    void getSeriesById_notFound() {
        when(seriesRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> seriesService.getSeriesById(99L))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEST_NOT_FOUND);
    }

    @Test
    @DisplayName("createSeries - tao moi bo de voi anh truyen vao tu nguoi dung")
    void createSeries_success() {
        CreateTestSeriesRequest request = CreateTestSeriesRequest.builder()
                .seriesName("ETS 2026")
                .category("ETS")
                .targetYear(2026)
                .imageUrl("https://example.com/ets2026.png")
                .build();

        when(seriesRepository.findBySeriesNameIgnoreCaseAndIsDeletedFalse("ETS 2026"))
                .thenReturn(Optional.empty());
        when(seriesRepository.save(any(TestSeries.class))).thenAnswer(inv -> {
            TestSeries saved = inv.getArgument(0);
            saved.setId(2L);
            return saved;
        });

        TestSeriesResponse res = seriesService.createSeries(request);

        assertThat(res.getId()).isEqualTo(2L);
        assertThat(res.getSeriesName()).isEqualTo("ETS 2026");
        assertThat(res.getImageUrl()).isEqualTo("https://example.com/ets2026.png");
        verify(seriesRepository).save(any(TestSeries.class));
    }

    @Test
    @DisplayName("createSeries - trung ten bo de nem AppException TEST_CODE_EXISTED")
    void createSeries_duplicateName() {
        CreateTestSeriesRequest request = CreateTestSeriesRequest.builder()
                .seriesName("ETS 2024")
                .build();

        when(seriesRepository.findBySeriesNameIgnoreCaseAndIsDeletedFalse("ETS 2024"))
                .thenReturn(Optional.of(sampleSeries));

        assertThatThrownBy(() -> seriesService.createSeries(request))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEST_CODE_EXISTED);
    }

    @Test
    @DisplayName("updateSeriesImage - cap nhat anh bia bo de va tu dong dong bo xuong tat ca cac test con")
    void updateSeriesImage_propagatesToAllTests() {
        when(seriesRepository.findById(1L)).thenReturn(Optional.of(sampleSeries));
        when(seriesRepository.save(any(TestSeries.class))).thenAnswer(inv -> inv.getArgument(0));

        List<ToeicTest> testsInSeries = new ArrayList<>(List.of(sampleTest1, sampleTest2));
        when(testRepository.findByTestSeriesIdAndIsDeletedFalse(1L)).thenReturn(testsInSeries);

        String newImageUrl = "/images/series/ets-2024-v2.png";
        TestSeriesResponse res = seriesService.updateSeriesImage(1L, newImageUrl);

        assertThat(res.getImageUrl()).isEqualTo(newImageUrl);
        assertThat(sampleSeries.getImageUrl()).isEqualTo(newImageUrl);
        assertThat(sampleTest1.getImageUrl()).isEqualTo(newImageUrl);
        assertThat(sampleTest2.getImageUrl()).isEqualTo(newImageUrl);

        verify(seriesRepository).save(sampleSeries);
        verify(testRepository).saveAll(testsInSeries);
    }

    @Test
    @DisplayName("deleteSeries - xoa mem bo de thi")
    void deleteSeries_success() {
        when(seriesRepository.findById(1L)).thenReturn(Optional.of(sampleSeries));
        when(seriesRepository.save(any(TestSeries.class))).thenAnswer(inv -> inv.getArgument(0));

        seriesService.deleteSeries(1L);

        assertThat(sampleSeries.isDeleted()).isTrue();
        verify(seriesRepository).save(sampleSeries);
    }
}
