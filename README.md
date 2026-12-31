# 🎬 BookMyShow Clone: Movie Ticket Booking System

A full-stack movie ticket booking application inspired by BookMyShow. The backend is built with **Spring Boot** and **Spring Data JPA**, and the frontend, **ReelTime**, uses plain HTML, CSS and JavaScript.

I built this to practise backend design, database relationships and REST APIs on a real-world problem. I used JetBrains Junie, an AI coding agent, to help complete parts of the service and controller layers and to build the frontend.

## ✨ Features

- Browse movies by city
- Pick a show date and time
- Select seats and review a booking summary
- Booking history and cancellation APIs
- Booking conflict handling
- Demo payment only (no real transactions)

## 🛠️ Tech Stack

| Layer    | Technology                     |
|----------|--------------------------------|
| Language | Java, JavaScript               |
| Backend  | Spring Boot, Spring Data JPA   |
| Frontend | HTML, CSS, JavaScript          |
| Build    | Maven                          |

## 🏗️ Architecture

```text
ReelTime UI  →  Controller  →  Service  →  Repository  →  Database
                (REST API)     (business    (Spring
                                logic)      Data JPA)
```

## 📁 Project Structure

```text
book-my-show
├── BookMyShowBE      # Spring Boot REST API
│   └── src/main/java/com/yogesh/bookmyshowbackend
│       ├── config
│       ├── controller
│       ├── dto
│       ├── entity
│       ├── repository
│       └── service
└── BookMyShowUI      # Frontend
    ├── index.html
    ├── styles.css
    └── app.js
```

## 🚀 Getting Started

### Prerequisites

- JDK (see the Java version in `BookMyShowBE/pom.xml`)
- The database configured in `application.properties`
- Python 3, to serve the frontend locally
- IntelliJ IDEA (recommended)

### 1. Clone the repository

```bash
git clone https://github.com/YOUR-USERNAME/book-my-show.git
cd book-my-show
```

### 2. Run the backend

Update the database settings in `BookMyShowBE/src/main/resources/application.properties`. If it uses `${DB_PASSWORD}`, set that environment variable.

Open `BookMyShowBE` in IntelliJ and run `BookmyshowBackendApplication`. The API starts at `http://localhost:8080`.

### 3. Run the frontend

In a second terminal, from the `book-my-show` folder:

```bash
cd BookMyShowUI
python -m http.server 5500
```

Open `http://localhost:5500`.

## 🔮 Future Improvements

- User authentication and authorization
- Payment gateway integration
- Admin panel for movies, theatres and shows
- Deployment to a cloud platform

## 👤 Author

**Yogesh**
