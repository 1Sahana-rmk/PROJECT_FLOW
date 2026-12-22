\# ProjectFlow – Authentication and Authorization Testing



\## 1. Overview



This document records the authentication and authorization tests performed on the ProjectFlow Spring Boot backend.



\*\*Backend:\*\* Spring Boot  

\*\*Authentication:\*\* JWT (JSON Web Token)  

\*\*Password Security:\*\* BCrypt  

\*\*Authorization:\*\* Role-Based Access Control (RBAC)  

\*\*Database:\*\* PostgreSQL  



\## 2. Security Testing Results



| Test Case | Expected Result | Actual Result | Status |

|---|---|---|---|

| Backend startup | Application running | Running | PASSED |

| Health endpoint | HTTP 200 | HTTP 200 | PASSED |

| User registration | Successful registration | Successful | PASSED |

| User login | Successful login | Successful | PASSED |

| JWT authentication | Valid token accepted | HTTP 200 | PASSED |

| USER accessing ADMIN endpoint | HTTP 403 | HTTP 403 | PASSED |

| Unauthenticated access | HTTP 401 | HTTP 401 | PASSED |

| Invalid JWT access | HTTP 401 | HTTP 401 | PASSED |

| ADMIN accessing ADMIN endpoint | Access granted | Authorized | PASSED |



\## 3. Security Features Verified



\### 3.1 Authentication

Users can register and log in using their credentials.



\### 3.2 Password Security

Passwords are stored using BCrypt hashing rather than plain text.



\### 3.3 JWT Authentication

The backend validates JWT tokens to identify authenticated users.



\### 3.4 Role-Based Authorization

The application restricts administrative endpoints to users with the ADMIN role.



\### 3.5 Stateless Security

Spring Security uses stateless session management.



\## 4. HTTP Status Code Verification



\- 200 – Request successful.

\- 401 – Authentication required or invalid.

\- 403 – Authenticated user does not have sufficient permissions.



\## 5. Pending Security Tests



The following tests have not yet been verified:



\- Duplicate email registration.

\- Incorrect password login.

\- Expired JWT handling.

\- Authorization checks across all project APIs.



\## 6. Conclusion



The initial authentication and authorization testing of ProjectFlow was successful. User authentication, JWT validation, and role-based access control behaved as expected in the tested scenarios.

