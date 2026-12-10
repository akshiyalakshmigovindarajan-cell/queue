package com.queue.queue;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TokenRepo extends JpaRepository<Token,Long> {
 List<Token> findByFacilityIdAndTokenDate(Long facilityId,LocalDate date);
 long countByDistrictCodeAndSectorAndEmergencyAndTokenDate(String code,String sector,boolean emergency,LocalDate date);
}