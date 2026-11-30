# ERD của hồ sơ ứng tuyển và CV đính kèm

[Sơ đồ các bảng nền tảng](ERD.png) mô tả quan hệ của tin tuyển dụng và hồ sơ ứng tuyển. Quan hệ dưới đây bổ sung bảng CV của migration 002.

```mermaid
erDiagram
    tbl_applications ||--o| tbl_application_cvs : "đính kèm"
    tbl_applications {
        BIGINT id PK
        BIGINT job_id FK
        BIGINT student_id FK
    }
    tbl_application_cvs {
        BIGINT application_id PK, FK
        VARCHAR(255) file_name
        MEDIUMBLOB pdf_data
    }
```

Khóa chính `application_id` giới hạn mỗi đơn ở một file. MySQL dùng `MEDIUMBLOB` để chứa PDF đến 5 MiB. H2 dùng `BLOB`. Cả hai áp dụng `ON DELETE RESTRICT` cho khóa ngoại. Tên file dùng `VARCHAR(255)`.
