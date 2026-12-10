package com.foundit.core.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.grpc.client.ImportGrpcClients;

@Configuration
@ImportGrpcClients(basePackages = "com.foundit.core.matching.grpc")
public class GrpcClientConfig {
}
