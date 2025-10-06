package com.saudi.company.config;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.saudi.common.grpc.AuthServiceGrpc;

@Configuration
public class GrpcClientConfig {

    @Bean
    public ManagedChannel authChannel() {
        return ManagedChannelBuilder.forAddress("localhost", 9090)
                .usePlaintext()
                .build();
    }

    @Bean
    public AuthServiceGrpc.AuthServiceBlockingStub authStub(ManagedChannel authChannel) {
        return AuthServiceGrpc.newBlockingStub(authChannel);
    }
}
