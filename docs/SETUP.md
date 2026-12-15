# Set up your computer

The project is developed on Windows using **WSL** (Windows Subsystem for Linux), which runs Ubuntu
inside Windows. Java, Maven and the application all run inside Ubuntu.

## Windows with WSL

**1. Install Ubuntu** (skip if you have it). In PowerShell, run as administrator:

```powershell
wsl --install -d Ubuntu
```

**2. Install the basic tools.** In the Ubuntu terminal:

```bash
sudo apt update
sudo apt install -y git curl unzip python3
```

**3. Get the code.** If you already have a copy on the Windows drive, `cd` to it under `/mnt/c/`
instead.

```bash
git clone https://github.com/ru5iru/enterprise-kafka-learning-lab.git
cd enterprise-kafka-learning-lab
```

**4. Install Java and Maven.** These scripts download fixed versions into `/opt/kafka-lab` and
refuse a file whose checksum (a fingerprint of its contents) does not match.

```bash
sudo bash scripts/wsl/install-jdk.sh
sudo bash scripts/wsl/install-maven.sh
```

**5. Check Java.**

```bash
bash scripts/wsl/lab.sh java --version
```

Expect the first line to be `java 25.0.5.1 2026-11-17 LTS`. `lab.sh` runs a command with the
project's Java and Maven, so your other Java settings are not touched.

**6. Build and test.**

```bash
bash scripts/wsl/lab.sh sh mvnw clean verify
```

The first run downloads libraries and takes a few minutes. Expect `BUILD SUCCESS` near the end, and
a line `Tests run: 24, Failures: 0, Errors: 0, Skipped: 0` (the Spring app) and one with `Tests run: 7`
(the Kafka clients, added in lesson 6).

**7. Install Docker (needed from lesson 5).** Skip this until you reach the Kafka lessons.

```bash
sudo bash scripts/wsl/install-docker.sh
docker compose version
```

Expect a line starting `Docker Compose version`. If `systemctl` complains, WSL needs systemd:
see Microsoft's "Use systemd to manage Linux services with WSL", then restart WSL.

## macOS or Linux

Not tested by this project. Install a JDK 25, then run `sh mvnw clean verify` from the repository
root. `mvnw` (the Maven wrapper) downloads the right Maven for you. Where a lesson says
`bash scripts/wsl/lab.sh java`, type `java`.

## If something fails

| What you see | Why | What to do |
|---|---|---|
| `returned error: 429` | The download site is limiting requests | Wait a few minutes and run it again |
| `Invalid Linux JDK` | Java is not installed where `lab.sh` looks | Run step 4 again |
| `Run this installer as root` | The script writes to `/opt` | Put `sudo` in front |
| A checksum failure | The downloaded file is not the expected one | Do not bypass it; download again, and report it if it repeats |
| A certificate error | Something is intercepting the connection | Fix the network or certificates; never turn verification off |
