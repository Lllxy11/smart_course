package com.example.smartlearn.repository;

import com.example.smartlearn.model.PersonalizedFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PersonalizedFeedbackRepository extends JpaRepository<PersonalizedFeedback, Long> {
    org.springframework.data.domain.Page<PersonalizedFeedback> findByTaskId(Long taskId, org.springframework.data.domain.Pageable pageable);
    org.springframework.data.domain.Page<PersonalizedFeedback> findByTaskIdAndStudentId(Long taskId, Long studentId, org.springframework.data.domain.Pageable pageable);
    org.springframework.data.domain.Page<PersonalizedFeedback> findByTaskIdAndStatus(Long taskId, String status, org.springframework.data.domain.Pageable pageable);
    org.springframework.data.domain.Page<PersonalizedFeedback> findByTaskIdAndStudentIdAndStatus(Long taskId, Long studentId, String status, org.springframework.data.domain.Pageable pageable);
    java.util.List<PersonalizedFeedback> findAllByTaskId(Long taskId);
}

