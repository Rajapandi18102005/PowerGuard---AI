package com.powerguard.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.powerguard.entity.TimetableUpload;

public interface TimetableUploadRepository
        extends JpaRepository<TimetableUpload, Long> {

    List<TimetableUpload> findByLabIdOrderByUploadedAtDesc(Long labId);
}