CREATE TABLE levels (
  id            BIGSERIAL PRIMARY KEY,
  number        INT NOT NULL UNIQUE CHECK (number >= 0),        -- no upper limit
  title         VARCHAR(160) NOT NULL,
  theory        TEXT NOT NULL DEFAULT '',
  lesson_id     BIGINT REFERENCES lessons(id) ON DELETE SET NULL,      -- video and visualizer
  assessment_id BIGINT REFERENCES assessments(id) ON DELETE SET NULL,  -- level quiz
  pass_percent  INT NOT NULL DEFAULT 60 CHECK (pass_percent BETWEEN 0 AND 100),
  xp_reward     INT NOT NULL DEFAULT 100 CHECK (xp_reward >= 0),
  status        VARCHAR(12) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED'))
);
CREATE TABLE level_progress (
  user_id  BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  level_id BIGINT NOT NULL REFERENCES levels(id) ON DELETE CASCADE,
  stars    INT NOT NULL CHECK (stars BETWEEN 1 AND 3),
  PRIMARY KEY (user_id, level_id)
);

CREATE TABLE challenges (
  id             BIGSERIAL PRIMARY KEY,
  level_id       BIGINT REFERENCES levels(id) ON DELETE SET NULL,
  title          VARCHAR(160) NOT NULL,
  statement      TEXT NOT NULL,
  input_format   VARCHAR(2000) NOT NULL DEFAULT '',
  output_format  VARCHAR(2000) NOT NULL DEFAULT '',
  constraints    VARCHAR(2000) NOT NULL DEFAULT '',
  explanation    VARCHAR(4000) NOT NULL DEFAULT '',
  hints          VARCHAR(2000) NOT NULL DEFAULT '',
  solution       TEXT NOT NULL DEFAULT '',
  difficulty     VARCHAR(12) NOT NULL CHECK (difficulty IN ('BEGINNER','EASY','MEDIUM','HARD','ADVANCED')),
  topic          VARCHAR(60) NOT NULL,
  classification VARCHAR(20) NOT NULL DEFAULT 'ORIGINAL'
                 CHECK (classification IN ('VERIFIED_PYQ','CANDIDATE_REPORTED','PYQ_INSPIRED','ORIGINAL')),
  source_url     VARCHAR(500),
  source_year    INT,
  time_limit_ms  INT NOT NULL DEFAULT 2000 CHECK (time_limit_ms BETWEEN 100 AND 10000),
  status         VARCHAR(12) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED')),
  CONSTRAINT sourced_challenges_need_url CHECK (
    classification NOT IN ('VERIFIED_PYQ','CANDIDATE_REPORTED') OR coalesce(source_url,'') ~ '^https?://')
);
CREATE INDEX idx_challenges_level ON challenges(level_id, status);

CREATE TABLE test_cases (
  id           BIGSERIAL PRIMARY KEY,
  challenge_id BIGINT NOT NULL REFERENCES challenges(id) ON DELETE CASCADE,
  input        TEXT NOT NULL,
  expected     TEXT NOT NULL,
  sample       BOOLEAN NOT NULL DEFAULT FALSE,
  position     INT NOT NULL
);
CREATE INDEX idx_tests_challenge ON test_cases(challenge_id, position);

CREATE TABLE submissions (
  id           BIGSERIAL PRIMARY KEY,
  user_id      BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  challenge_id BIGINT NOT NULL REFERENCES challenges(id) ON DELETE CASCADE,
  language     VARCHAR(6) NOT NULL CHECK (language IN ('java','python')),
  source       TEXT NOT NULL,
  verdict      VARCHAR(20) NOT NULL,
  passed       INT NOT NULL,
  total        INT NOT NULL,
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_submissions_user ON submissions(user_id, challenge_id, created_at DESC);

CREATE VIEW public_lessons AS
  SELECT l.id, l.title, l.publish_date, m.course_id FROM lessons l
  JOIN modules m ON m.id = l.module_id JOIN courses c ON c.id = m.course_id
  WHERE l.status = 'PUBLISHED' AND c.status = 'PUBLISHED';
