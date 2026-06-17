package com.hospinfo.repository;

import com.hospinfo.model.PatientProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PatientProfileRepository extends JpaRepository<PatientProfile, Long> {
    Optional<PatientProfile> findByUserId(Long userId);

    @Query("select p from PatientProfile p join fetch p.user u left join fetch p.attendingDoctor d where d.id = :doctorId order by u.fullName asc")
    List<PatientProfile> findAttachedToDoctor(@Param("doctorId") Long doctorId);

    @Query("select p from PatientProfile p join fetch p.user u left join fetch p.attendingDoctor d where lower(u.fullName) like lower(concat('%', :fullName, '%')) order by u.fullName asc")
    List<PatientProfile> searchByPatientName(@Param("fullName") String fullName);
}