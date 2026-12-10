package com.foundit.backend.matching.grpc;

import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class MatchingGrpcClient {

    private static final long MATCH_DEADLINE_SECONDS = 3;

    private final MatchServiceGrpc.MatchServiceBlockingStub matchStub;

    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public MatchingGrpcClient(MatchServiceGrpc.MatchServiceBlockingStub matchStub) {
        this.matchStub = matchStub;
    }

    public List<MatchResult> matchReports(MatchRequest request) {
        try {
            MatchResponse response = matchStub
                    .withDeadlineAfter(MATCH_DEADLINE_SECONDS, TimeUnit.SECONDS)
                    .matchReports(request);
            return response.getResultsList();
        } catch (StatusRuntimeException e) {
            log.warn("[gRPC] match-service недоступен или превышен таймаут ({}): {}",
                    e.getStatus().getCode(), e.getMessage());
            return Collections.emptyList();
        }
    }
}
