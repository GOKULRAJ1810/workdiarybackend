# 📓 IT Work Diary

A personal AI-powered work diary for IT professionals. Log your daily work, get instant AI summaries, search with natural language, and export your history.

---

## ✨ Features

| Feature | Description |
|---|---|
| 📝 **Daily Logging** | Write raw notes, Claude auto-summarizes + extracts tags |
| 🔍 **Smart Search** | Ask "What Jenkins tasks did I do last week?" — LLM answers |
| 📊 **Weekly Summary** | AI-generated overview of your weekly work |
| 🌙 **Dark Mode** | Full dark/light theme toggle |
| 📄 **PDF Export** | Formatted PDF with summaries and tags |
| 📊 **CSV Export** | Spreadsheet-ready data export |
| 📧 **Email Digest** | Auto weekly summary email every Monday |
| 🏷️ **Auto Tagging** | Claude extracts technology/activity tags automatically |

---

## 🚀 Quick Start

### Prerequisites
- Java 17+
- Node.js 18+
- Maven 3.8+
- Anthropic API key ([get one here](https://console.anthropic.com))

---

### 1. Backend (Spring Boot)

```bash
cd backend

# Set your API key
export ANTHROPIC_API_KEY=sk-ant-your-key-here

# Run the backend
./mvnw spring-boot:run
```

Backend starts on **http://localhost:8080**

H2 console (inspect DB): http://localhost:8080/h2-console
- JDBC URL: `jdbc:h2:file:./workdiary-db`
- Username: `sa` | Password: *(empty)*

---

### 2. Frontend (React)

```bash
cd frontend

npm install
npm start
```

Frontend starts on **http://localhost:3000**

---

## ⚙️ Configuration

Edit `backend/src/main/resources/application.properties` or use environment variables:

```properties
# Required
ANTHROPIC_API_KEY=sk-ant-your-key-here

# Optional - Email Weekly Summaries
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your@gmail.com
MAIL_PASSWORD=your-gmail-app-password
EMAIL_TO=recipient@email.com
```

For Gmail app password: Google Account → Security → 2FA → App Passwords

---

## 📡 API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/logs` | Create new log (triggers AI summarize + tag) |
| `GET` | `/api/logs` | Get all logs |
| `GET` | `/api/logs/date/{date}` | Get logs for a specific date |
| `GET` | `/api/logs/range?start=&end=` | Date range query |
| `GET` | `/api/logs/tag/{tag}` | Filter by tag |
| `PUT` | `/api/logs/{id}` | Update entry (re-summarizes) |
| `DELETE` | `/api/logs/{id}` | Delete entry |
| `POST` | `/api/logs/query` | **Smart LLM query** |
| `GET` | `/api/logs/weekly-summary` | Weekly AI summary |
| `GET` | `/api/logs/export/pdf` | Export PDF |
| `GET` | `/api/logs/export/csv` | Export CSV |

### Smart Query Example

```bash
curl -X POST http://localhost:8080/api/logs/query \
  -H "Content-Type: application/json" \
  -d '{"query": "What Jenkins tasks did I work on last week?"}'
```

---

## 🏗️ Architecture

```
workdiary/
├── backend/                    # Spring Boot
│   └── src/main/java/com/workdiary/
│       ├── WorkDiaryApplication.java
│       ├── controller/         # REST endpoints
│       ├── service/
│       │   ├── AnthropicService.java   # Claude API calls
│       │   ├── WorkLogService.java     # Business logic
│       │   ├── ExportService.java      # PDF + CSV
│       │   └── EmailService.java       # Email digests
│       ├── model/WorkLog.java          # JPA entity
│       ├── repository/                 # Spring Data
│       ├── dto/                        # Request/Response DTOs
│       └── scheduler/                  # Weekly email job
│
└── frontend/                   # React
    └── src/
        ├── App.js              # Routing + dark mode
        ├── App.css             # Design system
        ├── services/api.js     # Axios API client
        └── pages/
            ├── Dashboard.js    # Main log view
            ├── NewEntry.js     # Create/edit entries
            ├── SmartSearch.js  # LLM-powered search
            ├── WeeklySummary.js # Weekly overview
            └── ExportPage.js   # PDF/CSV export
```

---

## 🧠 How the LLM Features Work

### On Save
1. User writes raw notes
2. Spring Boot calls Claude → **summarize** (2-4 sentences)
3. Spring Boot calls Claude → **extract tags** (jenkins, deployment, etc.)
4. Both stored in H2 DB alongside raw text

### Smart Search
1. User types natural language query
2. Backend parses date hints (last week, thursday, past 7 days...)
3. Fetches relevant logs from DB
4. Sends logs + query to Claude
5. Claude returns a **direct answer** + matching entries shown

### Weekly Summary
1. Fetch all logs for the week
2. Send to Claude with full context
3. Returns comprehensive paragraph summary + top tags

---

## 🗄️ Database

Uses H2 file-based database — **no external database needed**.

Data stored in `./workdiary-db.mv.db` — back this file up to preserve your diary!

---

## 📱 Screenshots Guide

- **Dashboard** — Stats, tag cloud, date filter, all entries grouped by day
- **New Entry** — Form with templates, mood selector, AI processing indicator  
- **Smart Search** — Search box, example queries, highlighted results, AI answer box
- **Weekly Summary** — Week navigator, activity strip, AI summary, daily breakdown
- **Export** — Date range picker, PDF/CSV cards, email config

---

## 🔒 Privacy

- All data stored **locally** in H2 file database
- Only your log text is sent to Anthropic API for summarization
- No analytics, no cloud sync — fully personal

---

## 📦 Build for Production

```bash
# Frontend build
cd frontend && npm run build

# Backend - serve frontend as static files
# Copy frontend/build/* to backend/src/main/resources/static/
cd backend && ./mvnw package
java -jar target/workdiary-backend-1.0.0.jar
```
