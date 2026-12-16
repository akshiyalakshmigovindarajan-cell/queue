package com.queue.queue;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TokenRepo extends JpaRepository<Token,Long> {
 List<Token> findByFacilityIdAndTokenDate(Long facilityId,LocalDate date);
 List<Token> findByFacilityIdAndTokenDateAfter(Long facilityId,LocalDate date);
 List<Token> findByTokenDate(LocalDate date);
 List<Token> findByPhoneAndTokenDateGreaterThanEqual(String phone,LocalDate date);
 Optional<Token> findByTokenNo(String tokenNo);
}