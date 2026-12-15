# GridGuard Authentication and Authorization Guide

This guide explains how the current GridGuard React + Spring Boot application
registers users, signs them in, stores the login token in a cookie, and protects
backend routes. It is written for someone learning how to add authentication to
a Spring application.

> **Scope:** This describes the implementation currently in this repository.
> The security notes near the end identify important limitations; they are not
> claims that those protections have already been implemented.

## 1. The important terms

- **Authentication** answers: “Who is making this request?” GridGuard checks a
  user's email and password at login, then uses a signed JWT cookie to identify
  that user on later requests.
- **Authorization** answers: “What is this user allowed to do?” GridGuard
  checks the user's role before allowing access to protected URL paths.
- **JWT** (JSON Web Token) is a signed token containing claims such as the
  user's email and role, plus issue and expiry times. It is signed, not
  encrypted; do not put passwords or other secrets in its claims.
- **HttpOnly cookie** is a browser cookie that JavaScript cannot read. The
  browser can still send it with requests.
- **Stateless** means the server does not keep a login session for each user.
  The client sends the cookie on each request and the server validates its JWT.

## 2. Flow at a glance

```text
Sign up:
React form
  -> POST /api/auth/register-user
  -> AuthController
  -> UserService BCrypt-encodes password
  -> UserRepo saves Users row

Sign in:
React form
  -> POST /api/auth/login
  -> AuthController loads user by email and checks BCrypt password
  -> JwtUtil signs JWT
  -> CookiesService creates HttpOnly jwt_token cookie
  <- Set-Cookie response
  -> React calls GET /api/auth/me with credentials: include

Later protected request:
Browser automatically sends jwt_token cookie
  -> JwtFilter reads and validates JWT
  -> SubstationUserDetailsService loads current user from database
  -> UserPrincipal supplies ROLE_* authority
  -> Spring Security checks URL rule in SecurityConfig
  -> Controller runs if the user is allowed

Sign out:
React -> POST /api/auth/logout
  <- Set-Cookie expires jwt_token
```

## 3. Files involved

### Spring Boot backend

| File | Purpose |
| --- | --- |
| `src/main/java/com/fyp/gridguard/Config/SecurityConfig.java` | Defines the Spring Security filter chain, public paths, role rules, stateless policy, and BCrypt encoder. |
| `src/main/java/com/fyp/gridguard/Controllers/AuthController.java` | Implements registration, login, password change, current-user, and logout HTTP endpoints. |
| `src/main/java/com/fyp/gridguard/Routes/AuthRoutes.java` | Abstract route declarations for registration and login. The other auth endpoints are declared directly on the controller. |
| `src/main/java/com/fyp/gridguard/Filters/JwtFilter.java` | Reads the JWT cookie on each request and sets the authenticated principal in Spring's security context. |
| `src/main/java/com/fyp/gridguard/Utilities/JwtUtil.java` | Creates and parses signed JWTs and checks the token subject and expiry. |
| `src/main/java/com/fyp/gridguard/Services/CookiesService.java` | Creates the login cookie and its matching deletion cookie. |
| `src/main/java/com/fyp/gridguard/Services/UserService.java` | Hashes passwords during registration and password change; looks up users and verifies password changes. |
| `src/main/java/com/fyp/gridguard/Services/SubstationUserDetailsService.java` | Loads a user by email for JWT request authentication. Implements Spring's `UserDetailsService`. |
| `src/main/java/com/fyp/gridguard/Models/UserPrincipal.java` | Adapts the GridGuard `Users` entity to Spring Security's `UserDetails` and produces the `ROLE_*` authority. |
| `src/main/java/com/fyp/gridguard/Models/Users.java` | JPA user entity stored in the `users` table. |
| `src/main/java/com/fyp/gridguard/Repositories/UserRepo.java` | Database repository, including `findByEmail`. |
| `src/main/java/com/fyp/gridguard/Utilities/Roles.java` | Available roles: `USER`, `TECHNICAL_WORKER`, and `SYS_ADMIN`. |
| `src/main/java/com/fyp/gridguard/DTOs/ChangePasswordRequestDTO.java` | Request body shape for changing a password. |
| `src/main/resources/application.properties` | Application settings, including the JWT secret and token lifetime. |
| `src/main/java/com/fyp/gridguard/Controllers/SubstationController.java` | Example admin controller protected by the `/api/admin/**` rule. |
| `src/main/java/com/fyp/gridguard/Controllers/test.java` | Small `/api/user/test` route protected by the USER role rule. |
| `src/main/java/com/fyp/gridguard/Controllers/LiveController.java` | Example authenticated endpoints covered by the catch-all rule. |

### React frontend and local development

| File | Purpose |
| --- | --- |
| `Frontend/src/services/auth.js` | Sends auth requests with `credentials: 'include'`; provides login, signup, current-user, and logout helpers. |
| `Frontend/src/pages/SignUp.jsx` | Collects signup fields and invokes `apiSignup`. |
| `Frontend/src/pages/Login.jsx` | Collects email/password, invokes `apiLogin`, and navigates to the app after success. |
| `Frontend/src/App.jsx` | Defines public auth pages and checks `/api/auth/me` before rendering protected app routes. |
| `Frontend/src/services/substations.js` | Sends admin substation requests with cookies included. |
| `Frontend/src/services/LiveTelemetryProvider.jsx` | Sends authenticated telemetry and demand requests with cookies included. |
| `Frontend/vite.config.js` | Proxies local `/api` requests from Vite on port 5173 to Spring Boot on port 5000. |
| `Frontend/README.md` | Documents the frontend's current auth API contract and development setup. |

## 4. Registration: creating a user

### Request from the frontend

The signup page validates fields in the browser, then `auth.js` sends the
relevant values as JSON:

```http
POST /api/auth/register-user
Content-Type: application/json

{
  "fullName": "Avery Example",
  "email": "avery@example.com",
  "password": "example-password"
}
```

The current frontend does not send a role from the public signup form.

### What the backend does

1. `AuthController.registerUser` receives a `Users` object.
2. If its `roles` field is `null`, the controller sets it to `Roles.USER`.
3. `UserService.userRegistration` replaces the raw password with
   `BCryptPasswordEncoder.encode(...)`.
4. `UserRepo.save(...)` stores the resulting entity.
5. The response is HTTP `201` with the plain-text body:

```text
User Registered Successfully
```

Relevant code, simplified from the current implementation:

```java
if (user.getRoles() == null) {
    user.setRoles(Roles.USER);
}
userService.userRegistration(user);
return ResponseEntity.status(201).body("User Registered Successfully");
```

```java
public Users userRegistration(Users user) {
    user.setPassword(bCryptPasswordEncoder.encode(user.getPassword()));
    return userRepo.save(user);
}
```

`Users` maps to the `users` table. Its password column stores the BCrypt hash,
not the submitted plaintext password. Its `roles` field is an enum stored as a
string, such as `USER`.

### Registration behavior to know

- Public registration is allowed by `SecurityConfig`.
- A missing role defaults to `USER`.
- **As currently written, the backend accepts a non-null role supplied in the
  registration JSON.** The frontend signup page omits it, but a caller can send
  a value such as `"roles": "SYS_ADMIN"`. This is not safe for a production
  public registration endpoint. The server should assign the role itself and
  use a separate trusted/admin flow to provision privileged accounts.
- Browser-side password checks are not a substitute for backend validation.
- The database marks email unique, but duplicate-email errors are not translated
  into a dedicated conflict response; controller exceptions currently become
  HTTP `500` with a text error body.

## 5. Login: checking credentials and issuing the cookie

### Request

```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "avery@example.com",
  "password": "example-password"
}
```

### Backend sequence

1. `AuthController.login` calls `UserService.findByEmail`.
2. It checks the raw submitted password against the stored BCrypt hash using
   `BCrypt.checkpw(...)`.
3. If the check succeeds, `JwtUtil.generateJwtToken` signs a JWT.
4. `CookiesService.createJwtCookie` creates the `jwt_token` cookie.
5. The controller adds it to the response as a `Set-Cookie` header.

Simplified code:

```java
Users user = userService.findByEmail(loginUser.getEmail());

if (user != null && BCrypt.checkpw(loginUser.getPassword(), user.getPassword())) {
    String token = jwtUtil.generateJwtToken(user);
    ResponseCookie cookie = cookiesService.createJwtCookie(token);
    response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    return ResponseEntity.ok("Login Successful");
}
return ResponseEntity.status(401).body("Invalid credentials");
```

Successful response:

```http
HTTP/1.1 200
Set-Cookie: jwt_token=<signed-token>; Path=/; Max-Age=604800; HttpOnly; SameSite=Lax
Content-Type: text/plain

Login Successful
```

The actual header also has `Secure` when `gridguard.auth.cookie-secure=true`.
Never copy a real token into logs, documentation, or screenshots.

Invalid email/password response:

```http
HTTP/1.1 401
Content-Type: text/plain

Invalid credentials
```

### JWT claims

The current token contains claims equivalent to:

```json
{
  "sub": "avery@example.com",
  "role": "USER",
  "iat": "<issued-at timestamp>",
  "exp": "<expiry timestamp>"
}
```

`sub` is the email. `role` is included when issuing the token. The token is
signed with HMAC-SHA512 using the configured `jwt.secret`; a signature lets the
server detect tampering, but does not hide the claims.

`jwt.expiration` is currently `604800000` milliseconds (7 days). The cookie's
max age is also set to 7 days.

### Cookie flags

`CookiesService` currently sets:

| Attribute | Current setting | Meaning |
| --- | --- | --- |
| Name | `jwt_token` | Name the filter searches for. |
| `HttpOnly` | `true` | Client-side JavaScript cannot read the token. |
| `Secure` | Configurable; defaults to `false` | When true, browsers send it only over HTTPS. |
| `Path` | `/` | Cookie is sent to paths throughout the application. |
| `Max-Age` | 7 days | Browser's intended cookie lifetime. |
| `SameSite` | `Lax` | Restricts some cross-site cookie sending; it is not a replacement for a deliberate CSRF strategy. |

## 6. What the browser does with the cookie

The shared `request` helper in `Frontend/src/services/auth.js` uses:

```js
fetch(url, {
  credentials: 'include',
  // ...
});
```

The browser processes the `Set-Cookie` response from login and stores the
HttpOnly cookie. On later requests, `credentials: 'include'` tells `fetch` to
include credentials, including cookies. JavaScript does not read or manually
attach the JWT.

The frontend's login helper then immediately asks the backend for the current
user:

```js
export async function apiLogin(email, password) {
  await request('/auth/login', { email, password });
  const user = await apiCurrentUser();
  return { user };
}
```

With the default Vite setup, the browser calls the same-origin Vite server and
Vite proxies `/api` to Spring Boot. This avoids needing a cross-origin browser
request during local development.

## 7. A later request: authenticating the cookie

`JwtFilter` is registered before Spring's
`UsernamePasswordAuthenticationFilter`. It runs once for each request and:

1. Looks for a cookie named exactly `jwt_token`.
2. Calls `JwtUtil.getUserEmailFromJwtToken` to parse and verify the signed JWT.
3. Loads the user by email with `SubstationUserDetailsService`.
4. Calls `JwtUtil.validateJwtToken` to compare the token subject with the
   loaded username and check expiry.
5. Creates a `UsernamePasswordAuthenticationToken` with the loaded user's
   authorities.
6. Places that authentication in `SecurityContextHolder`.
7. Continues the Spring filter chain.

Simplified code:

```java
String token = getJwtTokenFromCookies(request);
if (token != null) {
    String email = jwtUtil.getUserEmailFromJwtToken(token);
    UserDetails details = userDetailsService.loadUserByUsername(email);

    if (jwtUtil.validateJwtToken(token, details)) {
        var authentication = new UsernamePasswordAuthenticationToken(
            details, null, details.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
filterChain.doFilter(request, response);
```

The old Authorization-header/Bearer-token version of the filter is commented
out. The active implementation reads the cookie.

### Where the user's authorities come from

`SubstationUserDetailsService` loads the account from the database. It returns a
`UserPrincipal`, whose `getAuthorities()` converts the role enum into a Spring
authority:

```java
String authority = "ROLE_" + users.getRoles().name().toUpperCase();
return List.of(new SimpleGrantedAuthority(authority));
```

For example:

```text
Roles.SYS_ADMIN -> ROLE_SYS_ADMIN
```

Although a role claim is included in the JWT, the active filter obtains
authorities from the user's current database record; it does not use
`getRolesFromJwtToken` to authorize the request. This means the role loaded from
the database is what the URL role check sees.

## 8. Authorization: deciding which paths a user can access

`SecurityConfig` has these rules:

| URL pattern | Access |
| --- | --- |
| `/error` | Public |
| `/api/auth/login` | Public |
| `/api/auth/register-user` | Public |
| `/api/auth/logout` | Public |
| `/` | Public |
| `/api/user/**` | Requires `ROLE_USER` |
| `/api/technical-worker/**` | Requires `ROLE_TECHNICAL_WORKER` |
| `/api/admin/**` | Requires `ROLE_SYS_ADMIN` |
| Any other request | Requires an authenticated user |

Spring's `hasRole("USER")` checks for the authority `ROLE_USER`; Spring adds the
`ROLE_` prefix. Do not pass `"ROLE_USER"` to `hasRole`.

Examples in this project:

- `GET /api/user/test` is protected by the USER rule in
  `Controllers/test.java`.
- `/api/admin/substations/**` is protected by the SYS_ADMIN rule and is served
  by `Controllers/SubstationController.java`.
- `GET /api/live` and `GET /api/demand` are not in a public matcher, so the
  final `.anyRequest().authenticated()` rule applies.
- `/api/auth/me` and `/api/auth/change-password` are also authenticated by the
  catch-all rule. They are not listed as public paths.
- There is no separate per-method role annotation in the controllers shown
  here; the current role checks are URL-pattern checks in `SecurityConfig`.

The frontend also has a route guard, but it is for user experience only. A
browser-side route guard is not authorization: backend security must remain the
actual access control.

## 9. Current-user endpoint and protected React routes

After login, `GET /api/auth/me` reads the authenticated `UserDetails` supplied
by Spring, looks up the user, and returns a limited response:

```json
{
  "id": 12,
  "name": "Avery Example",
  "email": "avery@example.com",
  "role": "USER"
}
```

This deliberately returns profile fields, not the password or JWT.

In `App.jsx`, `Protected` calls `apiCurrentUser()` when the protected app route
loads:

- If `/me` succeeds, it renders the dashboard/substation routes and provides
  the user through the router outlet context.
- If it fails, it renders the login route.
- While the request is pending, it shows “Checking your session…”.

This restores the UI after a page refresh without keeping the JWT in React
state or browser storage.

## 10. Changing the password

Request body type (`ChangePasswordRequestDTO`):

```json
{
  "currentPassword": "old-password",
  "newPassword": "new-password"
}
```

Endpoint:

```http
POST /api/auth/change-password
Content-Type: application/json
Cookie: jwt_token=<browser-managed>
```

The controller rejects missing values and identical current/new passwords.
`UserService.changePassword` verifies the current password with BCrypt, hashes
the new password, and saves the user. The success body is:

```text
Password changed successfully.
```

The current controller parameter is `UserPrincipal userPrincipal` without an
`@AuthenticationPrincipal` annotation, unlike the `/me` method. Do not assume
this parameter is populated from the authenticated security context in Spring;
the endpoint should be verified and may need that annotation.

Also, changing the stored password does not revoke already-issued JWT cookies.
The filter currently checks the token's subject and expiry, not a password
version or token revocation list.

## 11. Logout: removing the browser cookie

The frontend calls:

```http
POST /api/auth/logout
```

The backend sends a replacement `jwt_token` cookie with an empty value and
`Max-Age=0`, using the same path and cookie attributes, then returns:

```http
HTTP/1.1 204 No Content
```

The browser deletes its matching cookie. Since authentication is stateless,
this endpoint does not invalidate a JWT on the server. A copied token can
remain usable until its JWT expiry unless a revocation mechanism is added.

## 12. Try the flow locally

The frontend README documents running the React app on port `5173`; Vite proxies
`/api` to the Spring backend on port `5000`.

With the backend and frontend running, these `curl.exe` examples save the
browser-equivalent cookie to a local cookie jar:

```powershell
curl.exe -i -X POST http://localhost:5173/api/auth/register-user `
  -H "Content-Type: application/json" `
  -d '{"fullName":"Avery Example","email":"avery@example.com","password":"example-password"}'

curl.exe -i -c cookies.txt -X POST http://localhost:5173/api/auth/login `
  -H "Content-Type: application/json" `
  -d '{"email":"avery@example.com","password":"example-password"}'

curl.exe -i -b cookies.txt http://localhost:5173/api/auth/me

curl.exe -i -b cookies.txt -X POST http://localhost:5173/api/auth/logout
```

Expected results:

| Request | Expected result |
| --- | --- |
| Register new user | `201` and `User Registered Successfully` |
| Login with correct credentials | `200`, `Login Successful`, and `Set-Cookie` |
| Login with incorrect credentials | `401` and `Invalid credentials` |
| `/me` with valid cookie | `200` and the four-field user JSON |
| `/me` without a valid login | Rejected by Spring Security; exact error body/status is not customized in this project |
| Logout | `204` and a cookie deletion header |

Do not commit `cookies.txt`; it contains a usable session cookie until expiry.

## 13. Security configuration and deployment notes

These are important properties of the current code, especially before exposing
the service outside a local development environment:

1. **Keep the JWT secret out of source control.** `application.properties`
   currently has a literal `jwt.secret`. This guide intentionally does not
   reproduce its value. Supply a strong, private key through a deployment
   secret or environment-specific configuration, and rotate any key that has
   been exposed. All application instances validating the same tokens must use
   the same active key.
2. **Do not let public users choose their role.** Registration currently
   accepts a `Users` entity and preserves any provided non-null `roles` value.
   Force the public registration role to `USER`; provision privileged roles
   only through a trusted process.
3. **Plan CSRF protection for cookie authentication.** `SecurityConfig` disables
   CSRF, while browsers automatically attach cookies. `SameSite=Lax` helps in
   some cross-site scenarios but is not a complete CSRF design. Add and test an
   appropriate CSRF token strategy before production use.
4. **Use HTTPS and `Secure` cookies in production.** The cookie property
   `gridguard.auth.cookie-secure` defaults to `false` in `CookiesService`.
   Set it to `true` for HTTPS deployment.
5. **Configure CORS only if the UI and API are cross-origin.** No backend CORS
   configuration was found in the current source. Cross-origin cookie requests
   require an explicit allowed frontend origin, credentials support, and
   compatible cookie settings; do not combine credentialed requests with a
   wildcard origin. Local Vite proxy requests are same-origin from the
   browser's perspective.
6. **Use DTOs at public boundaries.** Registration currently binds the JPA
   `Users` entity directly. A dedicated request DTO and server-controlled
   fields reduce accidental exposure or mass assignment.
7. **Return safe errors.** Registration and login currently include exception
   text in a `500` body. Production APIs should log diagnostic details
   server-side and return a generic client response.
8. **Improve token revocation if required.** Logout currently deletes only the
   client cookie. For immediate revocation, add a server-checked mechanism such
   as token versioning or a revocation store, or use shorter-lived access
   tokens with a refresh-token design.
9. **Consider dependency injection for authentication.** The current login
   manually loads the user and invokes BCrypt. `SecurityConfig` has an
   `AuthenticationManager` method, but it is not annotated with `@Bean` and is
   not used by the current login endpoint. A typical Spring Security login
   flow can delegate credential verification to an `AuthenticationManager`.
10. **Review `JwtFilter` failure behavior.** It catches token-processing
    exceptions, prints a message to standard output, and continues the chain.
    Protected requests are still subject to the security rules, but production
    logging and authentication error handling should be deliberate and tested.

## 14. A practical mental model

Remember these four steps:

1. **Create account:** save the user with a BCrypt password hash.
2. **Log in:** check the password, sign a short-lived JWT, and set it in an
   HttpOnly cookie.
3. **Authenticate requests:** read the cookie, validate the JWT, load the
   user's current role, and populate Spring's `SecurityContext`.
4. **Authorize requests:** compare the populated `ROLE_*` authority with the
   URL's rule in `SecurityConfig`.

The cookie transports the proof of login; the JWT carries signed identity
claims; the security context represents the current request's authenticated
user; and the role rules decide which backend paths that user can access.
