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

    @Override
    public void matchReports(MatchRequest request, StreamObserver<MatchResponse> responseObserver) {
        Report source = request.getSourceReport();
        MatchResponse.Builder responseBuilder = MatchResponse.newBuilder();

        for (Report candidate : request.getCandidateReportsList()) {
            double textScore = calculateTextSimilarity(source, candidate);
            double keywordScore = calculateKeywordSimilarity(source.getKeywordsList(), candidate.getKeywordsList());
            double timeScore = calculateTimeScore(source.getOccurredAt(), candidate.getOccurredAt());
            double locationScore = calculateTextSimilarity(source.getLocation(), candidate.getLocation());

            int finalScore = (int) Math.round(
                    (textScore * WEIGHT_TEXT +
                            keywordScore * WEIGHT_KEYWORDS +
                            timeScore * WEIGHT_TIME +
                            locationScore * WEIGHT_LOCATION) * 100
            );

            if (finalScore >= 50) {
                responseBuilder.addResults(MatchResult.newBuilder()
                        .setCandidateReportId(candidate.getId())
                        .setScore(finalScore)
                        .build());
            }
        }


        List<MatchResult> sortedResults = responseBuilder.getResultsList().stream()
                .sorted(Comparator.comparingInt(MatchResult::getScore).reversed())
                .toList();

        MatchResponse response = MatchResponse.newBuilder()
                .addAllResults(sortedResults)
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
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
        if (k1.isEmpty() || k2.isEmpty()) return 0.5;
        return calculateJaccardSimilarity(new HashSet<>(k1), new HashSet<>(k2));
    }

    private double calculateTimeScore(Timestamp t1, Timestamp t2) {
        if (t1 == null || t2 == null) return 0.0;

        long secondsDiff = Math.abs(t1.getSeconds() - t2.getSeconds());
        long daysDiff = secondsDiff / (24 * 3600);

        if (daysDiff > 7) return 0.0;

        return 1.0 - (daysDiff / 7.0);
    }

    private Set<String> tokenize(String text) {
        if (text == null || text.trim().isEmpty()) return Collections.emptySet();
        return Arrays.stream(text.toLowerCase().split("[\\s\\p{Punct}]+"))
                .filter(w -> !w.isEmpty())
                .filter(w -> w.length() > 2)
                .collect(Collectors.toSet());
    }

    private double calculateJaccardSimilarity(Set<String> set1, Set<String> set2) {
        if (set1.isEmpty() && set2.isEmpty()) return 1.0;
        if (set1.isEmpty() || set2.isEmpty()) return 0.0;

        Set<String> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);

        Set<String> union = new HashSet<>(set1);
        union.addAll(set2);

        return (double) intersection.size() / union.size();
    }
}
