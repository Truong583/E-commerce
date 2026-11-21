# PROSTORE - FULLSTACK E-COMMERCE WITH DEVSECOPS

Dự án Thương mại điện tử Fullstack chuẩn kiến trúc Doanh nghiệp kết hợp DevSecOps:
- **Frontend**: Next.js 15 (App Router), React 19, TypeScript, Tailwind CSS, shadcn/ui
- **Backend**: Java 21, Spring Boot 3/4, Spring Data JPA, Hibernate, Actuator
- **Database**: PostgreSQL
- **DevOps / Infra**: Docker Multi-stage, Docker Compose, Nginx Reverse Proxy, DevSecOps Non-root container

---

## Cấu trúc thư mục (Chuẩn PROJECT_STANDARD.md)

```
E-commerce/
├── frontend/             # Next.js 15 App Router Frontend
├── backend/              # Spring Boot Java 21 Backend APIs
├── database/migrations/  # SQL Migrations
├── infra/
│   ├── nginx/            # Nginx reverse proxy configuration
│   └── compose/          # docker-compose.yml & environment files
├── scripts/              # Automation & deployment scripts
├── docs/                 # Kiến trúc, ERD, API specs, incidents
├── .github/workflows/    # CI/CD Workflows
├── AI_USAGE.md           # Nhật ký sử dụng AI
└── PROJECT_STANDARD.md   # Quy chuẩn bắt buộc của dự án
```

