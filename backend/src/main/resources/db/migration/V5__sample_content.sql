-- Sample content. Every question and challenge here is original practice material written for this project.
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','MCQ','Generative AI','BEGINNER','What does a generative AI model mainly do?','Generative models produce new text, images, audio or code based on patterns learned in training.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('Creates new content learned from patterns in data',TRUE,0),
  ('Only stores and retrieves database rows',FALSE,1),
  ('Compresses files to save disk space',FALSE,2),
  ('Blocks network attacks',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','MCQ','LLMs','BEGINNER','What is a token in a large language model?','Text is split into tokens, which are often parts of words.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('A unit of text such as a word or part of a word',TRUE,0),
  ('A password for the model',FALSE,1),
  ('One full paragraph',FALSE,2),
  ('A GPU memory chip',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','MCQ','Prompt engineering','BEGINNER','What is a prompt?','A prompt is what you send the model to guide its output.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('The input or instruction given to the model',TRUE,0),
  ('The model''s training hardware',FALSE,1),
  ('The final weights file',FALSE,2),
  ('A network protocol',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','MCQ','Hallucinations','BEGINNER','What is a hallucination in this context?','Fluent output is not proof of correctness.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('A confident answer that is false or unsupported',TRUE,0),
  ('A crash caused by low memory',FALSE,1),
  ('A very slow response',FALSE,2),
  ('An answer in another language',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','MCQ','LLMs','BEGINNER','What does the temperature setting mainly control?','Higher temperature gives more varied output; lower gives more predictable output.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('How random the choice of next token is',TRUE,0),
  ('The size of the context window',FALSE,1),
  ('The number of training epochs',FALSE,2),
  ('The heat of the server',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','MCQ','Embeddings','BEGINNER','What is an embedding?','Items with similar meaning tend to have vectors that are close together.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('A list of numbers representing the meaning of an item',TRUE,0),
  ('An HTML tag for videos',FALSE,1),
  ('A compressed copy of a model',FALSE,2),
  ('A type of database backup',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','MCQ','RAG','BEGINNER','What does RAG stand for?','RAG retrieves relevant documents and gives them to the model as context.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('Retrieval-Augmented Generation',TRUE,0),
  ('Random Answer Generator',FALSE,1),
  ('Recurrent Attention Graph',FALSE,2),
  ('Rapid AI Gateway',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','MCQ','Transformers','BEGINNER','Which architecture introduced self-attention as its core and underlies most modern LLMs?','The Transformer was introduced in the 2017 paper Attention Is All You Need.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('Transformer',TRUE,0),
  ('Decision tree',FALSE,1),
  ('K-means',FALSE,2),
  ('Naive Bayes',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','MCQ','LLMs','BEGINNER','What is the context window?','Input and output tokens share this limit.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('The amount of text, in tokens, the model can consider at once',TRUE,0),
  ('The browser window showing the chat',FALSE,1),
  ('The time allowed for training',FALSE,2),
  ('The list of allowed users',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','MCQ','Prompt engineering','BEGINNER','Which change usually makes a prompt more effective?','Specific instructions reduce guesswork.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('Stating the task, audience and desired format clearly',TRUE,0),
  ('Making it as short as possible',FALSE,1),
  ('Writing it only in capital letters',FALSE,2),
  ('Removing all examples',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','SCENARIO','RAG','BEGINNER','A support bot must answer from your company''s latest policy documents. What fits best?','Retrieval keeps answers tied to current documents without retraining.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('Retrieve relevant policy passages and give them to the model',TRUE,0),
  ('Raise the temperature',FALSE,1),
  ('Use a longer system greeting',FALSE,2),
  ('Train a new model from scratch every day',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','SCENARIO','Hallucinations','BEGINNER','An assistant cites a research paper that does not exist. What should you do first?','Models can invent plausible citations.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('Verify claims against real sources before using them',TRUE,0),
  ('Trust it because the citation looks complete',FALSE,1),
  ('Ask the same question and accept the second answer',FALSE,2),
  ('Increase the output length',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','SCENARIO','AI literacy','BEGINNER','A colleague wants to paste customer records into a public AI tool. What is the right response?','Personal and confidential data needs approved handling.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('Stop and use only an approved tool, removing personal data',TRUE,0),
  ('Allow it if the file is small',FALSE,1),
  ('Allow it if the chat is deleted afterwards',FALSE,2),
  ('Rename the file first',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','SCENARIO','AI literacy','BEGINNER','A hiring model trained on past decisions favours one group. What is the most likely cause?','Models learn patterns in data, including unfair ones.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('Bias present in the training data',TRUE,0),
  ('Too little disk space',FALSE,1),
  ('A slow network',FALSE,2),
  ('The use of Python',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','SCENARIO','Machine learning','BEGINNER','Which task is supervised learning?','Supervised learning trains on inputs paired with known outputs.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('Predicting house price from labelled past sales',TRUE,0),
  ('Grouping customers with no labels',FALSE,1),
  ('Compressing an image',FALSE,2),
  ('Sorting a list',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','SCENARIO','Machine learning','BEGINNER','A model scores 99% on training data and 60% on new data. What is this?','It has memorised the training data and generalises poorly.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('Overfitting',TRUE,0),
  ('Underfitting',FALSE,1),
  ('Normalisation',FALSE,2),
  ('Tokenisation',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','SCENARIO','AI agents','BEGINNER','What separates an AI agent from a single chat reply?','Agents loop: decide, act with a tool, observe, repeat.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('It can plan steps and use tools to act toward a goal',TRUE,0),
  ('It never makes mistakes',FALSE,1),
  ('It needs no instructions',FALSE,2),
  ('It runs without a model',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','SCENARIO','AI-assisted coding','BEGINNER','AI-generated code passes your one test. What should you do before merging?','You remain responsible for code you merge.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('Review it and test edge cases and security',TRUE,0),
  ('Merge it immediately',FALSE,1),
  ('Delete the test',FALSE,2),
  ('Ask the tool whether it is correct and merge',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','SCENARIO','Embeddings','BEGINNER','Two sentences have embeddings with cosine similarity close to 1. What does that suggest?','Cosine similarity compares vector direction.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('They are likely similar in meaning',TRUE,0),
  ('They are exactly the same length',FALSE,1),
  ('One is a translation error',FALSE,2),
  ('They share no words at all',FALSE,3)) AS v(body,correct,pos);
WITH nq AS (INSERT INTO questions (kind,category,topic,difficulty,prompt,explanation,practice) VALUES
 ('SINGLE','SCENARIO','Prompt engineering','BEGINNER','Why give two or three worked examples in a prompt?','This is few-shot prompting; it changes the input, not the weights.',TRUE) RETURNING id)
INSERT INTO answer_options (question_id,body,correct,position) SELECT nq.id,v.body,v.correct,v.pos FROM nq, (VALUES
  ('To show the pattern and format you expect',TRUE,0),
  ('To permanently retrain the model',FALSE,1),
  ('To increase the context window',FALSE,2),
  ('To guarantee factual accuracy',FALSE,3)) AS v(body,correct,pos);
INSERT INTO assessments (kind,title,description,area,duration_minutes,negative_marks,status) VALUES ('QUIZ','GenAI beginner quiz','Original practice questions.','GENERAL',NULL,0,'PUBLISHED');
INSERT INTO assessment_sections (assessment_id,title,position) SELECT id,'Questions',1 FROM assessments WHERE title='GenAI beginner quiz';
INSERT INTO assessment_questions (section_id,question_id,position)
 SELECT s.id,qs.id,v.pos FROM (VALUES ('What does a generative AI model mainly do?',0),('What is a token in a large language model?',1),('What is a prompt?',2),('What is a hallucination in this context?',3),('What does the temperature setting mainly control?',4),('What is an embedding?',5),('What does RAG stand for?',6),('Which architecture introduced self-attention as its core and underlies most modern LLMs?',7),('What is the context window?',8),('Which change usually makes a prompt more effective?',9)) AS v(prompt,pos)
 JOIN questions qs ON qs.prompt=v.prompt, assessment_sections s JOIN assessments a ON a.id=s.assessment_id WHERE a.title='GenAI beginner quiz';
INSERT INTO assessments (kind,title,description,area,duration_minutes,negative_marks,status) VALUES ('QUIZ','AI literacy practice (Capgemini style, original)','Original practice questions.','CAPGEMINI',NULL,0,'PUBLISHED');
INSERT INTO assessment_sections (assessment_id,title,position) SELECT id,'Questions',1 FROM assessments WHERE title='AI literacy practice (Capgemini style, original)';
INSERT INTO assessment_questions (section_id,question_id,position)
 SELECT s.id,qs.id,v.pos FROM (VALUES ('A support bot must answer from your company''s latest policy documents. What fits best?',0),('An assistant cites a research paper that does not exist. What should you do first?',1),('A colleague wants to paste customer records into a public AI tool. What is the right response?',2),('A hiring model trained on past decisions favours one group. What is the most likely cause?',3),('Which task is supervised learning?',4),('A model scores 99% on training data and 60% on new data. What is this?',5),('What separates an AI agent from a single chat reply?',6),('AI-generated code passes your one test. What should you do before merging?',7),('Two sentences have embeddings with cosine similarity close to 1. What does that suggest?',8),('Why give two or three worked examples in a prompt?',9)) AS v(prompt,pos)
 JOIN questions qs ON qs.prompt=v.prompt, assessment_sections s JOIN assessments a ON a.id=s.assessment_id WHERE a.title='AI literacy practice (Capgemini style, original)';
INSERT INTO assessments (kind,title,description,area,duration_minutes,negative_marks,status) VALUES ('MOCK','AI literacy mock test 1 (original)','Original practice questions.','CAPGEMINI',15,0.25,'PUBLISHED');
INSERT INTO assessment_sections (assessment_id,title,position) SELECT id,'Questions',1 FROM assessments WHERE title='AI literacy mock test 1 (original)';
INSERT INTO assessment_questions (section_id,question_id,position)
 SELECT s.id,qs.id,v.pos FROM (VALUES ('A support bot must answer from your company''s latest policy documents. What fits best?',0),('An assistant cites a research paper that does not exist. What should you do first?',1),('A colleague wants to paste customer records into a public AI tool. What is the right response?',2),('A hiring model trained on past decisions favours one group. What is the most likely cause?',3),('Which task is supervised learning?',4),('A model scores 99% on training data and 60% on new data. What is this?',5),('What separates an AI agent from a single chat reply?',6),('AI-generated code passes your one test. What should you do before merging?',7),('Two sentences have embeddings with cosine similarity close to 1. What does that suggest?',8),('Why give two or three worked examples in a prompt?',9),('What does a generative AI model mainly do?',10),('What is a token in a large language model?',11),('What is a prompt?',12),('What is a hallucination in this context?',13),('What does the temperature setting mainly control?',14)) AS v(prompt,pos)
 JOIN questions qs ON qs.prompt=v.prompt, assessment_sections s JOIN assessments a ON a.id=s.assessment_id WHERE a.title='AI literacy mock test 1 (original)';
INSERT INTO assessments (kind,title,description,area,duration_minutes,negative_marks,status) VALUES ('QUIZ','Level 0 quiz','Original practice questions.','GENERAL',NULL,0,'PUBLISHED');
INSERT INTO assessment_sections (assessment_id,title,position) SELECT id,'Questions',1 FROM assessments WHERE title='Level 0 quiz';
INSERT INTO assessment_questions (section_id,question_id,position)
 SELECT s.id,qs.id,v.pos FROM (VALUES ('A hiring model trained on past decisions favours one group. What is the most likely cause?',0),('Which task is supervised learning?',1),('A model scores 99% on training data and 60% on new data. What is this?',2),('What does a generative AI model mainly do?',3)) AS v(prompt,pos)
 JOIN questions qs ON qs.prompt=v.prompt, assessment_sections s JOIN assessments a ON a.id=s.assessment_id WHERE a.title='Level 0 quiz';
INSERT INTO levels (number,title,theory,assessment_id,status) SELECT 0,'AI Fundamentals','## AI fundamentals
AI systems learn patterns from **data** to make predictions or decisions.

- Supervised learning uses labelled examples.
- Test on data the model has not seen.',id,'PUBLISHED' FROM assessments WHERE title='Level 0 quiz';
INSERT INTO assessments (kind,title,description,area,duration_minutes,negative_marks,status) VALUES ('QUIZ','Level 1 quiz','Original practice questions.','GENERAL',NULL,0,'PUBLISHED');
INSERT INTO assessment_sections (assessment_id,title,position) SELECT id,'Questions',1 FROM assessments WHERE title='Level 1 quiz';
INSERT INTO assessment_questions (section_id,question_id,position)
 SELECT s.id,qs.id,v.pos FROM (VALUES ('What does a generative AI model mainly do?',0),('What is a token in a large language model?',1),('What is a hallucination in this context?',2),('What is an embedding?',3)) AS v(prompt,pos)
 JOIN questions qs ON qs.prompt=v.prompt, assessment_sections s JOIN assessments a ON a.id=s.assessment_id WHERE a.title='Level 1 quiz';
INSERT INTO levels (number,title,theory,assessment_id,status) SELECT 1,'Generative AI Basics','## Generative AI
Generative models create new content.

- A language model predicts the next **token**.
- Fluent output can still be wrong.',id,'PUBLISHED' FROM assessments WHERE title='Level 1 quiz';
INSERT INTO assessments (kind,title,description,area,duration_minutes,negative_marks,status) VALUES ('QUIZ','Level 2 quiz','Original practice questions.','GENERAL',NULL,0,'PUBLISHED');
INSERT INTO assessment_sections (assessment_id,title,position) SELECT id,'Questions',1 FROM assessments WHERE title='Level 2 quiz';
INSERT INTO assessment_questions (section_id,question_id,position)
 SELECT s.id,qs.id,v.pos FROM (VALUES ('What is a prompt?',0),('Which change usually makes a prompt more effective?',1),('Why give two or three worked examples in a prompt?',2),('AI-generated code passes your one test. What should you do before merging?',3)) AS v(prompt,pos)
 JOIN questions qs ON qs.prompt=v.prompt, assessment_sections s JOIN assessments a ON a.id=s.assessment_id WHERE a.title='Level 2 quiz';
INSERT INTO levels (number,title,theory,assessment_id,status) SELECT 2,'Prompt Engineering','## Prompt engineering
Say what you want clearly.

- Give the task, audience and format.
- Add one or two examples when format matters.',id,'PUBLISHED' FROM assessments WHERE title='Level 2 quiz';
INSERT INTO assessments (kind,title,description,area,duration_minutes,negative_marks,status) VALUES ('QUIZ','Level 3 quiz','Original practice questions.','GENERAL',NULL,0,'PUBLISHED');
INSERT INTO assessment_sections (assessment_id,title,position) SELECT id,'Questions',1 FROM assessments WHERE title='Level 3 quiz';
INSERT INTO assessment_questions (section_id,question_id,position)
 SELECT s.id,qs.id,v.pos FROM (VALUES ('What does the temperature setting mainly control?',0),('Which architecture introduced self-attention as its core and underlies most modern LLMs?',1),('What is the context window?',2),('What is a token in a large language model?',3)) AS v(prompt,pos)
 JOIN questions qs ON qs.prompt=v.prompt, assessment_sections s JOIN assessments a ON a.id=s.assessment_id WHERE a.title='Level 3 quiz';
INSERT INTO levels (number,title,theory,assessment_id,status) SELECT 3,'LLM Fundamentals','## LLM fundamentals
Transformers use **self-attention** to relate tokens.

- The context window limits what the model sees.
- Temperature controls randomness.',id,'PUBLISHED' FROM assessments WHERE title='Level 3 quiz';
INSERT INTO challenges (level_id,title,statement,input_format,output_format,constraints,hints,solution,difficulty,topic,status)
 SELECT id,'Total tokens','Each request used some tokens. Print the total.','First line n. Second line n integers.','One integer.','1 <= n <= 1000, each value up to 10^9','Use a 64-bit type in Java.','input()
print(sum(map(int,input().split())))','BEGINNER','Basics','PUBLISHED' FROM levels WHERE number=0;
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'3
10 20 30','60',TRUE,0 FROM challenges WHERE title='Total tokens';
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'1
7','7',FALSE,1 FROM challenges WHERE title='Total tokens';
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'4
1000000000 1000000000 1000000000 1000000000','4000000000',FALSE,2 FROM challenges WHERE title='Total tokens';
INSERT INTO challenges (level_id,title,statement,input_format,output_format,constraints,hints,solution,difficulty,topic,status)
 SELECT id,'Most frequent word','Print the word that appears most often, ignoring case. On a tie print the alphabetically smallest, in lower case.','One line of words separated by spaces.','One word.','1 to 10000 words, letters only','Count in a map.','w=input().lower().split()
from collections import Counter
c=Counter(w)
print(min(c,key=lambda k:(-c[k],k)))','EASY','Text processing','PUBLISHED' FROM levels WHERE number=1;
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'the model reads the prompt','the',TRUE,0 FROM challenges WHERE title='Most frequent word';
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'b a B a','a',FALSE,1 FROM challenges WHERE title='Most frequent word';
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'AI','ai',FALSE,2 FROM challenges WHERE title='Most frequent word';
INSERT INTO challenges (level_id,title,statement,input_format,output_format,constraints,hints,solution,difficulty,topic,status)
 SELECT id,'Fill the prompt template','Replace every {name} in the template with the given name and every {task} with the given task.','Line 1 the template, line 2 the name, line 3 the task.','The filled template.','Each line is at most 200 characters; name and task contain no braces','A plain string replace is enough.','t=input();n=input();k=input()
print(t.replace(''{name}'',n).replace(''{task}'',k))','EASY','Prompt engineering','PUBLISHED' FROM levels WHERE number=2;
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'Hi {name}, please {task}.
Asha
summarise this','Hi Asha, please summarise this.',TRUE,0 FROM challenges WHERE title='Fill the prompt template';
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'{task} {task}
x
go','go go',FALSE,1 FROM challenges WHERE title='Fill the prompt template';
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'No placeholders
a
b','No placeholders',FALSE,2 FROM challenges WHERE title='Fill the prompt template';
INSERT INTO challenges (level_id,title,statement,input_format,output_format,constraints,hints,solution,difficulty,topic,status)
 SELECT id,'Fit the context window','Given message sizes in tokens, find the longest run of consecutive messages whose total is at most k. Print its length.','Line 1: n and k. Line 2: n positive integers.','One integer.','1 <= n <= 100000, 1 <= k <= 10^12','All values are positive, so a sliding window works.','n,k=map(int,input().split())
a=list(map(int,input().split()))
l=s=b=0
for r,x in enumerate(a):
    s+=x
    while s>k:
        s-=a[l];l+=1
    b=max(b,r-l+1)
print(b)','MEDIUM','Sliding window','PUBLISHED' FROM levels WHERE number=3;
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'5 10
4 3 2 5 1','3',TRUE,0 FROM challenges WHERE title='Fit the context window';
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'3 1
5 6 7','0',FALSE,1 FROM challenges WHERE title='Fit the context window';
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'4 100
1 2 3 4','4',FALSE,2 FROM challenges WHERE title='Fit the context window';
INSERT INTO challenges (level_id,title,statement,input_format,output_format,constraints,hints,solution,difficulty,topic,status)
 SELECT id,'Nearest embedding','Find which vector has the highest dot product with the query. Vectors are already normalised to equal length, so this is the nearest by cosine. Print its 1-based index, the smallest on a tie.','Line 1: n and d. Line 2: the query. Next n lines: one vector each, d integers.','One integer.','1 <= n <= 1000, 1 <= d <= 100, values from -1000 to 1000','Compute one dot product per vector.','n,d=map(int,input().split())
q=list(map(int,input().split()))
s=[sum(x*y for x,y in zip(q,map(int,input().split()))) for _ in range(n)]
print(s.index(max(s))+1)','MEDIUM','Embeddings','PUBLISHED' FROM levels WHERE number=3;
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'3 2
3 4
4 3
3 4
5 0','2',TRUE,0 FROM challenges WHERE title='Nearest embedding';
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'2 1
1
2
2','1',FALSE,1 FROM challenges WHERE title='Nearest embedding';
INSERT INTO test_cases (challenge_id,input,expected,sample,position) SELECT id,'2 2
1 0
-5 0
-1 9','2',FALSE,2 FROM challenges WHERE title='Nearest embedding';
INSERT INTO flashcard_decks (title,topic,status) VALUES ('GenAI essentials','Generative AI','PUBLISHED');
INSERT INTO flashcards (deck_id,front,back,topic,position) SELECT id,'Token','A unit of text a model reads and writes, often part of a word.','LLMs',0 FROM flashcard_decks WHERE title='GenAI essentials';
INSERT INTO flashcards (deck_id,front,back,topic,position) SELECT id,'Prompt','The input and instructions given to a model.','Prompt engineering',1 FROM flashcard_decks WHERE title='GenAI essentials';
INSERT INTO flashcards (deck_id,front,back,topic,position) SELECT id,'Context window','The maximum number of tokens the model can consider at once.','LLMs',2 FROM flashcard_decks WHERE title='GenAI essentials';
INSERT INTO flashcards (deck_id,front,back,topic,position) SELECT id,'Embedding','A vector of numbers representing meaning.','Embeddings',3 FROM flashcard_decks WHERE title='GenAI essentials';
INSERT INTO flashcards (deck_id,front,back,topic,position) SELECT id,'RAG','Retrieve relevant documents, then generate an answer using them.','RAG',4 FROM flashcard_decks WHERE title='GenAI essentials';
INSERT INTO flashcards (deck_id,front,back,topic,position) SELECT id,'Hallucination','Plausible output that is false or unsupported.','Hallucinations',5 FROM flashcard_decks WHERE title='GenAI essentials';
INSERT INTO flashcards (deck_id,front,back,topic,position) SELECT id,'Temperature','Controls how random token selection is.','LLMs',6 FROM flashcard_decks WHERE title='GenAI essentials';
INSERT INTO flashcards (deck_id,front,back,topic,position) SELECT id,'Self-attention','Lets each token weigh the other tokens in the sequence.','Transformers',7 FROM flashcard_decks WHERE title='GenAI essentials';
INSERT INTO flashcards (deck_id,front,back,topic,position) SELECT id,'Fine-tuning','Further training a model on task-specific examples.','LLMs',8 FROM flashcard_decks WHERE title='GenAI essentials';
INSERT INTO flashcards (deck_id,front,back,topic,position) SELECT id,'AI agent','A system that uses a model to choose actions and tools toward a goal.','AI agents',9 FROM flashcard_decks WHERE title='GenAI essentials';
INSERT INTO modules (course_id,title,position) SELECT id,'Getting started',1 FROM courses WHERE slug='java-programming';
INSERT INTO lessons (module_id,title,description,lesson_number,difficulty,duration_minutes,theory,code_examples,publish_date,status)
 SELECT m.id,'Hello, Java','Sample lesson.',1,'BEGINNER',15,'## Your first program
Every Java application starts from a `main` method.

- Source files end in `.java`.
- `javac` compiles to bytecode, which the JVM runs.','public class Main {
    public static void main(String[] args) {
        System.out.println("Hello, Java");
    }
}',CURRENT_DATE,'PUBLISHED' FROM modules m JOIN courses c ON c.id=m.course_id WHERE c.slug='java-programming';
INSERT INTO lessons (module_id,title,description,lesson_number,difficulty,duration_minutes,theory,code_examples,publish_date,status)
 SELECT m.id,'Variables and types','Sample lesson.',2,'BEGINNER',15,'## Variables
Java is statically typed.

- `int` and `long` hold whole numbers.
- `String` is a class, not a primitive.','int count = 3;
long big = 4_000_000_000L;
String name = "Asha";',CURRENT_DATE,'PUBLISHED' FROM modules m JOIN courses c ON c.id=m.course_id WHERE c.slug='java-programming';
