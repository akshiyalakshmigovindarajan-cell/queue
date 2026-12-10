package com.queue.queue;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ServiceRepo extends JpaRepository<ServiceItem,Long> { List<ServiceItem> findBySector(String sector); }
