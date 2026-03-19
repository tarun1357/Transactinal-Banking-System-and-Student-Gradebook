# API & Architecture Documentation

This document covers the public API, usage guides, and domain models for both the Java Bank Account Management System and the Student Gradebook System.

---

## 1. Bank Account Management System

The Bank System handles concurrent checking/savings accounts, deposits, withdrawals, ACID transfers, and monthly statements.

### Class Diagram

```mermaid
classDiagram
    class BankService {
        +openAccount(customerName, AccountType, initialDeposit) Account
        +closeAccount(accountNumber) boolean
        +deposit(accountNumber, amount) Transaction
        +withdraw(accountNumber, amount) Transaction
        +transfer(fromAcct, toAcct, amount) Transaction[]
        +generateMonthlyStatement(accountNumber) String
    }
    class Account {
        -String accountNumber
        -String ownerName
        -double balance
        -ReentrantLock lock
        +setBalance(amount)
        +addTransaction(Transaction)
    }
    class Transaction {
        -String transactionId
        -TransactionType type
        -double amount
        -TransactionStatus status
    }
    class AccountType {
        <<enumeration>>
        CHECKING
        SAVINGS
        +getMinimumBalance() double
        +getFreeTransactionLimit() int
        +getTransactionFee() double
    }

    BankService --> Account : manages map of
    Account *-- Transaction : history contains
    Account --> AccountType : has type
```

### Public Service API Guide (`BankService.java`)

`BankService` is designed to be completely thread-safe. All methods internally acquire the per-account `ReentrantLock(s)` before mutating state.

- **`Account openAccount(String customerName, AccountType type, double initialDeposit)`**
  Creates an account. Throws `IllegalArgumentException` on negative amounts or low savings balance.
- **`Transaction deposit(String accountNumber, double amount)`**
  Deposits cash. Checks limits and automatically deducts fee (if applicable for Checking). Returns a generated `Transaction` receipt.
- **`Transaction withdraw(String accountNumber, double amount)`**
  Withdraws cash. Checks account-specific limits (e.g., max 5/month for Savings) and minimum balances.
- **`Transaction[] transfer(String fromAccountNum, String toAccountNum, double amount)`**
  Transfers cash atomically. Uses ordered-lock acquisition to prevent deadlocks. Rolls back debit if credit fails for any reason.

---

## 2. Student Gradebook System

The Gradebook system models Courses, weighted Assignments, and Students, automatically mapping scores to GPA scales.

### Class Diagram

```mermaid
classDiagram
    class GradeBookService {
        +addStudent(studentId, name) Student
        +enrollInCourse(studentId, courseName, creditHours) Course
        +addAssignment(studentId, courseName, Assignment)
        +setExpectedAssignments(studentId, courseName, category, count)
        +getCourseGrade(studentId, courseName) CourseGradeResult
        +getCategoryAverage(studentId, courseName, category) Double
    }
    class Student {
        -String studentId
        -String name
        +enroll(Course)
    }
    class Course {
        -String courseName
        -int creditHours
        +addAssignment(Assignment)
    }
    class Assignment {
        -String name
        -double pointsEarned
        -double pointsPossible
        +getPercentage() double
    }
    class GradeCalculator {
        +getCourseGrade(Course) CourseGradeResult
    }
    class GradingCategory {
        <<enumeration>>
        HOMEWORK
        QUIZZES
        MIDTERM
        FINAL_EXAM
    }

    GradeBookService --> Student : manages map of
    Student *-- Course : enrolled in
    Course *-- Assignment : contains
    Assignment --> GradingCategory : categorized as
    GradeBookService --> GradeCalculator : delegates logic
```

### Public Service API Guide (`GradeBookService.java`)

`GradeBookService` implements Single Responsibility by delegating standard mathematics to `GradeCalculator` and `GPACalculator`.

- **`Student addStudent(String studentId, String name)`**
  Adds a new student mapping. Throws exception if ID already exists or is blank.
- **`Course enrollInCourse(String studentId, String courseName, int creditHours)`**
  Instantiates a `Course` context attached to the specified student.
- **`void setExpectedAssignments(String studentId, String courseName, GradingCategory category, int count)`**
  Registers the total number of expected assignments. If fewer assignments are found during grading, the missing deficit is scored as 0%.
- **`void addAssignment(String studentId, String courseName, Assignment assignment)`**
  Adds a final graded assignment object into the course history.
- **`CourseGradeResult getCourseGrade(String studentId, String courseName)`**
  Aggregates all assignments, distributing category weights, filling missing assignments with 0s, and re-allocating weights for empty categories. Returns an immutable value object with Percentage, Format (Letter Grade), and GPA point representation.
