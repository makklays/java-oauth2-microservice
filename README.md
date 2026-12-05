# Java OAuth2 Microservice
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

This microservice handles authentication and authorization using OAuth2 and JWT (signature with private and public keys).
It provides secure token issuance, validation, and user authentication for client applications and downstream services 
via the API Gateway microservice.

This microservice issues a JWT token (signed with a private key) to the user. The user then uses the JWT to access data 
from other microservices. The user sends the JWT token to the API Gateway microservice, which verifies the JWT on its 
side using the public key. If the JWT token has expired, it is refreshed using the Refresh Token.

In this microservice (`oauth2-service`), the following internal endpoints are available:

* `GET http://oauth2-service:8091/api/v1/oauth2/test` — Check connection to the service 
* `POST http://oauth2-service:8091/api/v1/oauth2/registration` — Register a new user and issue JWT pair (`accessToken` & `refreshToken`)
* `POST http://oauth2-service:8091/api/v1/oauth2/login` — Authenticate user and issue JWT pair
* `POST http://oauth2-service:8091/api/v1/oauth2/refresh-token` — Issue a new JWT pair using a valid `refreshToken`

### Features

- OAuth2 authentication and authorization
- JWT token issuance and validation
- Refresh token mechanism

### Screenshots

|             Registration (`201 Created`)             |               Login (`200 OK`)                |
|:----------------------------------------------------:|:---------------------------------------------:|
| <img src="./screens/registration.png" width="420" /> | <img src="./screens/login.png" width="420" /> |

|               Refresh Token (`200 OK`)                |           Check role with JWT (`200 OK`)           |
|:-----------------------------------------------------:|:--------------------------------------------------:|
| <img src="./screens/refresh-token.png" width="420" /> | <img src="./screens/check-role.png" width="420" /> |


