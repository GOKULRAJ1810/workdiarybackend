package com.workdiary.repository;

import com.workdiary.model.WorkLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface WorkLogRepository extends JpaRepository<WorkLog, Long> {

    List<WorkLog> findByLogDateOrderByCreatedAtDesc(LocalDate logDate);

    List<WorkLog> findByLogDateBetweenOrderByLogDateDesc(LocalDate startDate, LocalDate endDate);

    Optional<WorkLog> findFirstByLogDateOrderByCreatedAtDesc(LocalDate logDate);

    @Query("SELECT w FROM WorkLog w WHERE LOWER(w.tags) LIKE LOWER(CONCAT('%', :tag, '%')) ORDER BY w.logDate DESC")
    List<WorkLog> findByTagContaining(@Param("tag") String tag);

    @Query("SELECT w FROM WorkLog w WHERE LOWER(w.rawContent) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(w.summary) LIKE LOWER(CONCAT('%', :keyword, '%')) ORDER BY w.logDate DESC")
    List<WorkLog> searchByKeyword(@Param("keyword") String keyword);

    List<WorkLog> findAllByOrderByLogDateDesc();

    @Query("SELECT w FROM WorkLog w WHERE w.logDate >= :startDate ORDER BY w.logDate DESC")
    List<WorkLog> findFromDate(@Param("startDate") LocalDate startDate);
}
