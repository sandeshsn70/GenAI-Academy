-- Phase 1: publishing spine. Later phases add their own migrations; never edit an applied one.
CREATE TABLE courses (
  id          BIGSERIAL PRIMARY KEY,
  slug        VARCHAR(120) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
  title       VARCHAR(160) NOT NULL,
  description VARCHAR(2000) NOT NULL DEFAULT '',
  status      VARCHAR(12)  NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED')),
  position    INT          NOT NULL DEFAULT 0,
  created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_courses_status_position ON courses(status, position);

CREATE TABLE modules (
  id        BIGSERIAL PRIMARY KEY,
  course_id BIGINT NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
  title     VARCHAR(160) NOT NULL,
  position  INT NOT NULL DEFAULT 0
);
CREATE INDEX idx_modules_course ON modules(course_id, position);

CREATE TABLE lessons (
  id               BIGSERIAL PRIMARY KEY,
  module_id        BIGINT NOT NULL REFERENCES modules(id) ON DELETE CASCADE,
  title            VARCHAR(160) NOT NULL,
  description      VARCHAR(2000) NOT NULL DEFAULT '',
  lesson_number    INT NOT NULL CHECK (lesson_number >= 0),
  difficulty       VARCHAR(12) NOT NULL CHECK (difficulty IN ('BEGINNER','EASY','MEDIUM','HARD','ADVANCED')),
  duration_minutes INT NOT NULL CHECK (duration_minutes BETWEEN 1 AND 1000),
  youtube_id       VARCHAR(11),
  theory           TEXT NOT NULL DEFAULT '',
  code_examples    TEXT NOT NULL DEFAULT '',
  ref_links        TEXT NOT NULL DEFAULT '',
  publish_date     DATE,
  status           VARCHAR(12) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED'))
);
CREATE INDEX idx_lessons_module ON lessons(module_id, lesson_number);
CREATE INDEX idx_lessons_latest ON lessons(publish_date DESC, id DESC) WHERE status = 'PUBLISHED';

CREATE TABLE lesson_assets (
  id            UUID PRIMARY KEY,
  lesson_id     BIGINT NOT NULL UNIQUE REFERENCES lessons(id) ON DELETE CASCADE,
  original_name VARCHAR(255) NOT NULL,
  storage_key   VARCHAR(255) NOT NULL,
  size_bytes    BIGINT NOT NULL,
  uploaded_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
