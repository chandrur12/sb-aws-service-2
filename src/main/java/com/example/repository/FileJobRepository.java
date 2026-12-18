package com.example.repository;

import com.example.model.FileJobEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileJobRepository extends JpaRepository<FileJobEntity, Long> {

    Optional<FileJobEntity> findByDocUuid(String docUuid);

    List<FileJobEntity> findByEmpId(Integer empId);

    List<FileJobEntity> findByStatus(String status);
}
