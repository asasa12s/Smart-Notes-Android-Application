# Android Notes Application

A feature-rich native Android application developed using Java, combining personal note management, communication tools, multimedia functionality, and AI-powered assistance in one platform.

## Overview

The Android Notes Application is designed to help users manage personal notes and everyday communication through an integrated mobile application. It includes secure user authentication, note organization, phone and SMS functionality, multimedia tools, and an AI-powered chatbot.

The application uses SQLite for local data storage and integrates the Zhipu AI GLM-4-Flash API to provide intelligent responses.

## Technologies Used

- **Programming Language:** Java
- **Development Environment:** Android Studio
- **Database:** SQLite
- **AI Integration:** Zhipu AI (GLM-4-Flash)
- **Networking:** OkHttp
- **Security:** BCrypt password hashing
- **UI Design:** XML Layouts and Material Design
- **Platform:** Android SDK

## Key Features

### User Authentication and Profile Management
- User registration and login
- Input validation
- Password hashing using BCrypt
- Profile management and session handling
- SMS-based verification

### Notes Management
- Create, edit, and delete notes
- Organize notes into custom folders
- Pin important notes
- Search notes
- Restore deleted notes through the trash system

### Communication
- In-app phone call functionality
- Automatic call logging and call history
- SMS conversation management
- Customer support live chat with automated responses

### Multimedia and Device Integration
- Camera and gallery integration
- Profile picture capture and editing
- Image cropping and visual filters
- Voice recording and playback
- Bluetooth device scanning and pairing

### AI-Powered Assistant
- Integration with Zhipu AI GLM-4-Flash
- AI-powered conversational assistance
- Real-time responses to user queries
- Conversation history management

## Database

The application uses a local SQLite relational database with multiple interconnected tables to manage user accounts, notes, folders, messages, call logs, and other application data.

## Project Structure

```text
Smart-Notes-Android-Application/
├── app/
│   └── src/
│       └── main/
│           ├── java/
│           ├── res/
│           └── AndroidManifest.xml
├── gradle/
├── build.gradle
├── gradle.properties
├── gradlew
├── gradlew.bat
└── settings.gradle
```

## Setup and Configuration

1. Clone or download this repository.
2. Open the project in Android Studio.
3. Allow Gradle to synchronize the project.
4. Configure the required Android SDK.
5. Configure valid API credentials if enabling the AI assistant.
6. Run the application on an Android device or emulator.

**Note:** API credentials are intentionally excluded from this repository. Configure your own credentials securely before enabling external AI services. Some features, including SMS, phone calls, camera, and Bluetooth, require appropriate device permissions and hardware.

## Project Purpose

This application was developed as an undergraduate Computer Science project to demonstrate practical Android application development, Java programming, relational database management, API integration, security implementation, and mobile device functionality.

## Disclaimer

This project is intended for educational and portfolio purposes. External services may require separate accounts, API credentials, and configuration.
