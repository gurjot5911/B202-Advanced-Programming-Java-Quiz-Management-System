"""Populate the existing application database with fictional demo data.

Run from the project root: python scripts/seed_demo.py
Uses only Python's standard library. Existing accounts and quiz titles are skipped.
"""
import base64
import hashlib
import secrets
import sqlite3
from datetime import datetime, timedelta
from pathlib import Path

DB = Path("database/quiz.db")
PASSWORD = "Student123!"
STUDENTS = [
    ("Oliver Bennett", "oliver_bennett"), ("Amelia Clarke", "amelia_clarke"),
    ("George Harrison", "george_harrison"), ("Isla Campbell", "isla_campbell"),
    ("Harry Thompson", "harry_thompson"), ("Olivia Davies", "olivia_davies"),
    ("Jack Wilson", "jack_wilson"), ("Emily Taylor", "emily_taylor"),
    ("Noah Williams", "noah_williams"), ("Sophie Evans", "sophie_evans"),
    ("Alfie Robinson", "alfie_robinson"), ("Freya Mitchell", "freya_mitchell"),
]
# Question tuples: prompt, options (None means true/false), correct index.
QUIZZES = [
 ("Java Programming", "Java Fundamentals", 10, [
  ("Which keyword declares a class in Java?", ["class", "define", "struct", "function"], 0),
  ("Which type stores a true or false value?", ["int", "boolean", "char", "double"], 1),
  ("Which method is the usual entry point of a Java application?", ["start", "run", "main", "init"], 2),
  ("Java array indices start at zero.", None, 0),
  ("Which collection does not allow duplicate elements?", ["List", "ArrayList", "LinkedList", "Set"], 3),
  ("A Java String object can be modified in place.", None, 1),
 ]),
 ("Java Programming", "Object-Oriented Programming", 12, [
  ("Which principle hides an object's internal state?", ["Inheritance", "Encapsulation", "Recursion", "Iteration"], 1),
  ("Which keyword is used to inherit from a Java class?", ["implements", "imports", "extends", "inherits"], 2),
  ("An abstract class can be instantiated directly.", None, 1),
  ("Which keyword refers to the current object?", ["this", "super", "new", "static"], 0),
  ("Overridden methods support runtime polymorphism.", None, 0),
  ("A quiz containing question objects is an example of what?", ["Recursion", "Compilation", "Casting", "Composition"], 3),
 ]),
 ("Databases", "SQL and Database Essentials", 10, [
  ("Which SQL command retrieves rows?", ["DELETE", "SELECT", "UPDATE", "INSERT"], 1),
  ("A primary key uniquely identifies a row.", None, 0),
  ("Which clause filters individual rows?", ["ORDER BY", "GROUP BY", "WHERE", "JOIN"], 2),
  ("Which SQL command adds a new row?", ["INSERT", "DROP", "ALTER", "SELECT"], 0),
  ("A foreign key can refer to a primary key in another table.", None, 0),
  ("Which operation makes a transaction's changes permanent?", ["ROLLBACK", "CLOSE", "FETCH", "COMMIT"], 3),
 ]),
 ("Mathematics", "Everyday Mathematics", 8, [
  ("What is 15% of 200?", ["15", "20", "30", "45"], 2),
  ("What is the area of a rectangle 8 cm long and 5 cm wide?", ["13 square cm", "26 square cm", "80 square cm", "40 square cm"], 3),
  ("A prime number has exactly two positive factors.", None, 0),
  ("What is the mean of 4, 6 and 8?", ["4", "6", "7", "8"], 1),
  ("What is the square root of 144?", ["12", "14", "16", "24"], 0),
  ("The fraction 3/4 equals 0.75.", None, 0),
 ]),
 ("Science", "General Science", 10, [
  ("Which planet is known as the Red Planet?", ["Venus", "Mars", "Jupiter", "Mercury"], 1),
  ("What is the chemical formula for water?", ["CO2", "O2", "H2O", "NaCl"], 2),
  ("Plants use sunlight during photosynthesis.", None, 0),
  ("Which organ pumps blood around the human body?", ["Liver", "Lung", "Kidney", "Heart"], 3),
  ("Sound travels through a vacuum.", None, 1),
  ("What is the SI unit of electric current?", ["Ampere", "Volt", "Ohm", "Watt"], 0),
 ]),
 ("British Geography", "Discover the United Kingdom", 8, [
  ("What is the capital of Scotland?", ["Glasgow", "Edinburgh", "Aberdeen", "Dundee"], 1),
  ("Which river flows through London?", ["Severn", "Trent", "Thames", "Mersey"], 2),
  ("Cardiff is the capital of Wales.", None, 0),
  ("Which city is the capital of Northern Ireland?", ["Belfast", "Derry", "Lisburn", "Newry"], 0),
  ("Ben Nevis is in Scotland.", None, 0),
  ("Which body of water separates southern England from France?", ["Irish Sea", "North Sea", "Bristol Channel", "English Channel"], 3),
 ]),
 ("English Language", "Grammar and Vocabulary", 8, [
  ("Which word is an adjective?", ["Quickly", "Happiness", "Beautiful", "Run"], 2),
  ("Which word is a synonym for happy?", ["Joyful", "Angry", "Tired", "Nervous"], 0),
  ("A noun can name a person, place or thing.", None, 0),
  ("Which is the plural of child?", ["Childs", "Childes", "Childrens", "Children"], 3),
  ("Which punctuation mark usually ends a direct question?", ["Comma", "Question mark", "Colon", "Apostrophe"], 1),
  ("The words their and there always have the same meaning.", None, 1),
 ]),
]

def main():
    if not DB.exists():
        raise SystemExit("Launch the application and create the administrator first.")
    with sqlite3.connect(DB, timeout=10) as connection:
        connection.execute("PRAGMA foreign_keys=ON")
        if not connection.execute("SELECT 1 FROM users WHERE role='ADMIN'").fetchone():
            raise SystemExit("Create the administrator first.")
        backup = DB.with_name("quiz.before-demo-" + datetime.now().strftime("%Y%m%d-%H%M%S") + ".db")
        with sqlite3.connect(backup) as destination:
            connection.backup(destination)
        new_students = []
        for name, username in STUDENTS:
            if connection.execute("SELECT 1 FROM users WHERE username=?", (username,)).fetchone():
                continue
            salt = secrets.token_bytes(16)
            digest = hashlib.pbkdf2_hmac("sha256", PASSWORD.encode(), salt, 210000, 32)
            password = base64.b64encode(salt).decode() + ":" + base64.b64encode(digest).decode()
            uid = connection.execute("INSERT INTO users(name,username,password,role) VALUES(?,?,?,'STUDENT')", (name, username, password)).lastrowid
            new_students.append(uid)
        created_quizzes = []
        for category, title, minutes, questions in QUIZZES:
            connection.execute("INSERT OR IGNORE INTO categories(name) VALUES(?)", (category,))
            if connection.execute("SELECT 1 FROM quizzes WHERE title=?", (title,)).fetchone():
                continue
            category_id = connection.execute("SELECT id FROM categories WHERE name=?", (category,)).fetchone()[0]
            qid = connection.execute("INSERT INTO quizzes(title,category_id,minutes,published) VALUES(?,?,?,1)", (title, category_id, minutes)).lastrowid
            snapshots = []
            for prompt, choices, correct in questions:
                kind = "MCQ" if choices else "TRUE_FALSE"
                choices = choices or ["True", "False"]
                question_id = connection.execute("INSERT INTO questions(quiz_id,text,type,marks) VALUES(?,?,?,2)", (qid, prompt, kind)).lastrowid
                for position, choice in enumerate(choices):
                    connection.execute("INSERT INTO options(question_id,position,text,correct) VALUES(?,?,?,?)", (question_id, position, choice, int(position == correct)))
                snapshots.append((prompt, choices, correct))
            created_quizzes.append((title, snapshots))
        # Only newly created students/quizzes get synthetic history; reruns do not duplicate it.
        for student_index, uid in enumerate(new_students):
            for offset in range(min(3, len(created_quizzes))):
                title, questions = created_quizzes[(student_index + offset) % len(created_quizzes)]
                rows = []
                for question_index, (prompt, choices, correct) in enumerate(questions):
                    pattern = (student_index + offset + question_index) % 7
                    selected = None if pattern == 0 else (correct + 1) % len(choices) if pattern == 1 else correct
                    rows.append((prompt, "Unanswered" if selected is None else choices[selected], choices[correct], 2 if selected == correct else 0, 2))
                score = sum(row[3] for row in rows)
                submitted = (datetime.now() - timedelta(days=14-student_index, hours=offset)).strftime("%Y-%m-%d %H:%M:%S")
                aid = connection.execute("INSERT INTO attempts(user_id,quiz_title,score,total,submitted) VALUES(?,?,?,?,?)", (uid, title, score, len(rows)*2, submitted)).lastrowid
                connection.executemany("INSERT INTO answers(attempt_id,question_text,selected_text,correct_text,earned,marks) VALUES(?,?,?,?,?,?)", [(aid, *row) for row in rows])
        connection.commit()
        assert connection.execute("PRAGMA integrity_check").fetchone()[0] == "ok"
        assert not connection.execute("PRAGMA foreign_key_check").fetchall()
        print("Backup:", backup)
        print("Added students:", len(new_students), "| Added quizzes:", len(created_quizzes))
        for table in ("users", "categories", "quizzes", "questions", "options", "attempts", "answers"):
            print(table, connection.execute("SELECT COUNT(*) FROM " + table).fetchone()[0])

if __name__ == "__main__":
    main()
