CREATE TABLE users (
  id           BIGSERIAL PRIMARY KEY,
  subject      VARCHAR(100) NOT NULL UNIQUE,            -- Cognito "sub" (or local user name)
  display_name VARCHAR(60)  NOT NULL,
  created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE questions (
  id             BIGSERIAL PRIMARY KEY,
  kind           VARCHAR(8)  NOT NULL CHECK (kind IN ('SINGLE','MULTI','OPEN')),
  category       VARCHAR(16) NOT NULL CHECK (category IN ('MCQ','SCENARIO','OUTPUT','PSEUDOCODE','DEBUGGING','PROMPT','SYSTEM_DESIGN','SQL','ALGORITHM')),
  topic          VARCHAR(60) NOT NULL,
  difficulty     VARCHAR(12) NOT NULL CHECK (difficulty IN ('BEGINNER','EASY','MEDIUM','HARD','ADVANCED')),
  prompt         VARCHAR(4000) NOT NULL,
  explanation    VARCHAR(4000) NOT NULL DEFAULT '',
  hint           VARCHAR(1000) NOT NULL DEFAULT '',
  classification VARCHAR(20) NOT NULL DEFAULT 'ORIGINAL'
                 CHECK (classification IN ('VERIFIED_PYQ','CANDIDATE_REPORTED','PYQ_INSPIRED','ORIGINAL')),
  source_url     VARCHAR(500),
  source_year    INT CHECK (source_year BETWEEN 1990 AND 2100),
  practice       BOOLEAN NOT NULL DEFAULT FALSE,
  CONSTRAINT sourced_questions_need_url CHECK (
    classification NOT IN ('VERIFIED_PYQ','CANDIDATE_REPORTED') OR coalesce(source_url,'') ~ '^https?://')
);
CREATE INDEX idx_questions_filter ON questions(topic, difficulty) WHERE practice;

CREATE TABLE answer_options (
  id          BIGSERIAL PRIMARY KEY,
  question_id BIGINT NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
  body        VARCHAR(1000) NOT NULL,
  correct     BOOLEAN NOT NULL,
  position    INT NOT NULL
);
CREATE INDEX idx_options_question ON answer_options(question_id, position);

-- Quizzes and mock tests share these tables; "kind" tells them apart.
CREATE TABLE assessments (
  id               BIGSERIAL PRIMARY KEY,
  kind             VARCHAR(4)  NOT NULL CHECK (kind IN ('QUIZ','MOCK')),
  title            VARCHAR(160) NOT NULL,
  description      VARCHAR(2000) NOT NULL DEFAULT '',
  area             VARCHAR(10) NOT NULL DEFAULT 'GENERAL' CHECK (area IN ('GENERAL','CAPGEMINI')),
  difficulty       VARCHAR(12) NOT NULL DEFAULT 'BEGINNER',
  lesson_id        BIGINT REFERENCES lessons(id) ON DELETE CASCADE,
  status           VARCHAR(12) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED')),
  duration_minutes INT CHECK (duration_minutes BETWEEN 1 AND 600),
  marks_per_question NUMERIC(5,2) NOT NULL DEFAULT 1 CHECK (marks_per_question > 0),
  negative_marks   NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (negative_marks >= 0),
  pass_percent     INT NOT NULL DEFAULT 60 CHECK (pass_percent BETWEEN 0 AND 100),
  randomize        BOOLEAN NOT NULL DEFAULT TRUE,
  starts_at        TIMESTAMPTZ,
  ends_at          TIMESTAMPTZ,
  CHECK (kind <> 'MOCK' OR duration_minutes IS NOT NULL)
);
CREATE INDEX idx_assessments_list ON assessments(kind, area, status);
CREATE INDEX idx_assessments_lesson ON assessments(lesson_id);

CREATE TABLE assessment_sections (
  id            BIGSERIAL PRIMARY KEY,
  assessment_id BIGINT NOT NULL REFERENCES assessments(id) ON DELETE CASCADE,
  title         VARCHAR(100) NOT NULL,
  position      INT NOT NULL
);
CREATE TABLE assessment_questions (
  section_id  BIGINT NOT NULL REFERENCES assessment_sections(id) ON DELETE CASCADE,
  question_id BIGINT NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
  position    INT NOT NULL,
  PRIMARY KEY (section_id, question_id)
);

CREATE TABLE attempts (
  id            UUID PRIMARY KEY,
  assessment_id BIGINT NOT NULL REFERENCES assessments(id) ON DELETE CASCADE,
  user_id       BIGINT REFERENCES users(id) ON DELETE CASCADE,   -- null = guest
  started_at    TIMESTAMPTZ NOT NULL,
  deadline      TIMESTAMPTZ,
  submitted_at  TIMESTAMPTZ,
  score         NUMERIC(8,2),
  max_score     NUMERIC(8,2),
  percent       INT,
  passed        BOOLEAN
);
CREATE INDEX idx_attempts_user ON attempts(user_id, started_at DESC);
CREATE INDEX idx_attempts_open ON attempts(deadline) WHERE submitted_at IS NULL;

CREATE TABLE attempt_questions (
  attempt_id    UUID NOT NULL REFERENCES attempts(id) ON DELETE CASCADE,
  question_id   BIGINT NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
  section_title VARCHAR(100) NOT NULL,
  position      INT NOT NULL,
  selected      VARCHAR(200) NOT NULL DEFAULT '',   -- option ids, comma separated
  marked        BOOLEAN NOT NULL DEFAULT FALSE,
  locked        BOOLEAN NOT NULL DEFAULT FALSE,     -- true once instant feedback was shown
  correct       BOOLEAN,
  PRIMARY KEY (attempt_id, question_id)
);

CREATE TABLE flashcard_decks (
  id        BIGSERIAL PRIMARY KEY,
  title     VARCHAR(160) NOT NULL,
  topic     VARCHAR(60) NOT NULL DEFAULT 'General',
  lesson_id BIGINT REFERENCES lessons(id) ON DELETE CASCADE,
  status    VARCHAR(12) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED'))
);
CREATE TABLE flashcards (
  id         BIGSERIAL PRIMARY KEY,
  deck_id    BIGINT NOT NULL REFERENCES flashcard_decks(id) ON DELETE CASCADE,
  front      VARCHAR(1000) NOT NULL,
  back       VARCHAR(2000) NOT NULL,
  topic      VARCHAR(60) NOT NULL DEFAULT 'General',
  difficulty VARCHAR(12) NOT NULL DEFAULT 'BEGINNER' CHECK (difficulty IN ('BEGINNER','EASY','MEDIUM','HARD','ADVANCED')),
  position   INT NOT NULL DEFAULT 0
);
CREATE INDEX idx_flashcards_deck ON flashcards(deck_id, position);
CREATE TABLE flashcard_reviews (
  user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  card_id     BIGINT NOT NULL REFERENCES flashcards(id) ON DELETE CASCADE,
  box         INT NOT NULL,
  due_date    DATE NOT NULL,
  reviews     INT NOT NULL DEFAULT 1,
  reviewed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, card_id)
);

CREATE TABLE enrollments (
  user_id   BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  course_id BIGINT NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
  PRIMARY KEY (user_id, course_id)
);
CREATE TABLE bookmarks (
  user_id   BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  lesson_id BIGINT NOT NULL REFERENCES lessons(id) ON DELETE CASCADE,
  PRIMARY KEY (user_id, lesson_id)
);
CREATE TABLE lesson_progress (
  user_id      BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  lesson_id    BIGINT NOT NULL REFERENCES lessons(id) ON DELETE CASCADE,
  completed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, lesson_id)
);
-- XP ledger and history: each thing earns XP once.
CREATE TABLE activity (
  id         BIGSERIAL PRIMARY KEY,
  user_id    BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  kind       VARCHAR(12) NOT NULL CHECK (kind IN ('LESSON','QUIZ','MOCK','CHALLENGE','LEVEL')),
  ref_id     BIGINT NOT NULL,
  xp         INT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (user_id, kind, ref_id)
);
CREATE TABLE activity_days (
  user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  day     DATE NOT NULL,
  PRIMARY KEY (user_id, day)
);
CREATE TABLE achievements (
  code      VARCHAR(30) PRIMARY KEY,
  title     VARCHAR(60) NOT NULL,
  metric    VARCHAR(12) NOT NULL CHECK (metric IN ('XP','STREAK','LESSON','QUIZ','CHALLENGE','LEVEL')),
  threshold INT NOT NULL
);
CREATE TABLE user_achievements (
  user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  code    VARCHAR(30) NOT NULL REFERENCES achievements(code),
  PRIMARY KEY (user_id, code)
);
INSERT INTO achievements VALUES
 ('first-lesson','First lesson','LESSON',1), ('ten-lessons','Ten lessons','LESSON',10),
 ('first-quiz','Quiz passed','QUIZ',1), ('first-code','First accepted solution','CHALLENGE',1),
 ('level-up','Level cleared','LEVEL',1), ('streak-3','Three day streak','STREAK',3),
 ('streak-7','Seven day streak','STREAK',7), ('xp-500','500 XP','XP',500);
