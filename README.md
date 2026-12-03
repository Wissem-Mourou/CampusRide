# 🚗 CampusRide

### University Carpooling Android Application

CampusRide is an Android application designed to facilitate carpooling between university students. It connects drivers and passengers, making university transportation easier to organize.

## 📱 Application Overview

CampusRide allows students to publish journeys, search for available rides, send reservation requests and manage their trips through a simple mobile interface.

## ✨ Features

- User registration and login
- Search for rides by departure city, destination and date
- Publish new rides
- Edit and cancel published rides
- Send booking requests
- Accept or refuse booking requests
- Manage personal rides and reservations
- Complete rides and evaluate drivers
- Notifications
- User profile management
- Administrator dashboard

## 🛠️ Technologies

### Android Application
- Java
- XML
- Android Studio
- Retrofit
- Gson

### Backend
- PHP
- REST API
- MySQL
- PDO

### Communication
- HTTP
- JSON
- Retrofit

## 🏗️ Architecture

The application follows a client-server architecture:

```text
Android Application (Java/XML)
          |
          | Retrofit / HTTP
          |
          v
      PHP REST API
          |
          | PDO
          |
          v
      MySQL Database
```

## 📂 Project Structure

```text
CampusRide/
│
├── app/
│   └── src/
│       └── main/
│           ├── java/
│           ├── res/
│           └── AndroidManifest.xml
│
├── backend/
│   └── PHP API files
│
├── .gitignore
└── README.md
```

*The structure above is illustrative; adapt it to the actual folders in your repository.*

## ⚙️ Installation

### 1. Clone the repository

```bash
git clone https://github.com/Wissem-Mourou/CampusRide.git
```

### 2. Open the Android project

- Open Android Studio.
- Select Open Project.
- Choose the CampusRide folder.
- Wait for Gradle synchronization.

### 3. Configure the backend

- Install and start XAMPP.
- Copy the PHP backend into the `htdocs/campusride` directory.
- Create the MySQL database.
- Configure the database connection in `config.php`.

### 4. Configure the API URL

Update the base URL in `ApiClient.java` according to your environment.

Examples:

- Android Emulator: `http://10.0.2.2/campusride/`
- Physical Android device: use your computer's local network IP address.

### 5. Run the application

Connect an Android device or start an emulator, then run the project from Android Studio.

## 🎯 Project Objectives

- Practice Android application development using Java.
- Understand client-server communication.
- Develop and consume REST APIs.
- Manage relational databases using MySQL.
- Implement a complete mobile application workflow.

## 👨‍💻 Author

**Wissem Mourou**

Licence in Embedded and Mobile Systems  
Higher Institute of Technological Studies of Nabeul (ISET Nabeul)

GitHub: [Wissem-Mourou](https://github.com/Wissem-Mourou)

---

*Academic project — Android Mobile Development.*
