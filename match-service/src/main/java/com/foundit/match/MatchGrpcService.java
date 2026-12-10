package com.foundit.match;

import com.foundit.backend.matching.grpc.*;
import com.google.protobuf.Timestamp;
import io.grpc.stub.StreamObserver;
import org.springframework.grpc.server.service.GrpcService;

import java.util.*;
import java.util.stream.Collectors;

@GrpcService
public class MatchGrpcService extends MatchServiceGrpc.MatchServiceImplBase {

    private static final double WEIGHT_TEXT = 0.4;
    private static final double WEIGHT_KEYWORDS = 0.3;
    private static final double WEIGHT_TIME = 0.2;
    private static final double WEIGHT_LOCATION = 0.1;

    private static final int MIN_SCORE_THRESHOLD = 50;
    private static final long MAX_DAYS_DIFF = 7;
    private static final long SECONDS_IN_DAY = 86400;
    private static final int MIN_TOKEN_LENGTH = 2;
    private static final double DEFAULT_EMPTY_KEYWORD_SCORE = 0.5;

    @Override
    public void matchReports(MatchRequest request, StreamObserver<MatchResponse> responseObserver) {
        Report source = request.getSourceReport();
        List<MatchResult> results = new ArrayList<>();

        for (Report candidate : request.getCandidateReportsList()) {
            int finalScore = calculateFinalScore(source, candidate);

            if (finalScore >= MIN_SCORE_THRESHOLD) {
                results.add(MatchResult.newBuilder()
                        .setCandidateReportId(candidate.getId())
                        .setScore(finalScore)
                        .build());
            }
        }


        results.sort(Comparator.comparingInt(MatchResult::getScore).reversed());

        MatchResponse response = MatchResponse.newBuilder()
                .addAllResults(results)
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    private int calculateFinalScore(Report source, Report candidate) {
        double textScore = calculateTextSimilarity(source, candidate);
        double keywordScore = calculateKeywordSimilarity(source.getKeywordsList(), candidate.getKeywordsList());
        double timeScore = calculateTimeScore(source, candidate);
        double locationScore = calculateTextSimilarity(source.getLocation(), candidate.getLocation());

        return (int) Math.round(
                (textScore * WEIGHT_TEXT
                        + keywordScore * WEIGHT_KEYWORDS
                        + timeScore * WEIGHT_TIME
                        + locationScore * WEIGHT_LOCATION) * 100
        );
    }

    private double calculateTextSimilarity(Report r1, Report r2) {
        String text1 = r1.getTitle() + " " + r1.getDescription();
        String text2 = r2.getTitle() + " " + r2.getDescription();
        return calculateJaccardSimilarity(tokenize(text1), tokenize(text2));
    }

    private double calculateTextSimilarity(String s1, String s2) {
        if (s1 == null || s2 == null) return 0.0;
        return calculateJaccardSimilarity(tokenize(s1), tokenize(s2));
    }

    private double calculateKeywordSimilarity(List<String> k1, List<String> k2) {
        if (k1.isEmpty() || k2.isEmpty()) return DEFAULT_EMPTY_KEYWORD_SCORE;

        Set<String> set1 = k1.stream()
                .map(s -> s.trim().toLowerCase())
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
        Set<String> set2 = k2.stream()
                .map(s -> s.trim().toLowerCase())
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());

        return calculateJaccardSimilarity(set1, set2);
    }

    private double calculateTimeScore(Report r1, Report r2) {
        if (!r1.hasOccurredAt() || !r2.hasOccurredAt()) return 0.0;

        Timestamp t1 = r1.getOccurredAt();
        Timestamp t2 = r2.getOccurredAt();

        long secondsDiff = Math.abs(t1.getSeconds() - t2.getSeconds());
        long daysDiff = secondsDiff / SECONDS_IN_DAY;

        if (daysDiff > MAX_DAYS_DIFF) return 0.0;

        return 1.0 - (daysDiff / (double) MAX_DAYS_DIFF);
    }

    private Set<String> tokenize(String text) {
        if (text == null || text.trim().isEmpty()) return Collections.emptySet();
        return Arrays.stream(text.toLowerCase().split("[\\s\\p{Punct}]+"))
                .filter(w -> w.length() > MIN_TOKEN_LENGTH)
                .collect(Collectors.toSet());
    }

    private double calculateJaccardSimilarity(Set<String> set1, Set<String> set2) {
        if (set1.isEmpty() || set2.isEmpty()) return 0.0;

        Set<String> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);

        Set<String> union = new HashSet<>(set1);
        union.addAll(set2);

        return (double) intersection.size() / union.size();
    }
}
