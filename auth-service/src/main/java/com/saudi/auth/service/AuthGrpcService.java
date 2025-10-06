package com.saudi.auth.service;

import com.saudi.common.grpc.AuthServiceGrpc;
import com.saudi.common.grpc.UserRolesRequest;
import com.saudi.common.grpc.UserRolesResponse;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

@GrpcService
public class AuthGrpcService extends AuthServiceGrpc.AuthServiceImplBase {

    @Override
    public void getUserRoles(UserRolesRequest request,
                             StreamObserver<UserRolesResponse> responseObserver) {
        // Extract JWT from Spring Security Context
        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        // Keycloak stores roles inside realm_access.roles
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        List<String> roles = (List<String>) realmAccess.get("roles");

        UserRolesResponse response = UserRolesResponse.newBuilder()
                .addAllRoles(roles)
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
