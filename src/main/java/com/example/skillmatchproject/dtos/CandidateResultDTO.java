package com.example.skillmatchproject.dtos;

import lombok.Data;

@Data
public class CandidateResultDTO {
    private Long attemptId;
    private String studentName;
    private String studentEmail;
    private String githubUser;
    private Double totalScore;
    private String status;
    private String globalFeedback;
}
