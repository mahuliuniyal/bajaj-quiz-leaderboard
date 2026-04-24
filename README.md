# Quiz Leaderboard System

This repository contains a full Java implementation for the Bajaj Finserv Health backend integration assignment (JAVA Qualifier).

## Overview

The application polls data from an external API representing a quiz show where participants score points across various rounds. It correctly handles the distributed systems problem of **duplicate API messages** by deduplicating score events and then calculates an aggregated leaderboard.

### Deduplication Logic
Events are deduplicated strictly using a composite unique key: `(roundId + participant)`. If the same participant's score for the same round arrives in multiple polling responses, only the first occurrence is counted.

## Workflow Execution
1. The app iterates through poll indices `0` to `9` invoking `GET /quiz/messages`.
2. A mandatory **5-second delay** is executed between polling requests.
3. Event deduplication is applied in real-time as messages are consumed.
4. The users' total scores are accumulated.
5. The `leaderboard` is sorted by `totalScore` in descending order.
6. The compiled results are submitted exactly once to `POST /quiz/submit`.

## Prerequisites

- **Java 11 or higher** (Uses standard `java.net.http.HttpClient` API)
- **Maven** (to manage the `org.json` dependency and build the project)

## Running the Application

### 1. Build using Maven

From the root directory (where `pom.xml` is located), run:

```bash
mvn clean package
```
This builds a "fat JAR" containing all required dependencies in the `target/` directory.

### 2. Run the executable block

```bash
java -jar target/quiz-leaderboard-system-1.0-SNAPSHOT-jar-with-dependencies.jar
```

## Sample Output

```text
Starting Quiz Leaderboard Polling for RegNo: RA2311033010009
Executing poll index: 0
Waiting 5 seconds before next poll...
Executing poll index: 1
  -> Duplicate Event Ignored (Round: R1, Participant: Alice)
Waiting 5 seconds before next poll...
...
Executing poll index: 9

--- Final Leaderboard ---
Bob: 120
Alice: 100

Total score across all users: 220

Submitting leaderboard to validator...
Submit HTTP Status: 200
Submit Response: {"isCorrect":true,"isIdempotent":true,"submittedTotal":220,"expectedTotal":220,"message":"Correct!"}
```
