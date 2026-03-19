# Project Outcome & Assessment Readiness

## 1. Is this project API-based or a simulation?

**Answer:** It is currently a **simulation** (a standalone Java console application) built around a highly robust, production-ready core service layer. 

It does **not** currently expose HTTP/REST endpoints (like Spring Boot controllers) or connect to a real transactional database (like PostgreSQL). Instead, it runs entirely in-memory using `ConcurrentHashMap`.

However, the architecture is specifically designed to be easily attachable to an API. The business logic (`BankService`, `GradeBookService`) is completely detached from the console UI, meaning you could plug these exact classes into a Spring Boot `@RestController` tomorrow without changing the core logic.

---

## 2. Is this enough for the Intuit/CrewX Build Challenge?

**Answer:** **Yes, absolutely.**

Core engineering challenges for roles like those at Intuit evaluate your grasp of **Computer Science fundamentals and Software Design** much more heavily than your ability to wire up a generic Spring Boot HTTP endpoint. 

This project demonstrates senior-level engineering principles that tech screeners look for:
1. **Thread Safety & Concurrency:** Implementing `ReentrantLock` with canonical lock-ordering to prevent deadlocks during account transfers is a strong signal of advanced Java knowledge.
2. **ACID Transactions in Memory:** Writing custom rollback logic if a transfer fails midway proves you understand how database transactions work under the hood.
3. **SOLID Principles:** 
   - *Single Responsibility*: Calculators (`GradeCalculator`, `FeeCalculator`) are separated from the main orchestrators.
   - *Open/Closed Principle*: Grading scales and Account business rules are driven by interfaces and Enums. You can add a new account type without touching the service code.
4. **Immutability:** Using immutable Value Objects (like `Assignment` and `Transaction`) to prevent accidental state mutation.
5. **Fail-Fast Validation:** Extensive use of `IllegalArgumentException` and `Objects.requireNonNull` to catch bad data at the boundaries.

For a build challenge, demonstrating this level of domain-driven design and concurrency handling is often far more impressive than a simple CRUD API connected to a database.

---

## 3. Edge Cases & Validations Tested

During the development and testing phases, the following edge cases and unit-level constraints were intentionally handled and verified in the simulation:

### Bank Account Management System
- **Thread Deadlocks on Transfer:** Handled. If Thread A transfers Account 1 -> 2, and Thread B transfers Account 2 -> 1, lock-ordering guarantees they won't freeze the system.
- **Transfer Atomicity (Rollbacks):** Handled. If drawing funds from the source succeeds but crediting the destination fails, the source account's balance and monthly counters are reverted to their exact state before the transaction began.
- **Savings Withdrawal Limits:** Handled. Attempting a 6th withdrawal in a month strictly fails the business rule constraint.
- **Checking Fee Quotas:** Handled. The first 10 transactions incur $0.00 fees. The 11th automatically applies a $2.50 debit dynamically.
- **Minimum Balances:** Handled. Prevents a withdrawal or transfer that would drop a Savings account below $100.
- **Account Closure Rules:** Handled. Prevents closing an account if the balance is not exactly $0.00.
- **Input Sanitization:** Handled. Prevents negative deposits, negative transfers, and creating accounts with empty names.

### Student Gradebook System
- **Missing Assignments (Zeros):** Handled. By explicitly setting `expectedAssignments=5`, if a student only submits 3 assignments, the system automatically inserts implicit 0% scores for the missing 2 so their grade is accurately punished.
- **Empty Grading Categories:** Handled. If a syllabus allocates 35% to a Final Exam, but the class hasn't taken the Final Exam yet (0 assignments submitted), the system dynamically ignores that category and redistributes the 35% weight proportionally among the Homework and Quizzes so the student sees their current "running" grade accurately.
- **Duplicate Enrollments:** Handled. Attempting to enroll a student in "CS 101" twice throws an explicit error protecting the data structure.
- **Invalid Math Constraints:** Handled. Catching edge cases like creating an assignment worth `0` points possible (preventing Divide-By-Zero `NaN` errors).
- **Graceful Output:** Handled. If a student has no assignments at all, the GPA calculations handle it without throwing Null Pointer Exceptions, simply reporting "N/A".

---

## 4. How to Run the Projects Locally

Since the applications do not rely on a complex build system (like Maven or Gradle) and are purely written using standard Java, we have pre-packaged both domains into executable JAR files.

You will need **Java 17** (or higher) installed on your system.

### Running the Bank Account Simulation
Open a separate terminal window, navigate to the root of the project, and run the pre-built JAR:
```bash
java -jar assignment1-bank/bank-system.jar
```
*What this does:* This runs the `BankApp.java` demo, which orchestrates various thread-safe deposits, withdrawals, transfers, and error-handling simulations, printing structured log outputs and formatting a final monthly statement to standard output.*

### Running the Student Gradebook Simulation
In the terminal window, navigate to the root of the project, and run the pre-built JAR:
```bash
java -jar assignment2-gradebook/gradebook-system.jar
```
*What this does:* This runs the `GradeBookApp.java` demo. It dynamically creates different grade categories, simulates missing and complete expected assignments, handles the grading math, and generates a formatted academic transcript for 3 mock students.*

### (Optional) Testing via IDE
If you (or an interviewer) prefer to run the code via an IDE (like IntelliJ IDEA, Eclipse, or VS Code):
1. Open the `/assignment1-bank` folder in the IDE as its own Java project. 
2. Execute the `main` method located in `src/main/java/com/bank/BankApp.java`.
3. Open the `/assignment2-gradebook` folder as its own Java project.
4. Execute the `main` method located in `src/main/java/com/gradebook/GradeBookApp.java`.
