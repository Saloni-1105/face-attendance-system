# Face Recognition Attendance System

A Java application that marks student attendance automatically by recognizing faces from a webcam. It includes a teacher dashboard, student management, and email alerts to parents of absent students.

## Features
- Face detection and recognition from a webcam (OpenCV, LBPH algorithm)
- Automatic attendance saved in MySQL (one entry per student per day)
- Teacher dashboard: total, present and absent students for today
- Manage students window: add a new student (captures face photos and retrains the model) or remove one (deletes photos, attendance and retrains)
- Email notification to parents of absent students (Gmail SMTP)
- Attendance reports by date

## Tech Stack
Java, Maven, JavaCV (OpenCV), MySQL, JDBC, Swing with FlatLaf, Jakarta Mail

## How it works
1. **Detect**: a Haar Cascade finds faces in each webcam frame.
2. **Register**: 30 grayscale face photos per student are saved in `faces/<id>/`.
3. **Train**: the LBPH recognizer learns from all photos and saves `model.yml`.
4. **Recognize**: each detected face is compared with the model; a low confidence value means a good match.
5. **Store**: a recognized student is saved in the `attendance` table with date and time.

## Setup
1. Install JDK 17 or newer, Maven and MySQL.
2. Run `schema.sql` in MySQL, then add the parent email column:
   ```sql
   ALTER TABLE students ADD COLUMN parent_email VARCHAR(100);
   ```
3. Create a MySQL user with access to the `face_attendance` database.
4. Create a file named `config.properties` in the project root (it is ignored by Git, so your secrets stay private):
   ```
   db.user=YOUR_MYSQL_USER
   db.password=YOUR_MYSQL_PASSWORD
   mail.sender=YOUR_GMAIL_ADDRESS
   mail.password=YOUR_GMAIL_APP_PASSWORD
   ```
   The Gmail App Password is created from your Google account (2-Step Verification must be on).
5. Run:
   ```
   mvn compile exec:java
   ```

## Usage
- Menu 3: start attendance (close the camera window to stop).
- Menu 4 or 5: view attendance reports in the terminal.
- Menu 6: open the teacher dashboard (send absent emails, manage students).
- Menu 1 and 2: register and train from the terminal (the dashboard does this automatically).

## Privacy
Face photos, the trained model and `config.properties` are listed in `.gitignore`, so they are never uploaded to GitHub.

## Limitations
- No liveness detection, so a photo shown on a phone could be accepted.
- No teacher login yet.
- Accuracy depends on lighting and camera position.

## Future improvements
- Teacher login with hashed passwords
- Blink-based liveness detection
- CSV or PDF report export
- Deep learning face recognition
- Web dashboard