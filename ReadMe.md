# Hawkama Application Architecture

## Overview
Hawkama is a microservices-based application designed to manage companies with role-based access control (RBAC) and fine-grained permissions. It uses Spring Boot, Spring Cloud Gateway, Keycloak for authentication, and Postgres for data persistence.

## Architecture
### Microservices
- **Gateway** (`gateway` module):
    - Technology: Spring Cloud Gateway (WebFlux, port: 8081)
    - Responsibilities:
        - Routes requests to `auth-service` (`http://localhost:8082/api/auth/**`).
        - Validates JWTs using Keycloak’s JWKS endpoint (`http://localhost:9292/realms/my-realm/protocol/openid-connect/certs`).
        - Forwards JWTs via `TokenRelay` filter.
    - Security: OAuth2 resource server with `KeycloakRoleConverter` to map Keycloak roles (`superAdmin`, `admin`) to Spring Security authorities (`ROLE_SUPERADMIN`, `ROLE_ADMIN`).
    - Configuration: `application.yml` defines routes and `issuer-uri`.

- **Auth-Service** (`auth-service` module):
    - Technology: Spring Boot (servlet-based, port: 8082)
    - Responsibilities:
        - Handles user authentication (`/api/auth/me`).
        - Manages company CRUD operations and permissions (`/api/auth/company/**`).
        - Integrates with Keycloak for user details and Postgres for company data.
    - Security: OAuth2 resource server with `KeycloakRoleConverter`.
    - Database: Postgres (`company` and `company_permission` tables).
    - Configuration: `application.yml` defines Keycloak and Postgres settings.

- **Common** (`common` module):
    - Shared utilities: `KeycloakRoleConverter` (maps Keycloak roles to authorities), `UserDTO` (user data transfer object).
    - Used by both `gateway` and `auth-service`.

### Security
- **Authentication**: Keycloak (port: 9292, realm: `my-realm`, client: `hawkama-app`).
    - Roles: `superAdmin` (full access), `admin` (company management).
    - JWTs contain `realm_access.roles` (e.g., `["superAdmin", "admin"]`).
- **Authorization**:
    - Gateway: Enforces role-based access using `SecurityConfig`:
        - `/api/auth/me`: `ROLE_SUPERADMIN` or `ROLE_ADMIN`.
        - `/api/auth/company/*/grant`: `ROLE_SUPERADMIN`.
        - `/api/auth/company/**`: `ROLE_SUPERADMIN` or `ROLE_ADMIN`.
    - Auth-Service: Additional checks in `CompanyService`:
        - Company access requires `superAdmin` role, ownership, or `READ`/`WRITE` permission.
        - Permissions stored in `company_permission` table.

### Database Design
- **Database**: Postgres (`appdb` on `localhost:5432`).
- **Tables**:
    - `company`:
        - `id`: UUID (primary key)
        - `name`: VARCHAR(255)
        - `details`: TEXT
        - `owner_id`: UUID (Keycloak user ID)
        - `created_at`, `updated_at`: TIMESTAMP
    - `company_permission`:
        - `id`: UUID (primary key)
        - `company_id`: UUID (foreign key to `company`)
        - `user_id`: UUID (Keycloak user ID)
        - `permission_type`: VARCHAR(50) (`READ`, `WRITE`)
        - `granted_by`: UUID (superadmin ID)
        - `granted_at`: TIMESTAMP

### Flow
1. Client sends request with JWT to `gateway` (`http://localhost:8081`).
2. Gateway validates JWT and routes to `auth-service` (`http://localhost:8082`).
3. Auth-Service validates JWT and processes requests:
    - `/me`: Returns user details via `KeycloakUserService`.
    - `/company`: Creates companies.
    - `/company/{companyId}/grant`: Superadmin grants permissions.
    - `/company/{companyId}`: Returns company if user has access.

### Scenario Example
- **Admin A** creates a company (owner: admin A).
- **Superadmin** grants `WRITE` permission to **Admin B** for the company.
- **Admin B** accesses the company (via `READ` or `WRITE` permission).

## Scalability
- **Gateway**: Can be scaled horizontally with load balancing.
- **Auth-Service**: Stateless, can be scaled with multiple instances.
- **Database**: Postgres can be clustered for high availability.

## Future Improvements
- Add `company-service` module for dedicated company management.
- Implement caching (e.g., Redis) for permission checks.
- Use Keycloak’s UMA for resource-based authorization.

# Hawkama Multi-Module Microservices

## Modules

1. **common**
    - Contains shared DTOs, Protobuf definitions, gRPC stubs.

2. **auth-service**
    - Handles authentication via Keycloak.
    - Exposes gRPC API `getUserRoles(userId)` for company-service.
    - Roles: `superAdmin`, `admin`, `ceo`, `cto`, `investor`.

3. **company-service**
    - Manages companies, permissions, and meetings.
    - Calls `auth-service` over gRPC to verify user roles.
    - Stores `CompanyPermission` for user-specific company actions.

4. **gateway**
    - Routes API requests.
    - Checks JWT authentication.
    - Sends requests to auth-service / company-service.

---

## Role Management

| Role        | Description |
|-------------|-------------|
| superAdmin  | Full access, can create companies, grant any permission |
| admin       | Can create companies, manage company users |
| CEO / CTO   | Can manage files, meetings in their company |
| investor    | Can vote, upload limited files, view meetings |

---

## gRPC Flow

1. **CompanyService** wants to check if user `X` can create a company.
2. **CompanyService** calls `AuthGrpcClient.getUserRoles(X)` → gRPC → **auth-service**.
3. **auth-service** returns roles (`superAdmin`, `admin`, `ceo`, etc.).
4. **CompanyService** validates roles, decides access, persists `CompanyPermission` as needed.

---

## Entities

### Company

```java
UUID id;
String name;
String details;
String createdByUserId;
Instant createdAt;
Instant updatedAt;
```
Example Usage

superAdmin creates a company

superAdmin grants admin role to user 2

admin adds CEO / CTO / investor permissions

CEO uploads files, investors vote on meetings

All role checks done via gRPC through auth-service



Flow of the whole system now

Client → Gateway → Auth-Service REST (/me) → returns UserDTO.

Client → Gateway → Company-Service REST → Company-Service calls Auth-Service via gRPC to check roles.

Roles can come from JWT or DB, depending on how you configure AuthGrpcService.