# AWS deployment

These steps have **not** been run against a real AWS account. Check console labels and prices as you go.

Region used: `ap-south-1` (Mumbai). You need a domain with three names: `academy`, `api`, `content`.

## 0. Account and cost controls
- Turn on MFA for root; do daily work with a non-root identity.
- Create an AWS Budgets alert before creating anything. Read your account's current free-tier or credit terms.
- Do not create a NAT gateway or load balancer for this size of site.

## 1. GitHub
```powershell
git init; git add .; git commit -m "GenAI Academy"
git branch -M main; git remote add origin https://github.com/YOU/genai-academy.git; git push -u origin main
```
The `build` workflow compiles and tests the backend and the code runner. Continue only when it passes.

## 2. S3
Create a private bucket (Block all public access ON, versioning ON). The app reads and writes it; browsers never do.

## 3. Cognito
- User pool with email sign-in, email verification and password recovery.
- App client: public, **no client secret**, authorization code grant, scopes `openid email`.
- Callback URL: `https://academy.example.com/` (with the trailing slash). Add a hosted domain.
- Turn on self sign-up so students can register, and add `https://academy.example.com/` as a **sign-out URL** too.
- Create group `admin`, create your user, add it to the group. Turn on MFA for it.
- Note the pool ID, client ID and domain.

## 4. EC2 and RDS
- EC2: small Ubuntu 24.04 instance. Security group: 80 and 443 from anywhere, 22 from your IP only (or use Session Manager).
- IAM role for the instance with `aws/iam-policy.json` (put your bucket name in) and `CloudWatchAgentServerPolicy`.
- RDS PostgreSQL 16: smallest class, not publicly accessible, automated backups 7 days, deletion protection on.
  Its security group allows 5432 only from the EC2 security group. Initial database `genai_academy`.
  Create an application user `genai` that owns it, instead of running the app as the master user.

## 5. Backend
```bash
# on your machine
cd backend && mvn -B clean package -DskipTests
scp target/genai-academy.jar ubuntu@EC2_IP:/tmp/

# on EC2 (copy the aws/ folder there too)
sudo apt update && sudo apt install -y openjdk-21-jre-headless nginx certbot python3-certbot-nginx
sudo useradd -r -s /usr/sbin/nologin genai
sudo mkdir -p /opt/genai-academy /var/log/genai-academy
sudo mv /tmp/genai-academy.jar /opt/genai-academy/
sudo chown genai /var/log/genai-academy
sudo cp aws/env.example /etc/genai-academy.env && sudo chmod 600 /etc/genai-academy.env
sudo nano /etc/genai-academy.env        # fill in; PREVIEW_SECRET: openssl rand -hex 32
sudo cp aws/genai-academy.service /etc/systemd/system/
sudo systemctl daemon-reload && sudo systemctl enable --now genai-academy
```
Flyway runs database migrations automatically at startup.

## 5b. Code execution host (needed only for coding challenges)
Use a second small instance with Docker. Follow `code-execution/README.md`, then set `EXEC_URL` and `EXEC_TOKEN`
in `/etc/genai-academy.env` and restart. Without them everything else works and "Run" reports that it is switched off.
This is the one part that should not be merged onto the API host to save money.

## 6. Domain and HTTPS
Point `api` and `content` A records at an Elastic IP.
```bash
sudo cp aws/nginx.conf /etc/nginx/conf.d/genai-academy.conf   # replace example.com
sudo certbot --nginx -d api.example.com -d content.example.com --redirect
curl https://api.example.com/actuator/health
```

## 7. Frontend (Amplify Hosting)
Connect the GitHub repository; Amplify uses `amplify.yml`. Set `API_BASE` (`https://api.example.com`),
`COGNITO_DOMAIN` and `COGNITO_CLIENT_ID`. Attach `academy.example.com`.

## 8. Monitoring and backups
- Install the CloudWatch agent and collect `/var/log/genai-academy/app.log`; set a retention period. Add log rotation.
- Alarms: EC2 status check, CPU, RDS free storage. Add an uptime check on `/actuator/health`.
- RDS snapshots cover the database; S3 versioning covers files. Practise one restore.

## Cheaper start for a small audience
Run PostgreSQL on the same EC2 instance instead of RDS, and copy a nightly `pg_dump` to S3.
This saves the database bill; you then handle backups and recovery yourself. Move to RDS when student
accounts hold data you cannot afford to lose. Amplify, S3 and Cognito stay as they are.

## Updating the code
Build, copy the jar, `sudo systemctl restart genai-academy`. Content changes never need this.
