# AttendTrack

Android attendance management app for teachers and students, built with Firebase.

## What it does

Teachers mark students present or absent per session. Students see their own attendance stats. Data is isolated per teacher — each teacher only sees their own sessions.

## Features

- Role-based login: teacher or student account
- Teacher dashboard: today's session stats + cumulative rate across all sessions
- Student dashboard: personal present/absent count and attendance rate
- Attendance screen: toggle each student present/absent with real-time Firebase sync
- Reports screen: filter past sessions by date, view full attendance list
- SMS confirmation via Tunisie Telecom SIM after saving a session
- Dynamic avatars from first letter of user name

## Tech stack

- Java, Android SDK
- Firebase Authentication — login and user identity
- Firebase Realtime Database — attendance data and user profiles
- RecyclerView with custom adapters
- SMS via SmsManager targeting SIM by MCC/MNC

## Firebase data structure

```
users/
  {uid}/
    name: "..."
    role: "teacher" | "student"

attendance/
  {teacherUid}/
    {sessionDate}/        ex: 2026-05-19
      {studentUid}: true | false
```

## Setup

1. Clone the repo
2. Add your `google-services.json` from Firebase Console into `app/`
3. Enable Email/Password auth in Firebase Authentication
4. Set Realtime Database rules to allow authenticated reads/writes
5. Build and run in Android Studio

## Project structure

```
LoginActivity        — email/password login, redirects by role
SignUpActivity       — creates Auth account + writes name/role to DB
TeacherDashboardActivity — today's stats + cumulative stats for this teacher
StudentDashboardActivity — student's personal attendance summary
AttendanceActivity   — mark students present/absent, send SMS
ReportsActivity      — view past sessions with full attendance list
StudentAdapter       — interactive RecyclerView adapter with Firebase toggle
AttendanceReadAdapter — read-only adapter for reports
Student              — data model: uid, name, present
AttendanceRecord     — data model: session date, student name, present
```