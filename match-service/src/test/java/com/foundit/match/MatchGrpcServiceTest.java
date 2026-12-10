package com.foundit.match;

import com.foundit.backend.matching.grpc.*;
import com.google.protobuf.Timestamp;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MatchGrpcServiceTest {

    private MatchGrpcService service;

    @BeforeEach
    void setUp() {
        service = new MatchGrpcService();
    }

    @Test
    void shouldMatchIdenticalReportsWithScore100() {
        Timestamp now = toTimestamp(Instant.now());
        Report source = Report.newBuilder()
                .setId("1")
                .setTitle("Потерял черный рюкзак")
                .setDescription("Внутри ноутбук и зарядка")
                .setLocation("Центральный вокзал")
                .setOccurredAt(now)
                .addAllKeywords(List.of("рюкзак", "ноутбук"))
                .build();

        Report candidate = source.toBuilder().setId("2").build();

        MatchResponse response = callMatch(source, List.of(candidate));

        assertEquals(1, response.getResultsCount());
        assertEquals("2", response.getResults(0).getCandidateReportId());
        assertEquals(100, response.getResults(0).getScore());
    }

    @Test
    void shouldNotMatchEmptyReportsWithoutTimestamp() {
        Report source = Report.newBuilder().setId("1").build();
        Report candidate = Report.newBuilder().setId("2").build();

        MatchResponse response = callMatch(source, List.of(candidate));

        assertTrue(response.getResultsList().isEmpty());
    }

    @Test
    void shouldMatchKeywordsIgnoringCase() {
        Timestamp now = toTimestamp(Instant.now());
        Report source = Report.newBuilder()
                .setId("1")
                .setTitle("Найден телефон iPhone")
                .setDescription("Белый корпус")
                .setOccurredAt(now)
                .addAllKeywords(List.of("iPhone", "Телефон"))
                .build();

        Report candidate = Report.newBuilder()
                .setId("2")
                .setTitle("Потерян телефон iPhone")
                .setDescription("Белый корпус")
                .setOccurredAt(now)
                .addAllKeywords(List.of("iphone", "телефон"))
                .build();

        MatchResponse response = callMatch(source, List.of(candidate));

        assertEquals(1, response.getResultsCount());
        assertTrue(response.getResults(0).getScore() >= 75);
    }

    @Test
    void shouldSortResultsByScoreDescending() {
        Instant now = Instant.now();
        Report source = Report.newBuilder()
                .setId("1")
                .setTitle("Синий зонт трость")
                .setDescription("Забыл в метро")
                .setLocation("Станция Арбатская")
                .setOccurredAt(toTimestamp(now))
                .addAllKeywords(List.of("зонт", "метро"))
                .build();

        Report weakMatch = Report.newBuilder()
                .setId("2")
                .setTitle("Синий зонт")
                .setDescription("Нашли на скамейке")
                .setOccurredAt(toTimestamp(now.minus(3, ChronoUnit.DAYS)))
                .addAllKeywords(List.of("зонт", "метро"))
                .build();

        Report strongMatch = source.toBuilder().setId("3").build();

        MatchResponse response = callMatch(source, List.of(weakMatch, strongMatch));

        assertEquals(2, response.getResultsCount());
        assertEquals("3", response.getResults(0).getCandidateReportId());
        assertEquals("2", response.getResults(1).getCandidateReportId());
        assertTrue(response.getResults(0).getScore() > response.getResults(1).getScore());
    }

    private MatchResponse callMatch(Report source, List<Report> candidates) {
        MatchRequest request = MatchRequest.newBuilder()
                .setSourceReport(source)
                .addAllCandidateReports(candidates)
                .build();

        CapturingObserver observer = new CapturingObserver();
        service.matchReports(request, observer);

        assertNull(observer.error);
        assertTrue(observer.completed);
        assertNotNull(observer.response);
        return observer.response;
    }

    private Timestamp toTimestamp(Instant instant) {
        return Timestamp.newBuilder()
                .setSeconds(instant.getEpochSecond())
                .setNanos(instant.getNano())
                .build();
    }

    private static class CapturingObserver implements StreamObserver<MatchResponse> {
        MatchResponse response;
        Throwable error;
        boolean completed;

        @Override
        public void onNext(MatchResponse value) {
            this.response = value;
        }

        @Override
        public void onError(Throwable t) {
            this.error = t;
        }

        @Override
        public void onCompleted() {
            this.completed = true;
        }
    }
}