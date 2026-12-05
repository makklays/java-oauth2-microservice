# Java JWT (RSA-256) Microservice
**Author:** Alexander Kuziv  
**Project:** <a href="https://github.com/makklays/secure-credit-hub">Secure Credit Hub</a>

<p align="left">
    <!--img src="./src/main/resources/static/images/schema-oauth2-microservice.png" /-->
</p>
<p align="left">
    <img src="./src/main/resources/static/images/users1.jpeg" width="400" />
    <img src="./src/main/resources/static/images/users2.jpeg" width="400" />
</p>

### Overview

This microservice handles user registration, authentication, and token management using **asymmetric JWT (RSA-256)** signed with a private/public key pair.
It provides secure user credential storage, token issuance, and session rotation for client applications and downstream microservices via the **API Gateway**.

When a user registers or logs in, this service issues a short-lived **JWT Access Token** (signed with an RSA private key) and a long-lived **Refresh Token** (stored in PostgreSQL).
The client sends the Access Token to the **API Gateway**, which locally verifies the token's signature using the corresponding **RSA public key** and enforces Role-Based Access Control (RBAC) without querying the auth database on every request. When the Access Token expires, the client rotates the session using the Refresh Token.

In this microservice (`oauth2-service`), the following internal endpoints are available:

* `GET http://oauth2-service:8091/api/v1/oauth2/test` — Check connection to the service
* `POST http://oauth2-service:8091/api/v1/oauth2/registration` — Register a new user and issue JWT pair (`accessToken` & `refreshToken`)
* `POST http://oauth2-service:8091/api/v1/oauth2/login` — Authenticate user and issue JWT pair
* `POST http://oauth2-service:8091/api/v1/oauth2/refresh-token` — Rotate session and issue a new JWT pair using a valid `refreshToken`

### Features

- User registration & authentication with `BCrypt` password hashing
- Asymmetric JWT (`RS256`) issuance using RSA Private/Public key pair
- Refresh Token Rotation mechanism with PostgreSQL session tracking (IP, User-Agent, revocation)
- Non-blocking reactive stack (Spring WebFlux + Spring Data R2DBC + Flyway)

### Screenshots

|             Registration (`201 Created`)             |               Login (`200 OK`)                |
|:----------------------------------------------------:|:---------------------------------------------:|
| <img src="./screens/registration.png" width="420" /> | <img src="./screens/login.png" width="420" /> |


|               Refresh Token (`200 OK`)                |          Test connect (`200 OK`)             |
|:-----------------------------------------------------:|:--------------------------------------------:|
| <img src="./screens/refresh-token.png" width="420" /> | <img src="./screens/test.png" width="420" /> |

