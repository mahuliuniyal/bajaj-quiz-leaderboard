package com.bajaj.quiz;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

public class LeaderboardApp {
    private static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    private static final String REG_NO = "RA2311033010009";

    public static void main(String[] args) {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        Set<String> processedEvents = new HashSet<>();
        Map<String, Integer> participantScores = new HashMap<>();

        System.out.println("Starting Quiz Leaderboard Polling for RegNo: " + REG_NO);

        for (int poll = 0; poll < 10; poll++) {
            System.out.println("Executing poll index: " + poll);

            try {
                String url = BASE_URL + "/quiz/messages?regNo=" + REG_NO + "&poll=" + poll;
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .GET()
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    JSONObject jsonResponse = new JSONObject(response.body());
                    if (jsonResponse.has("events")) {
                        JSONArray events = jsonResponse.getJSONArray("events");
                        for (int i = 0; i < events.length(); i++) {
                            JSONObject event = events.getJSONObject(i);
                            String roundId = event.getString("roundId");
                            String participant = event.getString("participant");
                            int score = event.getInt("score");

                            // Deduplicate API response data using (roundId + participant)
                            String uniqueKey = roundId + "-" + participant;
                            if (!processedEvents.contains(uniqueKey)) {
                                processedEvents.add(uniqueKey);
                                participantScores.put(participant, participantScores.getOrDefault(participant, 0) + score);
                            } else {
                                System.out.println("  -> Duplicate Event Ignored (Round: " + roundId + ", Participant: " + participant + ")");
                            }
                        }
                    }
                } else {
                    System.err.println("Error on poll " + poll + ": HTTP " + response.statusCode());
                }
            } catch (Exception e) {
                System.err.println("Exception during poll " + poll + ": " + e.getMessage());
            }

            // Mandatory delay of 5 seconds
            if (poll < 9) {
                try {
                    System.out.println("Waiting 5 seconds before next poll...");
                    Thread.sleep(5000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }

        // Generate leaderboard sorted by totalScore descending
        List<Map.Entry<String, Integer>> sortedLeaderboard = participantScores.entrySet()
                .stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .collect(Collectors.toList());

        JSONArray leaderboardArray = new JSONArray();
        int totalScoreAcrossAllUsers = 0;

        System.out.println("\n--- Final Leaderboard ---");
        for (Map.Entry<String, Integer> entry : sortedLeaderboard) {
            System.out.println(entry.getKey() + ": " + entry.getValue());
            JSONObject participantScoreObj = new JSONObject();
            participantScoreObj.put("participant", entry.getKey());
            participantScoreObj.put("totalScore", entry.getValue());
            leaderboardArray.put(participantScoreObj);

            totalScoreAcrossAllUsers += entry.getValue();
        }

        System.out.println("\nTotal score across all users: " + totalScoreAcrossAllUsers);

        // Submit Leaderboard
        try {
            JSONObject submitPayload = new JSONObject();
            submitPayload.put("regNo", REG_NO);
            submitPayload.put("leaderboard", leaderboardArray);

            HttpRequest submitRequest = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + "/quiz/submit"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(submitPayload.toString()))
                    .build();

            System.out.println("\nSubmitting leaderboard to validator...");
            HttpResponse<String> submitResponse = client.send(submitRequest, HttpResponse.BodyHandlers.ofString());

            System.out.println("Submit HTTP Status: " + submitResponse.statusCode());
            System.out.println("Submit Response: " + submitResponse.body());

        } catch (Exception e) {
            System.err.println("Exception during final submission: " + e.getMessage());
        }
    }
}
