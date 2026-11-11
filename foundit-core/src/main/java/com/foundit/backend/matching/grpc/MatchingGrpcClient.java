package com.foundit.backend.matching.grpc;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MatchingGrpcClient {

    private final MatchServiceGrpc.MatchServiceBlockingStub matchStub;

    public MatchingGrpcClient(MatchServiceGrpc.MatchServiceBlockingStub matchStub) {
        this.matchStub = matchStub;
    }

    public List<MatchResult> matchReports(MatchRequest request) {
        MatchResponse response = matchStub.matchReports(request);
        return response.getResultsList();
    }
}
