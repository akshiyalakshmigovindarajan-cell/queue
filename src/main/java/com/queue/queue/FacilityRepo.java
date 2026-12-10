package com.queue.queue;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface FacilityRepo extends JpaRepository<Facilities,Long> { List<Facilities> findByDistrictIdAndSector(Long districtId,String sector); }

