package com.beautethatlasts.salon.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beautethatlasts.salon.model.Feedback;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    List<Feedback> findAllByOrderByCreatedAtDesc();
}
