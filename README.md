# Quiz Management System

Java 21 Swing desktop application with SQLite and JDBC.

## Run

Open this folder as a Maven project in IntelliJ IDEA, select JDK 21, reload Maven dependencies, and run com.quizmanagement.Main.

Alternatively run:

    mvn clean package
    java -jar target/QuizManagementSystem-1.0-SNAPSHOT.jar

If Maven reports an invalid JAVA_HOME on this computer, set it for the PowerShell session:

    $env:JAVA_HOME = 'C:/Program Files/Java/jdk-21'

The database is created at database/quiz.db relative to the working directory. Keep the same working directory across launches. Override with -Dquiz.db=path/to/quiz.db before -jar if needed.

## First use

1. Select Set up administrator, create your account, then sign in.
2. Add a category in Categories.
3. Create a draft quiz, select it and open Questions.
4. Add multiple-choice (four options) or true/false questions with correct answers and marks.
5. Return to Edit quiz and publish it.
6. Log out, register a student and sign in.
7. Start a quiz, answer questions and submit.
8. Review scores and answers in Attempt history. Administrators can view all student results.

## Features

Admin/student accounts; salted PBKDF2 password hashes; category and quiz management; question editing; random question order; countdown and automatic submission; weighted scoring; answer review and persistent history.

Saved answer snapshots survive quiz edits and deletion. Deleting the final question unpublishes a quiz. SQLite transactions protect question updates and result submissions.

## Architecture and OOP

Presentation is in ui, business logic in service, JDBC access in repository, domain objects in model.

| Principle | Implementation |
| --- | --- |
| Encapsulation | Private immutable fields in User and Question |
| Abstraction | Abstract User and Question classes |
| Inheritance | Admin/Student and MCQQuestion/TrueFalseQuestion |
| Polymorphism | Overridden checkAnswer methods used by scoring |
| Composition | Quiz contains Questions |
| Interface | QuizRepository implements Repository |

Seven tables: users, categories, quizzes, questions, options, attempts and answers. Answers store snapshots rather than references to mutable questions.

## Verification

Run mvn test. Tests use temporary SQLite databases and cover authentication, permissions, validation, scoring, editing, publication, persistence and result isolation.

Manual GUI check: create both accounts, publish a quiz, navigate between answers, submit and review. Leave a one-minute quiz open to check automatic submission.

This is a local educational application. Users with access to its database file can modify its data. In-progress attempts are not saved on exit. Report, video and repository publishing are outside this software implementation.
