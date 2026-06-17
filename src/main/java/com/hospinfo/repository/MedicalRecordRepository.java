package com.hospinfo.repository;

import com.hospinfo.model.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {
    List<MedicalRecord> findByPatientIdOrderByAppointmentDateDescCreatedAtDesc(Long patientId);
}