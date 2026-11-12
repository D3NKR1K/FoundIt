package com.foundit.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.grpc.client.ImportGrpcClients;

@Configuration
@ImportGrpcClients(basePackages = "com.foundit.backend.matching.grpc")
public class GrpcClientConfig {
}
