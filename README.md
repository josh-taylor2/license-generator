# License Generator Web App (Internship Project)

> ⚠️ This repo contains sanitized code snippets from a proprietary internal tool. The actual license encryption logic is excluded.

## Problem

Internal teams needed a web interface to create, search, and manage software license keys. The previous process was manual and error-prone.

## Solution

A full-stack web application with:
- Form-based license creation with dynamic field generation
- Upload existing .properties/.license files to prefill forms
- License search with real-time filtering, sorting, and customer lookup
- ETag-based HTTP caching for performance
- OAuth2/OIDC authentication (Okta)
- ECS Fargate deployment via Terraform
- Multi-stage CI/CD pipeline

## Architecture

```
┌──────────────────┐     ┌────────────────────┐     ┌─────────┐
│  Vanilla JS SPA  │────▶│  Spring Boot API   │────▶│ MongoDB │
│  (No framework)  │     │  (Java 21)         │     │         │
└──────────────────┘     └────────────────────┘     └─────────┘
                                  │
                           ┌──────┴──────┐
                           │    Okta     │
                           │   (OIDC)    │
                           └─────────────┘

Deployed on: ECS Fargate (via Terraform)
Behind: Internal ALB with TLS 1.3
CI/CD: GitLab → test → build → push → terraform apply
```

## My Contribution

I built everything except the core license encryption algorithm:
- **Backend:** REST controller with CRUD + search + ETag caching, MongoDB model, form prefill service, security config
- **Frontend:** Vanilla JS single-page application with client-side routing, dynamic form generation, file upload validation
- **Infrastructure:** Terraform for ECS Fargate, ALB, security groups, IAM roles, CloudWatch logging
- **Pipeline:** Multi-stage GitLab CI (test → version → package → build → push → deploy → bump)
- **Security:** Spring Security filter chain with OAuth2 login + JWT resource server

## Snippets

| File | What it shows |
|------|---------------|
| `snippets/LicenseController.java` | REST controller with ETag caching and structured errors |
| `snippets/LicenseRecord.java` | MongoDB document model |
| `snippets/SecurityConfig.java` | OAuth2/OIDC + JWT authentication |
| `snippets/FormPrefillService.java` | .properties parser with key normalization |
| `snippets/ecs-infrastructure.tf` | ECS Fargate + ALB Terraform |
| `snippets/app.js` | Vanilla JS SPA with routing and dynamic forms |
| `snippets/gitlab-ci.yml` | Multi-stage deployment pipeline |

## Tech Stack

Java 21 · Spring Boot · MongoDB · JavaScript · Terraform · AWS (ECS, ALB, IAM, SSM) · Docker · GitLab CI/CD · OAuth2/OIDC
