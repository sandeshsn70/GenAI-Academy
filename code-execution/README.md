# Code execution service

Run this on a **separate** small Linux host from the API. Anyone who controls the Docker daemon controls that host,
so it must hold no database credentials, no S3 access and no secrets except `EXEC_TOKEN`.

```bash
docker pull python:3.12-alpine && docker pull eclipse-temurin:21-jdk
EXEC_TOKEN=$(openssl rand -hex 24) BIND=10.0.0.12 python3 runner.py
python3 -m unittest -v test_runner      # checks the limits and isolation on this host
```
Set `EXEC_URL=http://10.0.0.12:9000` and `EXEC_TOKEN` on the API. Allow port 9000 only from the API's security group,
give the instance no IAM role, and require IMDSv2 with hop limit 1.

Each run gets: no network, 256 MB, 1 CPU, 64 processes, read-only filesystem, no capabilities, unprivileged user.
Containers share the host kernel. For stronger isolation install gVisor and set `DOCKER_RUNTIME=runsc`.
