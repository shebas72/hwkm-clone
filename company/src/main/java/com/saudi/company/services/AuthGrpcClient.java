package com.saudi.company.services;

import com.saudi.common.grpc.AuthServiceGrpc;
import com.saudi.common.grpc.UserRolesRequest;
import com.saudi.common.grpc.UserRolesResponse;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AuthGrpcClient {

    private final AuthServiceGrpc.AuthServiceBlockingStub stub;

    public AuthGrpcClient() {
        ManagedChannel channel = ManagedChannelBuilder
                .forAddress("localhost", 9090)  // auth-service gRPC port
                .usePlaintext()
                .build();

        this.stub = AuthServiceGrpc.newBlockingStub(channel);
    }

    public List<String> getUserRoles(String userId) {
        UserRolesRequest request = UserRolesRequest.newBuilder()
                .setUserId(userId)
                .build();
        UserRolesResponse response = stub.getUserRoles(request);
        return response.getRolesList();
    }
}
